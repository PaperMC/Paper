package io.papermc.paper.world.format;

import it.unimi.dsi.fastutil.shorts.ShortList;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.SavedTick;
import net.minecraft.world.ticks.TickPriority;
import org.bukkit.HeightMap;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftHeightMap;
import org.bukkit.craftbukkit.block.CraftBiome;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.jspecify.annotations.Nullable;

final class PaperWorldFormatChunkData implements WorldFormatChunkData {
    private static final int LIGHT_STATE_INIT = 2;

    private final ServerLevel level;
    private final int chunkX;
    private final int chunkZ;
    private final Map<Integer, LevelChunkSection> sections = new HashMap<>();
    private final Map<Integer, byte[]> blockLight = new HashMap<>();
    private final Map<Integer, byte[]> skyLight = new HashMap<>();
    private final Map<HeightMap, long[]> heightmaps = new EnumMap<>(HeightMap.class);
    private final List<CompoundBinaryTag> blockEntities = new ArrayList<>();
    private final List<CompoundBinaryTag> entities = new ArrayList<>();
    private @Nullable CompoundBinaryTag poiData;
    private @Nullable CompoundBinaryTag persistentDataContainer;
    private final List<PendingTick> blockTicks = new ArrayList<>();
    private final List<PendingTick> fluidTicks = new ArrayList<>();

    PaperWorldFormatChunkData(final ServerLevel level, final int chunkX, final int chunkZ) {
        this.level = level;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    void applyChunkNbt(final @Nullable CompoundTag chunkTag) {
        this.sections.clear();
        this.blockLight.clear();
        this.skyLight.clear();
        this.heightmaps.clear();
        this.blockEntities.clear();
        this.persistentDataContainer = null;
        this.blockTicks.clear();
        this.fluidTicks.clear();
        if (chunkTag == null) {
            this.entities.clear();
            this.poiData = null;
            return;
        }

        final SerializableChunkData parsed = SerializableChunkData.parse(this.level, this.level.palettedContainerFactory(), chunkTag);
        if (parsed == null) {
            throw new IllegalArgumentException("Chunk data is missing a chunk status");
        }

        for (final SerializableChunkData.SectionData section : parsed.sectionData()) {
            if (section.chunkSection() != null) {
                this.sections.put(section.y(), section.chunkSection().copy());
            }
            if (section.blockLight() != null) {
                this.blockLight.put(section.y(), section.blockLight().getData().clone());
            }
            if (section.skyLight() != null) {
                this.skyLight.put(section.y(), section.skyLight().getData().clone());
            }
        }
        for (final Map.Entry<Heightmap.Types, long[]> entry : parsed.heightmaps().entrySet()) {
            this.heightmaps.put(CraftHeightMap.fromNMS(entry.getKey()), entry.getValue().clone());
        }
        for (final CompoundTag blockEntity : parsed.blockEntities()) {
            this.blockEntities.add(PaperWorldFormatNbt.fromVanilla(blockEntity));
        }
        if (chunkTag.contains("entities")) {
            this.entities.clear();
            for (final CompoundTag entity : parsed.entities()) {
                this.entities.add(PaperWorldFormatNbt.fromVanilla(entity));
            }
        }
        if (parsed.persistentDataContainer() instanceof final CompoundTag pdc) {
            this.persistentDataContainer = PaperWorldFormatNbt.fromVanilla(pdc);
        }
        for (final SavedTick<Block> tick : parsed.packedTicks().blocks()) {
            this.blockTicks.add(fromNmsTick(tick, BuiltInRegistries.BLOCK.getKey(tick.type())));
        }
        for (final SavedTick<Fluid> tick : parsed.packedTicks().fluids()) {
            this.fluidTicks.add(fromNmsTick(tick, BuiltInRegistries.FLUID.getKey(tick.type())));
        }
    }

    private static PendingTick fromNmsTick(final SavedTick<?> tick, final Identifier typeKey) {
        final BlockPos pos = tick.pos();
        return new PendingTick(
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            CraftNamespacedKey.fromMinecraft(typeKey),
            tick.delay(),
            tick.priority().getValue()
        );
    }

    private static List<SavedTick<Block>> toNmsBlockTicks(final List<PendingTick> ticks) {
        final List<SavedTick<Block>> result = new ArrayList<>(ticks.size());
        for (final PendingTick tick : ticks) {
            final Block type = BuiltInRegistries.BLOCK
                .getOptional(CraftNamespacedKey.toMinecraft(tick.type()))
                .orElseThrow(() -> new IllegalArgumentException("Unknown block tick type: " + tick.type()));
            result.add(new SavedTick<>(type, new BlockPos(tick.x(), tick.y(), tick.z()), tick.delay(), TickPriority.byValue(tick.priority())));
        }
        return result;
    }

    private static List<SavedTick<Fluid>> toNmsFluidTicks(final List<PendingTick> ticks) {
        final List<SavedTick<Fluid>> result = new ArrayList<>(ticks.size());
        for (final PendingTick tick : ticks) {
            final Fluid type = BuiltInRegistries.FLUID
                .getOptional(CraftNamespacedKey.toMinecraft(tick.type()))
                .orElseThrow(() -> new IllegalArgumentException("Unknown fluid tick type: " + tick.type()));
            result.add(new SavedTick<>(type, new BlockPos(tick.x(), tick.y(), tick.z()), tick.delay(), TickPriority.byValue(tick.priority())));
        }
        return result;
    }

    void applyEntityNbt(final @Nullable CompoundTag entityTag) {
        this.entities.clear();
        if (entityTag == null) {
            return;
        }
        final ListTag entityList = entityTag.getListOrEmpty("Entities");
        for (final Tag tag : entityList) {
            if (tag instanceof final CompoundTag compound) {
                this.entities.add(PaperWorldFormatNbt.fromVanilla(compound));
            }
        }
    }

    void applyPoiNbt(final @Nullable CompoundTag poiTag) {
        this.poiData = PaperWorldFormatNbt.fromVanilla(poiTag);
    }

    CompoundTag toChunkNbt() {
        final Map<Heightmap.Types, long[]> nmsHeightmaps = new EnumMap<>(Heightmap.Types.class);
        for (final Map.Entry<HeightMap, long[]> entry : this.heightmaps.entrySet()) {
            nmsHeightmaps.put(CraftHeightMap.toNMS(entry.getKey()), entry.getValue().clone());
        }

        final List<CompoundTag> nmsBlockEntities = new ArrayList<>(this.blockEntities.size());
        for (final CompoundBinaryTag tag : this.blockEntities) {
            final CompoundTag converted = PaperWorldFormatNbt.toVanilla(tag);
            if (converted != null) {
                nmsBlockEntities.add(converted);
            }
        }

        final Set<Integer> sectionYs = new TreeSet<>();
        sectionYs.addAll(this.sections.keySet());
        sectionYs.addAll(this.blockLight.keySet());
        sectionYs.addAll(this.skyLight.keySet());
        final List<SerializableChunkData.SectionData> sectionData = new ArrayList<>(sectionYs.size());
        boolean hasLight = false;
        for (final int sectionY : sectionYs) {
            final LevelChunkSection section = this.sections.get(sectionY);
            final byte[] blockLightData = this.blockLight.get(sectionY);
            final byte[] skyLightData = this.skyLight.get(sectionY);
            final DataLayer blockLightLayer = blockLightData == null ? null : new DataLayer(blockLightData.clone());
            final DataLayer skyLightLayer = skyLightData == null ? null : new DataLayer(skyLightData.clone());
            if (blockLightLayer != null || skyLightLayer != null) {
                hasLight = true;
            }
            final SerializableChunkData.SectionData sectionDataEntry = new SerializableChunkData.SectionData(
                sectionY, section, blockLightLayer, skyLightLayer
            );
            setLightState(sectionDataEntry, "starlight$setBlockLightState", blockLightLayer != null);
            setLightState(sectionDataEntry, "starlight$setSkyLightState", skyLightLayer != null);
            sectionData.add(sectionDataEntry);
        }

        final SerializableChunkData serializable = new SerializableChunkData(
            this.level.palettedContainerFactory(),
            new ChunkPos(this.chunkX, this.chunkZ),
            this.level.getMinSectionY(),
            0L,
            0L,
            ChunkStatus.FULL,
            null,
            null,
            UpgradeData.EMPTY,
            nmsHeightmaps,
            new ChunkAccess.PackedTicks(toNmsBlockTicks(this.blockTicks), toNmsFluidTicks(this.fluidTicks)),
            new ShortList[0],
            hasLight,
            sectionData,
            null,
            List.of(),
            nmsBlockEntities,
            new CompoundTag(),
            PaperWorldFormatNbt.toVanilla(this.persistentDataContainer)
        );
        return serializable.write();
    }

    @Nullable CompoundTag toEntityNbt() {
        if (this.entities.isEmpty()) {
            return null;
        }
        final ListTag entityList = new ListTag();
        for (final CompoundBinaryTag tag : this.entities) {
            final CompoundTag converted = PaperWorldFormatNbt.toVanilla(tag);
            if (converted != null) {
                entityList.add(converted);
            }
        }
        if (entityList.isEmpty()) {
            return null;
        }
        final CompoundTag entityTag = NbtUtils.addCurrentDataVersion(new CompoundTag());
        entityTag.put("Entities", entityList);
        entityTag.store("Position", ChunkPos.CODEC, new ChunkPos(this.chunkX, this.chunkZ));
        return entityTag;
    }

    @Nullable CompoundTag toPoiNbt() {
        return PaperWorldFormatNbt.toVanilla(this.poiData);
    }

    @Nullable CompoundTag getNms(final PaperWorldFormatSession.StorageType type) {
        return switch (type) {
            case CHUNK -> this.toChunkNbt();
            case ENTITY -> this.toEntityNbt();
            case POI -> this.toPoiNbt();
        };
    }

    void applyNms(final PaperWorldFormatSession.StorageType type, final @Nullable CompoundTag tag) {
        switch (type) {
            case CHUNK -> this.applyChunkNbt(tag);
            case ENTITY -> this.applyEntityNbt(tag);
            case POI -> this.applyPoiNbt(tag);
        }
    }

    private static void setLightState(final SerializableChunkData.SectionData section, final String methodName, final boolean present) {
        try {
            final Method method = section.getClass().getMethod(methodName, int.class);
            method.invoke(section, present ? LIGHT_STATE_INIT : 0);
        } catch (NoSuchMethodException _) {
            // Non-Moonrise chunk system does not use Starlight light state fields.
        } catch (final ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to set chunk light state", ex);
        }
    }

    private @Nullable LevelChunkSection section(final int sectionY) {
        return this.sections.get(sectionY);
    }

    private LevelChunkSection getOrCreateSection(final int sectionY) {
        return this.sections.computeIfAbsent(sectionY, ignored ->
            new LevelChunkSection(
                this.level.palettedContainerFactory().createForBlockStates(),
                this.level.palettedContainerFactory().createForBiomes()
            )
        );
    }

    private static boolean validLocal(final int x, final int z) {
        return (x | z) >= 0 && x <= 15 && z <= 15;
    }

    private @Nullable Registry<net.minecraft.world.level.biome.Biome> biomeRegistry() {
        return this.level.registryAccess().lookupOrThrow(Registries.BIOME);
    }

    @Override
    public int getMinHeight() {
        return this.level.getMinY();
    }

    @Override
    public int getMaxHeight() {
        return this.level.getMaxY() + 1;
    }

    @Override
    public BlockData getBlockData(final int x, final int y, final int z) {
        if (!validLocal(x, z) || y < this.level.getMinY() || y > this.level.getMaxY()) {
            return CraftBlockData.createData(Blocks.AIR.defaultBlockState());
        }
        final LevelChunkSection section = this.section(y >> 4);
        final BlockState state = section == null ? Blocks.AIR.defaultBlockState() : section.getBlockState(x, y & 15, z);
        return CraftBlockData.createData(state);
    }

    @Override
    public BlockData[] getSectionBlockData(final int sectionY) {
        final BlockData[] result = new BlockData[4096];
        final LevelChunkSection section = this.section(sectionY);
        if (section == null) {
            for (int i = 0; i < result.length; i++) {
                result[i] = CraftBlockData.createData(Blocks.AIR.defaultBlockState());
            }
            return result;
        }
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    result[(y << 8) | (z << 4) | x] = CraftBlockData.createData(section.getBlockState(x, y, z));
                }
            }
        }
        return result;
    }

    @Override
    public void setSectionBlockData(final int sectionY, final BlockData[] blocks) {
        if (blocks.length != 4096) {
            throw new IllegalArgumentException("Section block data must have 4096 entries");
        }
        if (sectionY < this.level.getMinSectionY() || sectionY > this.level.getMaxSectionY()) {
            return;
        }
        final LevelChunkSection section = this.getOrCreateSection(sectionY);
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    final BlockData data = blocks[(y << 8) | (z << 4) | x];
                    if (!(data instanceof final CraftBlockData craftBlockData)) {
                        throw new IllegalArgumentException("BlockData must be created by the server");
                    }
                    section.setBlockState(x, y, z, craftBlockData.getState());
                }
            }
        }
    }

    @Override
    public void setBlockData(final int x, final int y, final int z, final BlockData data) {
        if (!validLocal(x, z) || y < this.level.getMinY() || y > this.level.getMaxY()) {
            return;
        }
        if (!(data instanceof final CraftBlockData craftBlockData)) {
            throw new IllegalArgumentException("BlockData must be created by the server");
        }
        this.getOrCreateSection(y >> 4).setBlockState(x, y & 15, z, craftBlockData.getState());
    }

    @Override
    public Biome getBiome(final int x, final int y, final int z) {
        if (!validLocal(x, z) || y < this.level.getMinY() || y > this.level.getMaxY()) {
            return CraftBiome.minecraftHolderToBukkit(this.biomeRegistry().getOrThrow(Biomes.PLAINS));
        }
        final LevelChunkSection section = this.section(y >> 4);
        if (section == null) {
            return CraftBiome.minecraftHolderToBukkit(this.biomeRegistry().getOrThrow(Biomes.PLAINS));
        }
        return CraftBiome.minecraftHolderToBukkit(section.getBiome(x, y & 15, z));
    }

    @Override
    public Biome[] getSectionBiomes(final int sectionY) {
        final Biome[] result = new Biome[4096];
        final LevelChunkSection section = this.section(sectionY);
        if (section == null) {
            Arrays.fill(result, CraftBiome.minecraftHolderToBukkit(this.biomeRegistry().getOrThrow(Biomes.PLAINS)));
            return result;
        }
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    result[(y << 8) | (z << 4) | x] = CraftBiome.minecraftHolderToBukkit(section.getBiome(x, y, z));
                }
            }
        }
        return result;
    }

    @Override
    public void setSectionBiomes(final int sectionY, final Biome[] biomes) {
        if (biomes.length != 4096) {
            throw new IllegalArgumentException("Section biome data must have 4096 entries");
        }
        if (sectionY < this.level.getMinSectionY() || sectionY > this.level.getMaxSectionY()) {
            return;
        }
        final LevelChunkSection section = this.getOrCreateSection(sectionY);
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    final Holder<net.minecraft.world.level.biome.Biome> holder = CraftBiome.bukkitToMinecraftHolder(biomes[(y << 8) | (z << 4) | x]);
                    if (holder == null) {
                        throw new IllegalArgumentException("Unknown biome " + biomes[(y << 8) | (z << 4) | x]);
                    }
                    section.setBiome(x, y, z, holder);
                }
            }
        }
    }

    @Override
    public void setBiome(final int x, final int y, final int z, final Biome biome) {
        if (!validLocal(x, z) || y < this.level.getMinY() || y > this.level.getMaxY()) {
            return;
        }
        final Holder<net.minecraft.world.level.biome.Biome> holder = CraftBiome.bukkitToMinecraftHolder(biome);
        if (holder == null) {
            throw new IllegalArgumentException("Unknown biome " + biome);
        }
        this.getOrCreateSection(y >> 4).setBiome(x, y & 15, z, holder);
    }

    @Override
    public byte @Nullable [] getBlockLight(final int sectionY) {
        final byte[] data = this.blockLight.get(sectionY);
        return data == null ? null : data.clone();
    }

    @Override
    public void setBlockLight(final int sectionY, final byte @Nullable [] data) {
        if (data == null) {
            this.blockLight.remove(sectionY);
        } else {
            if (data.length != DataLayer.SIZE) {
                throw new IllegalArgumentException("Block light data must be " + DataLayer.SIZE + " bytes");
            }
            this.blockLight.put(sectionY, data.clone());
        }
    }

    @Override
    public byte @Nullable [] getSkyLight(final int sectionY) {
        final byte[] data = this.skyLight.get(sectionY);
        return data == null ? null : data.clone();
    }

    @Override
    public void setSkyLight(final int sectionY, final byte @Nullable [] data) {
        if (data == null) {
            this.skyLight.remove(sectionY);
        } else {
            if (data.length != DataLayer.SIZE) {
                throw new IllegalArgumentException("Sky light data must be " + DataLayer.SIZE + " bytes");
            }
            this.skyLight.put(sectionY, data.clone());
        }
    }

    @Override
    public Map<HeightMap, long[]> getHeightmaps() {
        return this.heightmaps;
    }

    @Override
    public List<CompoundBinaryTag> getBlockEntities() {
        return this.blockEntities;
    }

    @Override
    public List<CompoundBinaryTag> getEntities() {
        return this.entities;
    }

    @Override
    public @Nullable CompoundBinaryTag getPoiData() {
        return this.poiData;
    }

    @Override
    public void setPoiData(final @Nullable CompoundBinaryTag poiData) {
        this.poiData = poiData;
    }

    @Override
    public @Nullable CompoundBinaryTag getPersistentDataContainer() {
        return this.persistentDataContainer;
    }

    @Override
    public void setPersistentDataContainer(final @Nullable CompoundBinaryTag data) {
        this.persistentDataContainer = data;
    }

    @Override
    public List<PendingTick> getBlockTicks() {
        return List.copyOf(this.blockTicks);
    }

    @Override
    public void setBlockTicks(final List<PendingTick> ticks) {
        this.blockTicks.clear();
        this.blockTicks.addAll(ticks);
    }

    @Override
    public List<PendingTick> getFluidTicks() {
        return List.copyOf(this.fluidTicks);
    }

    @Override
    public void setFluidTicks(final List<PendingTick> ticks) {
        this.fluidTicks.clear();
        this.fluidTicks.addAll(ticks);
    }
}
