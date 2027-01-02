package io.papermc.paper.antixray;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.papermc.paper.configuration.WorldConfiguration;
import io.papermc.paper.configuration.type.EngineMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.VarInt;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.GlobalPalette;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.MissingPaletteEntryException;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PaletteResize;
import org.bukkit.Bukkit;

public final class ChunkPacketBlockControllerAntiXray extends ChunkPacketBlockController {

    private static final Palette<BlockState> GLOBAL_BLOCKSTATE_PALETTE = new GlobalPalette<>(Block.BLOCK_STATE_REGISTRY);
    private static final int GLOBAL_BLOCKSTATE_BITS = Mth.ceillog2(Block.BLOCK_STATE_REGISTRY.size());
    private static final int SECTION_SIZE = 16 * 16 * 16;
    private static final int MIN_PALETTE_BITS = 4;
    private static final int MAX_PALETTE_BITS = 8;
    private static final int MAX_PALETTE_SIZE = 1 << MAX_PALETTE_BITS;
    // The block states that replace the hidden blocks in engine-mode 1, depending on the dimension and height
    private static final int STONE_GLOBAL = GLOBAL_BLOCKSTATE_PALETTE.idFor(Blocks.STONE.defaultBlockState(), PaletteResize.noResizeExpected());
    private static final int DEEPSLATE_GLOBAL = GLOBAL_BLOCKSTATE_PALETTE.idFor(Blocks.DEEPSLATE.defaultBlockState(), PaletteResize.noResizeExpected());
    private static final int NETHERRACK_GLOBAL = GLOBAL_BLOCKSTATE_PALETTE.idFor(Blocks.NETHERRACK.defaultBlockState(), PaletteResize.noResizeExpected());
    private static final int END_STONE_GLOBAL = GLOBAL_BLOCKSTATE_PALETTE.idFor(Blocks.END_STONE.defaultBlockState(), PaletteResize.noResizeExpected());
    private static final int[] SOLID_LAYER = new int[16 * 16];
    private static final LevelChunkSection EMPTY_SECTION = null;
    // How chunk sections are handled, chunk sections that aren't rebuilt are sent as they are
    private static final int NOT_REBUILT = 0;
    private static final int OBFUSCATED = 1;
    private final Executor executor;
    private final EngineMode engineMode;
    private final int maxBlockHeight;
    private final int updateRadius;
    private final boolean usePermission;
    private final int[] presetBlockStateBitsGlobal;
    private final boolean[] solidGlobal = new boolean[Block.BLOCK_STATE_REGISTRY.size()];
    private final boolean[] obfuscateGlobal = new boolean[Block.BLOCK_STATE_REGISTRY.size()];
    // The block counts of a block state, the non-empty block count in the upper and the fluid count in the lower 16 bits
    private final int[] blockCountsGlobal = new int[Block.BLOCK_STATE_REGISTRY.size()];
    // Whether replacing the block state can change the block counts
    private final boolean[] changesBlockCountsGlobal = new boolean[Block.BLOCK_STATE_REGISTRY.size()];
    private final boolean blockCountsCanChange;
    private final LevelChunkSection[] emptyNearbyChunkSections = {EMPTY_SECTION, EMPTY_SECTION, EMPTY_SECTION, EMPTY_SECTION};
    private final int maxBlockHeightUpdatePosition;

    static {
        Arrays.fill(SOLID_LAYER, STONE_GLOBAL);
    }

    public ChunkPacketBlockControllerAntiXray(Level level, Executor executor) {
        this.executor = executor;
        WorldConfiguration.Anticheat.AntiXray paperWorldConfig = level.paperConfig().anticheat.antiXray;
        engineMode = paperWorldConfig.engineMode;
        maxBlockHeight = paperWorldConfig.maxBlockHeight >> 4 << 4;
        updateRadius = paperWorldConfig.updateRadius;
        usePermission = paperWorldConfig.usePermission;
        List<Block> toObfuscate;

        if (engineMode == EngineMode.HIDE) {
            toObfuscate = paperWorldConfig.hiddenBlocks;
            presetBlockStateBitsGlobal = null;
        } else {
            toObfuscate = new ArrayList<>(paperWorldConfig.replacementBlocks);
            List<BlockState> presetBlockStateList = new LinkedList<>();

            for (Block block : paperWorldConfig.hiddenBlocks) {

                if (!(block instanceof EntityBlock)) {
                    toObfuscate.add(block);
                    presetBlockStateList.add(block.defaultBlockState());
                }
            }

            BlockState[] presetBlockStatesFull = presetBlockStateList.isEmpty() ? new BlockState[]{Blocks.DIAMOND_ORE.defaultBlockState()} : presetBlockStateList.toArray(new BlockState[0]);
            presetBlockStateBitsGlobal = new int[presetBlockStatesFull.length];

            for (int i = 0; i < presetBlockStatesFull.length; i++) {
                presetBlockStateBitsGlobal[i] = GLOBAL_BLOCKSTATE_PALETTE.idFor(presetBlockStatesFull[i], PaletteResize.noResizeExpected());
            }
        }

        for (Block block : toObfuscate) {

            // Don't obfuscate air because air causes unnecessary block updates and causes block updates to fail in the void
            if (block != null && !block.defaultBlockState().isAir()) {
                // Replace all block states of a specified block
                for (BlockState blockState : block.getStateDefinition().getPossibleStates()) {
                    obfuscateGlobal[GLOBAL_BLOCKSTATE_PALETTE.idFor(blockState, PaletteResize.noResizeExpected())] = true;
                }
            }
        }

        for (int i = 0; i < solidGlobal.length; i++) {
            BlockState blockState = GLOBAL_BLOCKSTATE_PALETTE.valueFor(i);

            if (blockState != null) {
                solidGlobal[i] = blockState.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                    && !blockState.is(Blocks.SPAWNER) && !blockState.is(Blocks.BARRIER) && !blockState.is(Blocks.SHULKER_BOX) && !blockState.is(Blocks.SLIME_BLOCK) && !blockState.is(Blocks.MANGROVE_ROOTS) || paperWorldConfig.lavaObscures && blockState == Blocks.LAVA.defaultBlockState();
                // Comparing blockState == Blocks.LAVA.defaultBlockState() instead of blockState.is(Blocks.LAVA) ensures that only "stationary lava" is used
                // shulker box checks TE.
                blockCountsGlobal[i] = (blockState.isAir() ? 0 : 1 << 16) | (blockState.getFluidState().isEmpty() ? 0 : 1);
            }
        }

        // Replacing a block only changes the block counts if the replacement block states aren't all counted like the obfuscated block state
        // For example, a waterlogged chest is replaced by stone in engine-mode 1
        // -1 if the replacement block states aren't all counted the same
        int presetBlockCounts = Integer.MIN_VALUE;
        for (int presetBlockStateBit : engineMode == EngineMode.HIDE ? new int[]{STONE_GLOBAL, DEEPSLATE_GLOBAL, NETHERRACK_GLOBAL, END_STONE_GLOBAL} : presetBlockStateBitsGlobal) {
            if (presetBlockCounts == Integer.MIN_VALUE) {
                presetBlockCounts = blockCountsGlobal[presetBlockStateBit];
            } else if (presetBlockCounts != blockCountsGlobal[presetBlockStateBit]) {
                presetBlockCounts = -1;
            }
        }

        boolean blockCountsCanChange = false;
        for (int i = 0; i < obfuscateGlobal.length; i++) {
            changesBlockCountsGlobal[i] = obfuscateGlobal[i] && (presetBlockCounts == -1 || blockCountsGlobal[i] != presetBlockCounts);
            blockCountsCanChange |= changesBlockCountsGlobal[i];
        }

        this.blockCountsCanChange = blockCountsCanChange;
        maxBlockHeightUpdatePosition = maxBlockHeight + updateRadius - 1;
    }

    @Override
    public boolean shouldModify(ServerPlayer player, LevelChunk chunk) {
        return !usePermission || !player.getBukkitEntity().hasPermission("paper.antixray.bypass");
    }

    @Override
    public ChunkPacketInfoAntiXray getChunkPacketInfo(LevelChunk chunk) {
        // Return a new instance to collect data and objects in the right state while creating the chunk packet for thread safe access later
        return new ChunkPacketInfoAntiXray(chunk, this);
    }

    @Override
    public void modifyBlocks(ClientboundLevelChunkWithLightPacket chunkPacket, ChunkPacketInfo<BlockState> chunkPacketInfo) {
        if (!(chunkPacketInfo instanceof ChunkPacketInfoAntiXray)) {
            chunkPacket.setReady(true);
            return;
        }

        if (!Bukkit.isPrimaryThread()) {
            // Plugins?
            MinecraftServer.getServer().scheduleOnMain(() -> modifyBlocks(chunkPacket, chunkPacketInfo));
            return;
        }

        LevelChunk chunk = chunkPacketInfo.getChunk();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();
        Level level = chunk.getLevel();
        ((ChunkPacketInfoAntiXray) chunkPacketInfo).setNearbyChunks(level.getChunkIfLoaded(x - 1, z), level.getChunkIfLoaded(x + 1, z), level.getChunkIfLoaded(x, z - 1), level.getChunkIfLoaded(x, z + 1));
        executor.execute((Runnable) chunkPacketInfo);
    }

    // Actually these fields should be variables inside the obfuscate method but in sync mode or with SingleThreadExecutor in async mode it's okay (even without ThreadLocal)
    // If an ExecutorService with multiple threads is used, ThreadLocal must be used here
    // These boolean arrays represent chunk layers, true means don't obfuscate, false means obfuscate
    private static final ThreadLocal<boolean[][]> CURRENT = ThreadLocal.withInitial(() -> new boolean[16][16]);
    private static final ThreadLocal<boolean[][]> NEXT = ThreadLocal.withInitial(() -> new boolean[16][16]);
    private static final ThreadLocal<boolean[][]> NEXT_NEXT = ThreadLocal.withInitial(() -> new boolean[16][16]);
    private static final ThreadLocal<SectionBuffers> SECTION_BUFFERS = ThreadLocal.withInitial(SectionBuffers::new);

    public void obfuscate(ChunkPacketInfoAntiXray chunkPacketInfoAntiXray) {
        boolean[][] current = CURRENT.get();
        boolean[][] next = NEXT.get();
        boolean[][] nextNext = NEXT_NEXT.get();
        // reader, writer and nearbyChunkSections could also be reused (with ThreadLocal if necessary) but it's not worth it
        BlockCursor reader = new BlockCursor();
        BlockCursor plainWriter = new BlockCursor();
        BlockCursor countingWriter = blockCountsCanChange ? new CountingBlockCursor(blockCountsGlobal) : plainWriter;
        BlockCursor writer;
        LevelChunkSection[] nearbyChunkSections = new LevelChunkSection[4];
        LevelChunk chunk = chunkPacketInfoAntiXray.getChunk();
        Level level = chunk.getLevel();
        int maxChunkSectionIndex = Math.min((maxBlockHeight >> 4) - chunk.getMinSectionY(), chunk.getSectionsCount()) - 1;
        SectionBuffers sectionBuffers = SECTION_BUFFERS.get();
        sectionBuffers.ensureCapacity(maxChunkSectionIndex + 1);
        int[][] blocks = sectionBuffers.blocks;
        int[] types = sectionBuffers.types;
        boolean[] read = sectionBuffers.read;
        int[] endIndexes = sectionBuffers.endIndexes;
        byte[] buffer = chunkPacketInfoAntiXray.getBuffer();
        ByteBuf input = Unpooled.wrappedBuffer(buffer);
        int numberOfRebuiltChunkSections = 0;
        classifyChunkSections(chunkPacketInfoAntiXray, input, maxChunkSectionIndex, sectionBuffers);
        int numberOfBlocks = engineMode == EngineMode.HIDE ? 1 : presetBlockStateBitsGlobal.length;
        // Keep the lambda expressions as simple as possible. They are used very frequently.
        LayeredIntSupplier random = numberOfBlocks == 1 ? (() -> 0) : engineMode == EngineMode.OBFUSCATE_LAYER ? new LayeredIntSupplier() {
            // engine-mode: 3
            private int state;
            private int next;

            {
                while ((state = ThreadLocalRandom.current().nextInt()) == 0) ;
            }

            @Override
            public void nextLayer() {
                // https://en.wikipedia.org/wiki/Xorshift
                state ^= state << 13;
                state ^= state >>> 17;
                state ^= state << 5;
                // https://www.pcg-random.org/posts/bounded-rands.html
                next = (int) ((Integer.toUnsignedLong(state) * numberOfBlocks) >>> 32);
            }

            @Override
            public int getAsInt() {
                return next;
            }
        } : new LayeredIntSupplier() {
            // engine-mode: 2
            private int state;

            {
                while ((state = ThreadLocalRandom.current().nextInt()) == 0) ;
            }

            @Override
            public int getAsInt() {
                // https://en.wikipedia.org/wiki/Xorshift
                state ^= state << 13;
                state ^= state >>> 17;
                state ^= state << 5;
                // https://www.pcg-random.org/posts/bounded-rands.html
                return (int) ((Integer.toUnsignedLong(state) * numberOfBlocks) >>> 32);
            }
        };

        for (int chunkSectionIndex = 0; chunkSectionIndex <= maxChunkSectionIndex; chunkSectionIndex++) {
            if (types[chunkSectionIndex] == NOT_REBUILT) {
                continue;
            }

            numberOfRebuiltChunkSections++;

            if (!read[chunkSectionIndex]) {
                readChunkSection(input, chunkPacketInfoAntiXray, sectionBuffers, chunkSectionIndex);
            }

            nearbyChunkSections[0] = chunkPacketInfoAntiXray.getNearbyChunks()[0] == null ? EMPTY_SECTION : chunkPacketInfoAntiXray.getNearbyChunks()[0].getSections()[chunkSectionIndex];
            nearbyChunkSections[1] = chunkPacketInfoAntiXray.getNearbyChunks()[1] == null ? EMPTY_SECTION : chunkPacketInfoAntiXray.getNearbyChunks()[1].getSections()[chunkSectionIndex];
            nearbyChunkSections[2] = chunkPacketInfoAntiXray.getNearbyChunks()[2] == null ? EMPTY_SECTION : chunkPacketInfoAntiXray.getNearbyChunks()[2].getSections()[chunkSectionIndex];
            nearbyChunkSections[3] = chunkPacketInfoAntiXray.getNearbyChunks()[3] == null ? EMPTY_SECTION : chunkPacketInfoAntiXray.getNearbyChunks()[3].getSections()[chunkSectionIndex];

            if (engineMode == EngineMode.HIDE) {
                replaceHiddenBlocks(level, chunk, sectionBuffers, chunkSectionIndex, nearbyChunkSections);
                continue;
            }

            // Only keep track of the block counts if they can change in the current chunk section
            writer = sectionBuffers.countBlocks[chunkSectionIndex] ? countingWriter : plainWriter;

            // Check if the chunk section below was not obfuscated
            if (chunkSectionIndex == 0 || types[chunkSectionIndex - 1] != OBFUSCATED) {
                // If so, initialize some stuff
                // Otherwise the blocks of the current chunk section were already read to obfuscate the upper layer of the chunk section below
                reader.set(blocks[chunkSectionIndex]);
                // Read the blocks of the upper layer of the chunk section below if it exists
                LevelChunkSection belowChunkSection = null;
                boolean skipFirstLayer = chunkSectionIndex == 0 || (belowChunkSection = chunk.getSections()[chunkSectionIndex - 1]) == EMPTY_SECTION;

                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        current[z][x] = true;
                        next[z][x] = skipFirstLayer || isTransparent(belowChunkSection, x, 15, z);
                    }
                }

                // Abuse the obfuscateLayer method to read the blocks of the first layer of the current chunk section
                // Nothing is written because all blocks of the current layer are marked as not to be obfuscated
                writer.set(blocks[chunkSectionIndex]);
                obfuscateLayer(-1, reader, writer, solidGlobal, obfuscateGlobal, presetBlockStateBitsGlobal, current, next, nextNext, emptyNearbyChunkSections, random);
            }

            writer.set(blocks[chunkSectionIndex]);

            // Obfuscate all layers of the current chunk section except the upper one
            for (int y = 0; y < 15; y++) {
                boolean[][] temp = current;
                current = next;
                next = nextNext;
                nextNext = temp;
                random.nextLayer();
                obfuscateLayer(y, reader, writer, solidGlobal, obfuscateGlobal, presetBlockStateBitsGlobal, current, next, nextNext, nearbyChunkSections, random);
            }

            // Check if the chunk section above isn't rebuilt
            if (chunkSectionIndex == maxChunkSectionIndex || types[chunkSectionIndex + 1] == NOT_REBUILT) {
                // If so, obfuscate the upper layer of the current chunk section by reading blocks of the first layer from the chunk section above if it exists
                LevelChunkSection aboveChunkSection;

                if (chunkSectionIndex != chunk.getSectionsCount() - 1 && (aboveChunkSection = chunk.getSections()[chunkSectionIndex + 1]) != EMPTY_SECTION) {
                    boolean[][] temp = current;
                    current = next;
                    next = nextNext;
                    nextNext = temp;

                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (isTransparent(aboveChunkSection, x, 0, z)) {
                                current[z][x] = true;
                            }
                        }
                    }

                    // There is nothing to read anymore
                    reader.set(SOLID_LAYER);
                    random.nextLayer();
                    obfuscateLayer(15, reader, writer, solidGlobal, obfuscateGlobal, presetBlockStateBitsGlobal, current, next, nextNext, nearbyChunkSections, random);
                }
            } else {
                // If not, read the blocks of the chunk section above to obfuscate the upper layer of the current chunk section
                if (!read[chunkSectionIndex + 1]) {
                    readChunkSection(input, chunkPacketInfoAntiXray, sectionBuffers, chunkSectionIndex + 1);
                }

                reader.set(blocks[chunkSectionIndex + 1]);
                boolean[][] temp = current;
                current = next;
                next = nextNext;
                nextNext = temp;
                random.nextLayer();
                obfuscateLayer(15, reader, writer, solidGlobal, obfuscateGlobal, presetBlockStateBitsGlobal, current, next, nextNext, nearbyChunkSections, random);
            }

            sectionBuffers.blockCountsChanges[chunkSectionIndex] = writer.getBlockCountsChange();
        }

        // Rewrite the block states of the rebuilt chunk sections so that the palette only depends on the blocks that are actually sent
        // Otherwise the palette would still contain hidden block states and its order would depend on the original blocks
        int bufferSizeChange = 0;
        boolean inPlace = true;

        for (int chunkSectionIndex = 0; chunkSectionIndex <= maxChunkSectionIndex; chunkSectionIndex++) {
            if (types[chunkSectionIndex] == NOT_REBUILT) {
                continue;
            }

            int[] palette = sectionBuffers.palettes[chunkSectionIndex];
            int paletteSize = sectionBuffers.paletteSizes[chunkSectionIndex] = createPalette(blocks[chunkSectionIndex], palette, sectionBuffers.paletteIds);
            bufferSizeChange += getSerializedSize(palette, paletteSize) - (endIndexes[chunkSectionIndex] - chunkPacketInfoAntiXray.getIndex(chunkSectionIndex));
            // Writing in place is only possible if the rebuilt chunk sections never overtake the data that still has to be copied
            inPlace &= bufferSizeChange <= 0;
        }

        if (numberOfRebuiltChunkSections != 0) {
            int newBufferSize = buffer.length + bufferSizeChange;
            byte[] newBuffer = inPlace ? buffer : new byte[newBufferSize];
            ByteBuf output = Unpooled.wrappedBuffer(newBuffer).clear();
            int bufferIndex = 0;

            for (int chunkSectionIndex = 0; chunkSectionIndex <= maxChunkSectionIndex; chunkSectionIndex++) {
                if (types[chunkSectionIndex] == NOT_REBUILT) {
                    continue;
                }

                // The block counts are written as two shorts right before the block states and must match the blocks that are actually sent
                // They are read before anything is written in case of writing in place
                int blockCountsIndex = chunkPacketInfoAntiXray.getIndex(chunkSectionIndex) - Integer.BYTES;
                int blockCounts = input.getInt(blockCountsIndex) + sectionBuffers.blockCountsChanges[chunkSectionIndex];
                output.writeBytes(buffer, bufferIndex, blockCountsIndex - bufferIndex);
                output.writeInt(blockCounts);
                writeBlockStates(output, blocks[chunkSectionIndex], sectionBuffers.palettes[chunkSectionIndex], sectionBuffers.paletteSizes[chunkSectionIndex]);
                bufferIndex = endIndexes[chunkSectionIndex];
            }

            output.writeBytes(buffer, bufferIndex, buffer.length - bufferIndex);
            chunkPacketInfoAntiXray.getChunkPacket().chunkData().setBuffer(newBuffer, newBufferSize);
        }

        chunkPacketInfoAntiXray.getChunkPacket().setReady(true);
    }

    private static int getHiddenBlockReplacement(Level level, LevelChunk chunk, int chunkSectionIndex) {
        return switch (level.getWorld().getEnvironment()) {
            case NETHER -> NETHERRACK_GLOBAL;
            case THE_END -> END_STONE_GLOBAL;
            default -> chunkSectionIndex + chunk.getMinSectionY() < 0 ? DEEPSLATE_GLOBAL : STONE_GLOBAL;
        };
    }

    // Engine-mode 1 only replaces the hidden blocks, so it's enough to check those instead of obfuscating all layers with obfuscateLayer
    // Like there, a block is replaced if it can be obfuscated and all six adjacent blocks are solid
    // The blocks are only replaced after all of them are checked, so that the checks see the original blocks
    private void replaceHiddenBlocks(Level level, LevelChunk chunk, SectionBuffers sectionBuffers, int chunkSectionIndex, LevelChunkSection[] nearbyChunkSections) {
        int[] blocks = sectionBuffers.blocks[chunkSectionIndex];
        // Like in obfuscateLayer, there is nothing below the lowest and above the highest chunk section
        LevelChunkSection belowChunkSection = chunkSectionIndex == 0 ? EMPTY_SECTION : chunk.getSections()[chunkSectionIndex - 1];
        LevelChunkSection aboveChunkSection = chunkSectionIndex == chunk.getSectionsCount() - 1 ? EMPTY_SECTION : chunk.getSections()[chunkSectionIndex + 1];
        int[] replacements = sectionBuffers.replacements;
        int numberOfReplacements = 0;

        for (int index = 0; index < SECTION_SIZE; index++) {
            if (!obfuscateGlobal[blocks[index]]) {
                continue;
            }

            int x = index & 15;
            int z = index >>> 4 & 15;
            int y = index >>> 8;

            // Check the adjacent blocks in the current chunk section first because that's cheaper
            if (x != 0 && !solidGlobal[blocks[index - 1]] || x != 15 && !solidGlobal[blocks[index + 1]]
                || z != 0 && !solidGlobal[blocks[index - 16]] || z != 15 && !solidGlobal[blocks[index + 16]]
                || y != 0 && !solidGlobal[blocks[index - 256]] || y != 15 && !solidGlobal[blocks[index + 256]]) {
                continue;
            }

            if (x == 0 && isTransparent(nearbyChunkSections[0], 15, y, z) || x == 15 && isTransparent(nearbyChunkSections[1], 0, y, z)
                || z == 0 && isTransparent(nearbyChunkSections[2], x, y, 15) || z == 15 && isTransparent(nearbyChunkSections[3], x, y, 0)
                || y == 0 && isTransparent(belowChunkSection, x, 15, z) || y == 15 && isTransparent(aboveChunkSection, x, 0, z)) {
                continue;
            }

            replacements[numberOfReplacements++] = index;
        }

        int replacement = getHiddenBlockReplacement(level, chunk, chunkSectionIndex);
        boolean countBlocks = sectionBuffers.countBlocks[chunkSectionIndex];

        for (int i = 0; i < numberOfReplacements; i++) {
            int index = replacements[i];

            if (countBlocks) {
                sectionBuffers.blockCountsChanges[chunkSectionIndex] += blockCountsGlobal[replacement] - blockCountsGlobal[blocks[index]];
            }

            blocks[index] = replacement;
        }
    }

    // Decides for every chunk section up to the max block height whether it has to be obfuscated
    // Without block states that can be obfuscated nothing can change and the palette has nothing to hide
    // Also remembers whether the block counts can change
    private void classifyChunkSections(ChunkPacketInfoAntiXray chunkPacketInfoAntiXray, ByteBuf input, int maxChunkSectionIndex, SectionBuffers sectionBuffers) {
        for (int chunkSectionIndex = 0; chunkSectionIndex <= maxChunkSectionIndex; chunkSectionIndex++) {
            sectionBuffers.types[chunkSectionIndex] = NOT_REBUILT;
            sectionBuffers.countBlocks[chunkSectionIndex] = false;
            sectionBuffers.read[chunkSectionIndex] = false;
            sectionBuffers.blockCountsChanges[chunkSectionIndex] = 0;

            if (!chunkPacketInfoAntiXray.isWritten(chunkSectionIndex)) {
                continue;
            }

            int index = chunkPacketInfoAntiXray.getIndex(chunkSectionIndex);
            int bits = input.getUnsignedByte(index);
            input.readerIndex(index + 1);

            if (bits == 0) {
                // A single block state is already sent like it would be rebuilt, it only has to be obfuscated if it can be obfuscated
                int value = VarInt.read(input);

                if (obfuscateGlobal[value]) {
                    sectionBuffers.types[chunkSectionIndex] = OBFUSCATED;
                    sectionBuffers.countBlocks[chunkSectionIndex] = changesBlockCountsGlobal[value];
                }

                continue;
            }

            if (bits > MAX_PALETTE_BITS) {
                sectionBuffers.types[chunkSectionIndex] = OBFUSCATED;
                sectionBuffers.countBlocks[chunkSectionIndex] = blockCountsCanChange;
                continue;
            }

            int paletteSize = VarInt.read(input);
            boolean obfuscated = false;
            boolean countBlocks = false;

            for (int i = 0; i < paletteSize; i++) {
                int value = VarInt.read(input);
                obfuscated |= obfuscateGlobal[value];
                countBlocks |= changesBlockCountsGlobal[value];
            }

            sectionBuffers.types[chunkSectionIndex] = obfuscated ? OBFUSCATED : NOT_REBUILT;
            sectionBuffers.countBlocks[chunkSectionIndex] = countBlocks;
        }
    }

    private void readChunkSection(ByteBuf input, ChunkPacketInfoAntiXray chunkPacketInfoAntiXray, SectionBuffers sectionBuffers, int chunkSectionIndex) {
        sectionBuffers.endIndexes[chunkSectionIndex] = readBlockStates(input, chunkPacketInfoAntiXray.getIndex(chunkSectionIndex), sectionBuffers.blocks[chunkSectionIndex], sectionBuffers.readPalette);
        sectionBuffers.read[chunkSectionIndex] = true;
    }

    // Reads the global block state ids of the block states paletted container at the given index and returns the index after it
    private static int readBlockStates(ByteBuf buffer, int index, int[] blocks, int[] palette) {
        buffer.readerIndex(index);
        int bits = buffer.readUnsignedByte();

        if (bits == 0) {
            Arrays.fill(blocks, VarInt.read(buffer));
            return buffer.readerIndex();
        }

        boolean global = bits > MAX_PALETTE_BITS;

        if (!global) {
            int paletteSize = VarInt.read(buffer);

            for (int i = 0; i < paletteSize; i++) {
                palette[i] = VarInt.read(buffer);
            }
        }

        index = buffer.readerIndex();

        if (bits == 4) {
            return readFourBitBlockStates(buffer, index, blocks, palette);
        }

        int valuesPerLong = 64 / bits;
        int fullLongs = SECTION_SIZE / valuesPerLong;
        int mask = (1 << bits) - 1;
        int i = 0;
        // Equal longs contain equal blocks, so their blocks can be copied
        long previousValue = ~buffer.getLong(index);

        if (global) {
            for (int longIndex = 0; longIndex < fullLongs; longIndex++, index += 8) {
                long value = buffer.getLong(index);

                if (value == previousValue) {
                    System.arraycopy(blocks, i - valuesPerLong, blocks, i, valuesPerLong);
                    i += valuesPerLong;
                    continue;
                }

                previousValue = value;

                for (int j = 0; j < valuesPerLong; j++) {
                    blocks[i++] = (int) value & mask;
                    value >>>= bits;
                }
            }
        } else {
            for (int longIndex = 0; longIndex < fullLongs; longIndex++, index += 8) {
                long value = buffer.getLong(index);

                if (value == previousValue) {
                    System.arraycopy(blocks, i - valuesPerLong, blocks, i, valuesPerLong);
                    i += valuesPerLong;
                    continue;
                }

                previousValue = value;

                for (int j = 0; j < valuesPerLong; j++) {
                    blocks[i++] = palette[(int) value & mask];
                    value >>>= bits;
                }
            }
        }

        if (i < SECTION_SIZE) {
            // The last long is only partially used
            long value = buffer.getLong(index);
            index += 8;

            while (i < SECTION_SIZE) {
                int id = (int) value & mask;
                blocks[i++] = global ? id : palette[id];
                value >>>= bits;
            }
        }

        return index;
    }

    // Replaces the global block state ids with ids of a palette that contains exactly these block states in the order of their first occurrence
    // Returns the palette size or -1 if the global palette has to be used, in which case the global block state ids are kept
    private static int createPalette(int[] blocks, int[] palette, int[] paletteIds) {
        int paletteSize = 0;

        for (int i = 0; i < SECTION_SIZE; i++) {
            int block = blocks[i];
            int id = paletteIds[block];
            if (id == 0) {
                if (paletteSize == MAX_PALETTE_SIZE) {
                    for (int j = 0; j < i; j++) {
                        blocks[j] = palette[blocks[j]];
                    }

                    paletteSize = -1;
                    break;
                }

                palette[paletteSize] = block;
                paletteIds[block] = id = ++paletteSize;
            }

            blocks[i] = id - 1;
        }

        for (int i = 0, size = paletteSize == -1 ? MAX_PALETTE_SIZE : paletteSize; i < size; i++) {
            paletteIds[palette[i]] = 0;
        }

        return paletteSize;
    }

    private static int getBits(int paletteSize) {
        return paletteSize == 1 ? 0 : paletteSize == -1 ? GLOBAL_BLOCKSTATE_BITS : Math.max(MIN_PALETTE_BITS, Mth.ceillog2(paletteSize));
    }

    private static int getSerializedSize(int[] palette, int paletteSize) {
        if (paletteSize == 1) {
            return 1 + VarInt.getByteSize(palette[0]);
        }

        int valuesPerLong = 64 / getBits(paletteSize);
        int size = 1 + (SECTION_SIZE + valuesPerLong - 1) / valuesPerLong * 8;

        if (paletteSize != -1) {
            size += VarInt.getByteSize(paletteSize);

            for (int i = 0; i < paletteSize; i++) {
                size += VarInt.getByteSize(palette[i]);
            }
        }

        return size;
    }

    // Writes the block states like a paletted container
    private static void writeBlockStates(ByteBuf buffer, int[] blocks, int[] palette, int paletteSize) {
        int bits = getBits(paletteSize);
        buffer.writeByte(bits);

        if (bits == 0) {
            VarInt.write(buffer, palette[0]);
            return;
        }

        if (paletteSize != -1) {
            VarInt.write(buffer, paletteSize);

            for (int i = 0; i < paletteSize; i++) {
                VarInt.write(buffer, palette[i]);
            }
        }

        if (bits == 4) {
            writeFourBitBlockStates(buffer, blocks);
            return;
        }

        if (bits == 5) {
            writeFiveBitBlockStates(buffer, blocks);
            return;
        }

        int valuesPerLong = 64 / bits;
        int fullLongs = SECTION_SIZE / valuesPerLong;
        int i = 0;

        for (int longIndex = 0; longIndex < fullLongs; longIndex++) {
            long value = 0;

            for (int j = 0, shift = 0; j < valuesPerLong; j++, shift += bits) {
                value |= (long) blocks[i++] << shift;
            }

            buffer.writeLong(value);
        }

        if (i < SECTION_SIZE) {
            // The last long is only partially used
            long value = 0;

            for (int shift = 0; i < SECTION_SIZE; shift += bits) {
                value |= (long) blocks[i++] << shift;
            }

            buffer.writeLong(value);
        }
    }

    // The most common numbers of bits are written out, which is about twice as fast as the general loops
    private static int readFourBitBlockStates(ByteBuf buffer, int index, int[] blocks, int[] palette) {
        // Equal longs contain equal blocks, so their blocks can be copied
        long previousValue = ~buffer.getLong(index);

        for (int i = 0; i < SECTION_SIZE; i += 16, index += 8) {
            long value = buffer.getLong(index);

            if (value == previousValue) {
                System.arraycopy(blocks, i - 16, blocks, i, 16);
                continue;
            }

            previousValue = value;
            blocks[i] = palette[(int) value & 15];
            blocks[i + 1] = palette[(int) (value >>> 4) & 15];
            blocks[i + 2] = palette[(int) (value >>> 8) & 15];
            blocks[i + 3] = palette[(int) (value >>> 12) & 15];
            blocks[i + 4] = palette[(int) (value >>> 16) & 15];
            blocks[i + 5] = palette[(int) (value >>> 20) & 15];
            blocks[i + 6] = palette[(int) (value >>> 24) & 15];
            blocks[i + 7] = palette[(int) (value >>> 28) & 15];
            blocks[i + 8] = palette[(int) (value >>> 32) & 15];
            blocks[i + 9] = palette[(int) (value >>> 36) & 15];
            blocks[i + 10] = palette[(int) (value >>> 40) & 15];
            blocks[i + 11] = palette[(int) (value >>> 44) & 15];
            blocks[i + 12] = palette[(int) (value >>> 48) & 15];
            blocks[i + 13] = palette[(int) (value >>> 52) & 15];
            blocks[i + 14] = palette[(int) (value >>> 56) & 15];
            blocks[i + 15] = palette[(int) (value >>> 60) & 15];
        }

        return index;
    }

    private static void writeFourBitBlockStates(ByteBuf buffer, int[] blocks) {
        for (int i = 0; i < SECTION_SIZE; i += 16) {
            buffer.writeLong((long) blocks[i] | (long) blocks[i + 1] << 4 | (long) blocks[i + 2] << 8 | (long) blocks[i + 3] << 12
                | (long) blocks[i + 4] << 16 | (long) blocks[i + 5] << 20 | (long) blocks[i + 6] << 24 | (long) blocks[i + 7] << 28
                | (long) blocks[i + 8] << 32 | (long) blocks[i + 9] << 36 | (long) blocks[i + 10] << 40 | (long) blocks[i + 11] << 44
                | (long) blocks[i + 12] << 48 | (long) blocks[i + 13] << 52 | (long) blocks[i + 14] << 56 | (long) blocks[i + 15] << 60);
        }
    }

    private static void writeFiveBitBlockStates(ByteBuf buffer, int[] blocks) {
        int i = 0;

        // 12 blocks fit into a long, the last long is only partially used
        for (; i + 12 <= SECTION_SIZE; i += 12) {
            buffer.writeLong((long) blocks[i] | (long) blocks[i + 1] << 5 | (long) blocks[i + 2] << 10 | (long) blocks[i + 3] << 15
                | (long) blocks[i + 4] << 20 | (long) blocks[i + 5] << 25 | (long) blocks[i + 6] << 30 | (long) blocks[i + 7] << 35
                | (long) blocks[i + 8] << 40 | (long) blocks[i + 9] << 45 | (long) blocks[i + 10] << 50 | (long) blocks[i + 11] << 55);
        }

        buffer.writeLong((long) blocks[i] | (long) blocks[i + 1] << 5 | (long) blocks[i + 2] << 10 | (long) blocks[i + 3] << 15);
    }

    private void obfuscateLayer(int y, BlockCursor reader, BlockCursor writer, boolean[] solid, boolean[] obfuscate, int[] presetBlockStateBits, boolean[][] current, boolean[][] next, boolean[][] nextNext, LevelChunkSection[] nearbyChunkSections, IntSupplier random) {
        // First block of first line
        int bits = reader.read();

        if (nextNext[0][0] = !solid[bits]) {
            writer.skip();
            next[0][1] = true;
            next[1][0] = true;
        } else {
            if (current[0][0] || isTransparent(nearbyChunkSections[2], 0, y, 15) || isTransparent(nearbyChunkSections[0], 15, y, 0)) {
                writer.skip();
            } else {
                writer.write(presetBlockStateBits[random.getAsInt()]);
            }
        }

        if (!obfuscate[bits]) {
            next[0][0] = true;
        }

        // First line
        for (int x = 1; x < 15; x++) {
            bits = reader.read();

            if (nextNext[0][x] = !solid[bits]) {
                writer.skip();
                next[0][x - 1] = true;
                next[0][x + 1] = true;
                next[1][x] = true;
            } else {
                if (current[0][x] || isTransparent(nearbyChunkSections[2], x, y, 15)) {
                    writer.skip();
                } else {
                    writer.write(presetBlockStateBits[random.getAsInt()]);
                }
            }

            if (!obfuscate[bits]) {
                next[0][x] = true;
            }
        }

        // Last block of first line
        bits = reader.read();

        if (nextNext[0][15] = !solid[bits]) {
            writer.skip();
            next[0][14] = true;
            next[1][15] = true;
        } else {
            if (current[0][15] || isTransparent(nearbyChunkSections[2], 15, y, 15) || isTransparent(nearbyChunkSections[1], 0, y, 0)) {
                writer.skip();
            } else {
                writer.write(presetBlockStateBits[random.getAsInt()]);
            }
        }

        if (!obfuscate[bits]) {
            next[0][15] = true;
        }

        // All inner lines
        for (int z = 1; z < 15; z++) {
            // First block
            bits = reader.read();

            if (nextNext[z][0] = !solid[bits]) {
                writer.skip();
                next[z][1] = true;
                next[z - 1][0] = true;
                next[z + 1][0] = true;
            } else {
                if (current[z][0] || isTransparent(nearbyChunkSections[0], 15, y, z)) {
                    writer.skip();
                } else {
                    writer.write(presetBlockStateBits[random.getAsInt()]);
                }
            }

            if (!obfuscate[bits]) {
                next[z][0] = true;
            }

            // All inner blocks
            for (int x = 1; x < 15; x++) {
                bits = reader.read();

                if (nextNext[z][x] = !solid[bits]) {
                    writer.skip();
                    next[z][x - 1] = true;
                    next[z][x + 1] = true;
                    next[z - 1][x] = true;
                    next[z + 1][x] = true;
                } else {
                    if (current[z][x]) {
                        writer.skip();
                    } else {
                        writer.write(presetBlockStateBits[random.getAsInt()]);
                    }
                }

                if (!obfuscate[bits]) {
                    next[z][x] = true;
                }
            }

            // Last block
            bits = reader.read();

            if (nextNext[z][15] = !solid[bits]) {
                writer.skip();
                next[z][14] = true;
                next[z - 1][15] = true;
                next[z + 1][15] = true;
            } else {
                if (current[z][15] || isTransparent(nearbyChunkSections[1], 0, y, z)) {
                    writer.skip();
                } else {
                    writer.write(presetBlockStateBits[random.getAsInt()]);
                }
            }

            if (!obfuscate[bits]) {
                next[z][15] = true;
            }
        }

        // First block of last line
        bits = reader.read();

        if (nextNext[15][0] = !solid[bits]) {
            writer.skip();
            next[15][1] = true;
            next[14][0] = true;
        } else {
            if (current[15][0] || isTransparent(nearbyChunkSections[3], 0, y, 0) || isTransparent(nearbyChunkSections[0], 15, y, 15)) {
                writer.skip();
            } else {
                writer.write(presetBlockStateBits[random.getAsInt()]);
            }
        }

        if (!obfuscate[bits]) {
            next[15][0] = true;
        }

        // Last line
        for (int x = 1; x < 15; x++) {
            bits = reader.read();

            if (nextNext[15][x] = !solid[bits]) {
                writer.skip();
                next[15][x - 1] = true;
                next[15][x + 1] = true;
                next[14][x] = true;
            } else {
                if (current[15][x] || isTransparent(nearbyChunkSections[3], x, y, 0)) {
                    writer.skip();
                } else {
                    writer.write(presetBlockStateBits[random.getAsInt()]);
                }
            }

            if (!obfuscate[bits]) {
                next[15][x] = true;
            }
        }

        // Last block of last line
        bits = reader.read();

        if (nextNext[15][15] = !solid[bits]) {
            writer.skip();
            next[15][14] = true;
            next[14][15] = true;
        } else {
            if (current[15][15] || isTransparent(nearbyChunkSections[3], 15, y, 0) || isTransparent(nearbyChunkSections[1], 0, y, 15)) {
                writer.skip();
            } else {
                writer.write(presetBlockStateBits[random.getAsInt()]);
            }
        }

        if (!obfuscate[bits]) {
            next[15][15] = true;
        }
    }

    private boolean isTransparent(LevelChunkSection chunkSection, int x, int y, int z) {
        if (chunkSection == EMPTY_SECTION) {
            return true;
        }

        try {
            return !solidGlobal[GLOBAL_BLOCKSTATE_PALETTE.idFor(chunkSection.getBlockState(x, y, z), PaletteResize.noResizeExpected())];
        } catch (MissingPaletteEntryException e) {
            // Race condition / visibility issue / no happens-before relationship
            // We don't care and treat the block as transparent
            // Internal implementation details of PalettedContainer, LinearPalette, HashMapPalette, CrudeIncrementalIntIdentityHashBiMap, ... guarantee us that no (other) exceptions will occur
            return true;
        }
    }

    @Override
    public void onBlockChange(Level level, BlockPos blockPos, BlockState newBlockState, BlockState oldBlockState, @Block.UpdateFlags int flags, int maxUpdateDepth) {
        if (oldBlockState != null && solidGlobal[GLOBAL_BLOCKSTATE_PALETTE.idFor(oldBlockState, PaletteResize.noResizeExpected())] && !solidGlobal[GLOBAL_BLOCKSTATE_PALETTE.idFor(newBlockState, PaletteResize.noResizeExpected())] && blockPos.getY() <= maxBlockHeightUpdatePosition) {
            updateNearbyBlocks(level, blockPos);
        }
    }

    @Override
    public void onPlayerLeftClickBlock(Level level, BlockPos blockPos, ServerboundPlayerActionPacket.Action action, Direction direction, int worldHeight, int sequence) {
        if (blockPos.getY() <= maxBlockHeightUpdatePosition) {
            updateNearbyBlocks(level, blockPos);
        }
    }

    private void updateNearbyBlocks(Level level, BlockPos blockPos) {
        if (updateRadius >= 2) {
            BlockPos temp = blockPos.west();
            updateBlock(level, temp);
            updateBlock(level, temp.west());
            updateBlock(level, temp.below());
            updateBlock(level, temp.above());
            updateBlock(level, temp.north());
            updateBlock(level, temp.south());
            updateBlock(level, temp = blockPos.east());
            updateBlock(level, temp.east());
            updateBlock(level, temp.below());
            updateBlock(level, temp.above());
            updateBlock(level, temp.north());
            updateBlock(level, temp.south());
            updateBlock(level, temp = blockPos.below());
            updateBlock(level, temp.below());
            updateBlock(level, temp.north());
            updateBlock(level, temp.south());
            updateBlock(level, temp = blockPos.above());
            updateBlock(level, temp.above());
            updateBlock(level, temp.north());
            updateBlock(level, temp.south());
            updateBlock(level, temp = blockPos.north());
            updateBlock(level, temp.north());
            updateBlock(level, temp = blockPos.south());
            updateBlock(level, temp.south());
        } else if (updateRadius == 1) {
            updateBlock(level, blockPos.west());
            updateBlock(level, blockPos.east());
            updateBlock(level, blockPos.below());
            updateBlock(level, blockPos.above());
            updateBlock(level, blockPos.north());
            updateBlock(level, blockPos.south());
        } else {
            // Do nothing if updateRadius <= 0 (test mode)
        }
    }

    private void updateBlock(Level level, BlockPos blockPos) {
        BlockState blockState = level.getBlockStateIfLoaded(blockPos);

        if (blockState != null && obfuscateGlobal[GLOBAL_BLOCKSTATE_PALETTE.idFor(blockState, PaletteResize.noResizeExpected())]) {
            ((ServerLevel) level).getChunkSource().blockChanged(blockPos);
        }
    }

    private static class BlockCursor {

        protected int[] blocks;
        protected int index;
        protected int blockCountsChange;

        public void set(int[] blocks) {
            this.blocks = blocks;
            index = 0;
            blockCountsChange = 0;
        }

        public int read() {
            return blocks[index++];
        }

        public void write(int value) {
            blocks[index++] = value;
        }

        public void skip() {
            index++;
        }

        // How the block counts of the blocks changed by writing since the last set, see blockCountsGlobal
        public int getBlockCountsChange() {
            return blockCountsChange;
        }
    }

    private static final class CountingBlockCursor extends BlockCursor {

        private final int[] blockCountsGlobal;

        public CountingBlockCursor(int[] blockCountsGlobal) {
            this.blockCountsGlobal = blockCountsGlobal;
        }

        @Override
        public void write(int value) {
            blockCountsChange += blockCountsGlobal[value] - blockCountsGlobal[blocks[index]];
            blocks[index++] = value;
        }
    }

    private static final class SectionBuffers {

        // Global block state ids or palette ids of the chunk sections
        private int[][] blocks = new int[0][];
        private int[][] palettes = new int[0][];
        private int[] paletteSizes = new int[0];
        private int[] types = new int[0];
        private boolean[] countBlocks = new boolean[0];
        private boolean[] read = new boolean[0];
        private int[] blockCountsChanges = new int[0];
        private int[] endIndexes = new int[0];
        // Indexes of the hidden blocks to replace in a chunk section in engine-mode 1
        private final int[] replacements = new int[SECTION_SIZE];
        private final int[] readPalette = new int[MAX_PALETTE_SIZE];
        // Maps global block state ids to palette ids + 1, 0 means that the block state isn't in the palette
        private final int[] paletteIds = new int[Block.BLOCK_STATE_REGISTRY.size()];

        public void ensureCapacity(int chunkSections) {
            if (blocks.length >= chunkSections) {
                return;
            }

            int oldLength = blocks.length;
            blocks = Arrays.copyOf(blocks, chunkSections);
            palettes = Arrays.copyOf(palettes, chunkSections);

            for (int i = oldLength; i < chunkSections; i++) {
                blocks[i] = new int[SECTION_SIZE];
                palettes[i] = new int[MAX_PALETTE_SIZE];
            }

            paletteSizes = new int[chunkSections];
            types = new int[chunkSections];
            countBlocks = new boolean[chunkSections];
            read = new boolean[chunkSections];
            blockCountsChanges = new int[chunkSections];
            endIndexes = new int[chunkSections];
        }
    }

    @FunctionalInterface
    private interface LayeredIntSupplier extends IntSupplier {
        default void nextLayer() {

        }
    }
}
