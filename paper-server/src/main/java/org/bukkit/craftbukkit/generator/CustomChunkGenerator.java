package org.bukkit.craftbukkit.generator;

import com.google.common.base.Preconditions;
import com.mojang.serialization.MapCodec;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.bukkit.block.Biome;
import org.bukkit.craftbukkit.CraftHeightMap;
import org.bukkit.craftbukkit.block.CraftBiome;
import org.bukkit.craftbukkit.util.RandomSourceWrapper;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.ChunkGenerator.BiomeGrid;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jspecify.annotations.Nullable;

public class CustomChunkGenerator extends InternalChunkGenerator {

    private static final long INITIAL_SEED = 0;

    private final net.minecraft.world.level.chunk.ChunkGenerator delegate;
    private final ChunkGenerator generator;
    private final ServerLevel world;
    private final Random random = new Random();
    private boolean newApi;
    private boolean implementBaseHeight = true;

    @Deprecated
    private class CustomBiomeGrid implements BiomeGrid {

        private final ChunkAccess chunk;

        public CustomBiomeGrid(ChunkAccess chunk) {
            this.chunk = chunk;
        }

        @Override
        public Biome getBiome(int x, int z) {
            return this.getBiome(x, 0, z);
        }

        @Override
        public void setBiome(int x, int z, Biome biome) {
            for (int y = CustomChunkGenerator.this.world.getWorld().getMinHeight(); y < CustomChunkGenerator.this.world.getWorld().getMaxHeight(); y++) {
                this.setBiome(x, y, z, biome);
            }
        }

        @Override
        public Biome getBiome(int x, int y, int z) {
            return CraftBiome.minecraftHolderToBukkit(this.chunk.getBiome(x, y, z));
        }

        @Override
        public void setBiome(int x, int y, int z, Biome biome) {
            Holder<net.minecraft.world.level.biome.Biome> b = CraftBiome.bukkitToMinecraftHolder(biome);
            Preconditions.checkArgument(b != null, "Cannot set the biome to %s", biome);
            this.chunk.setBiome(x, y, z, b);
        }
    }

    public CustomChunkGenerator(ServerLevel world, net.minecraft.world.level.chunk.ChunkGenerator delegate, ChunkGenerator generator) {
        super(delegate.getBiomeSource(), delegate.generationSettingsGetter);

        this.world = world;
        this.delegate = delegate;
        this.generator = generator;
    }

    public net.minecraft.world.level.chunk.ChunkGenerator getDelegate() {
        return this.delegate;
    }

    private static WorldgenRandom getSeededRandom() {
        return new WorldgenRandom(new LegacyRandomSource(INITIAL_SEED));
    }

    @Override
    public BiomeSource getBiomeSource() {
        return this.delegate.getBiomeSource();
    }

    @Override
    public int getMinY() {
        return this.delegate.getMinY();
    }

    @Override
    public int getSeaLevel() {
        return this.delegate.getSeaLevel();
    }

    @Override
    public CompletableFuture<ChunkAccess> createStructures(HolderGetter.Provider registryAccess, ChunkGeneratorStructureState state, StructureManager structureManager, ChunkAccess centerChunk, StructureTemplateManager structureTemplateManager, ResourceKey<Level> level) {
        WorldgenRandom random = CustomChunkGenerator.getSeededRandom();
        int x = centerChunk.getPos().x();
        int z = centerChunk.getPos().z();

        random.setSeed(Mth.getSeed(x, "should-structures".hashCode(), z) ^ this.world.getSeed());
        if (this.generator.shouldGenerateStructures(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z)) {
            return super.createStructures(registryAccess, state, structureManager, centerChunk, structureTemplateManager, level);
        }
        return CompletableFuture.completedFuture(centerChunk);
    }

    public BlockState getLegacyDefaultNoiseBlockState() {
        return Blocks.STONE.defaultBlockState();
    }

    public boolean shouldGenerateSurface(ChunkAccess protoChunk) {
        WorldgenRandom random = getSeededRandom();
        int x = protoChunk.getPos().x();
        int z = protoChunk.getPos().z();

        random.setSeed(Mth.getSeed(x, "should-surface".hashCode(), z) ^ this.world.getSeed());
        return this.generator.shouldGenerateSurface(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z);
    }

    public void buildSurface(ChunkAccess protoChunk) {
        // Terrain is written without updating heightmaps, and chunks loaded from disk already have (empty) ones
        Heightmap.primeHeightmaps(protoChunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));

        WorldgenRandom random = getSeededRandom();
        int x = protoChunk.getPos().x();
        int z = protoChunk.getPos().z();

        CraftChunkData chunkData = new CraftChunkData(this.world.getWorld(), protoChunk);

        random.setLargeFeatureWithSalt(INITIAL_SEED, x, z, 0);
        this.generator.generateSurface(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z, chunkData);

        if (false && this.generator.shouldGenerateBedrock()) {
            random = getSeededRandom();
            random.setLargeFeatureWithSalt(INITIAL_SEED, x, z, 0);
            // this.delegate.buildBedrock(protoChunk, random);
        }

        random = getSeededRandom();
        random.setLargeFeatureWithSalt(INITIAL_SEED, x, z, 0);
        this.generator.generateBedrock(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z, chunkData);
        chunkData.breakLink();

        // return if new api is used
        if (this.newApi) {
            return;
        }

        // old ChunkGenerator logic, for backwards compatibility
        // Call the bukkit ChunkGenerator before structure generation so correct biome information is available.
        this.random.setSeed((long) x * 341873128712L + (long) z * 132897987541L);

        // Get default biome data for chunk
        CustomBiomeGrid biomeGrid = new CustomBiomeGrid(protoChunk);

        ChunkData data;
        try {
            if (this.generator.isParallelCapable()) {
                data = this.generator.generateChunkData(this.world.getWorld(), this.random, x, z, biomeGrid);
            } else {
                synchronized (this) {
                    data = this.generator.generateChunkData(this.world.getWorld(), this.random, x, z, biomeGrid);
                }
            }
        } catch (UnsupportedOperationException exception) {
            this.newApi = true;
            return;
        }

        Preconditions.checkArgument(data instanceof OldCraftChunkData, "Plugins must use createChunkData(World) rather than implementing ChunkData: %s", data);
        OldCraftChunkData craftData = (OldCraftChunkData) data;
        LevelChunkSection[] sections = craftData.getRawChunkData();

        LevelChunkSection[] protoSections = protoChunk.getSections();
        int sectionCount = Math.min(protoSections.length, sections.length);

        // Loop through returned sections
        for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
            if (sections[sectionIndex] == null) {
                continue;
            }
            LevelChunkSection section = sections[sectionIndex];

            // SPIGOT-6843: Copy biomes over to new section.
            // Not the most performant way, but has a small footprint and developer should move to the new api anyway
            LevelChunkSection oldSection = protoSections[sectionIndex];
            for (int biomeX = 0; biomeX < SectionPos.SECTION_SIZE; biomeX++) {
                for (int biomeY = 0; biomeY < SectionPos.SECTION_SIZE; biomeY++) {
                    for (int biomeZ = 0; biomeZ < SectionPos.SECTION_SIZE; biomeZ++) {
                        section.setBiome(biomeX, biomeY, biomeZ, oldSection.getBiome(biomeX, biomeY, biomeZ));
                    }
                }
            }

            protoSections[sectionIndex] = section;
        }

        if (craftData.getTiles() != null) {
            for (BlockPos pos : craftData.getTiles()) {
                int tx = pos.getX();
                int ty = pos.getY();
                int tz = pos.getZ();

                BlockState state = craftData.getBlockState(tx, ty, tz);
                if (state.hasBlockEntity()) {
                    BlockEntity blockEntity = ((EntityBlock) state.getBlock()).newBlockEntity(new BlockPos((x << 4) + tx, ty, (z << 4) + tz), state);
                    if (blockEntity != null) {
                        protoChunk.setBlockEntity(blockEntity);
                    }
                }
            }
        }
    }

    public boolean shouldGenerateCaves(ChunkAccess chunk) {
        WorldgenRandom random = getSeededRandom();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();

        random.setSeed(Mth.getSeed(x, "should-caves".hashCode(), z) ^ this.world.getSeed());
        return this.generator.shouldGenerateCaves(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z);
    }

    public void applyCarvers(ChunkAccess chunk) {
        WorldgenRandom random = getSeededRandom();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();

        // Minecraft removed the LIQUID_CARVERS stage from world generation, without removing the LIQUID Carving enum.
        // Meaning this method is only called once for each chunk, so no check is required.
        CraftChunkData chunkData = new CraftChunkData(this.world.getWorld(), chunk);
        random.setDecorationSeed(this.world.getSeed(), 0, 0);

        this.generator.generateCaves(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z, chunkData);
        chunkData.breakLink();
    }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(
        final ChunkAccess chunk,
        final Blender blender,
        final RandomState randomState,
        final StructureManager structureManager,
        final @Nullable WorldGenRegion carverBiomeRegion,
        final Set<Holder<net.minecraft.world.level.biome.Biome>> possibleBiomes
    ) {
        if (this.delegate instanceof NoiseBasedChunkGenerator noiseBasedChunkGenerator) {
            return noiseBasedChunkGenerator.buildTerrain(chunk, blender, randomState, structureManager, carverBiomeRegion, possibleBiomes, this);
        }

        CompletableFuture<ChunkAccess> future = null;
        if (this.shouldGenerateNoise(chunk)) {
            future = this.delegate.buildTerrain(chunk, blender, randomState, structureManager, carverBiomeRegion, possibleBiomes);
        }

        Function<ChunkAccess, ChunkAccess> work = c -> {
            this.fillFromNoise(c);
            this.buildSurface(c);
            this.applyCarvers(c);
            return c;
        };

        return future == null ? CompletableFuture.supplyAsync(() -> work.apply(chunk), io.papermc.paper.FeatureHooks.getWorldgenExecutor()) : future.thenApply(work); // Paper - chunk system
    }

    public boolean shouldGenerateNoise(ChunkAccess chunk) {
        WorldgenRandom random = getSeededRandom();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();

        random.setSeed(Mth.getSeed(x, "should-noise".hashCode(), z) ^ this.world.getSeed());
        return this.generator.shouldGenerateNoise(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z);
    }

    public void fillFromNoise(ChunkAccess chunk) {
        fillFromNoise(chunk, chunk);
    }

    public void fillFromNoise(ChunkAccess chunk, final BiomeResolver biomeResolver) {
        WorldgenRandom random = getSeededRandom();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();

        CraftChunkData chunkData = new CraftChunkData(this.world.getWorld(), chunk, biomeResolver);
        random.setLargeFeatureWithSalt(INITIAL_SEED, x, z, 0);

        this.generator.generateNoise(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z, chunkData);
        chunkData.breakLink();
    }

    @Override
    public WeightedList<MobSpawnSettings.SpawnerData> getMobsAt(final Level level, StructureManager structureManager, MobCategory mobCategory, BlockPos pos) {
        return this.delegate.getMobsAt(level, structureManager, mobCategory, pos);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        WorldgenRandom random = getSeededRandom();
        int x = chunk.getPos().x();
        int z = chunk.getPos().z();

        random.setSeed(Mth.getSeed(x, "should-decoration".hashCode(), z) ^ level.getSeed());
        super.applyBiomeDecoration(level, chunk, structureManager, this.generator.shouldGenerateDecorations(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z));
    }

    @Override
    public void addDebugScreenInfo(BiConsumer<String, String> addFact, RandomState randomState, BlockPos feetPos, SamplerContext samplerContext) {
        this.delegate.addDebugScreenInfo(addFact, randomState, feetPos, samplerContext);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion worldGenRegion) {
        WorldgenRandom random = getSeededRandom();
        int x = worldGenRegion.getCenter().x();
        int z = worldGenRegion.getCenter().z();

        random.setSeed(Mth.getSeed(x, "should-mobs".hashCode(), z) ^ worldGenRegion.getSeed());
        if (this.generator.shouldGenerateMobs(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z)) {
            this.delegate.spawnOriginalMobs(worldGenRegion);
        }
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor heightAccessor) {
        return this.delegate.getSpawnHeight(heightAccessor);
    }

    @Override
    public int getGenDepth() {
        return this.delegate.getGenDepth();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState) {
        return this.delegate.getBaseColumn(x, z, heightAccessor, randomState);
    }

    @Override
    public int getFirstFreeHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heightAccessor, RandomState randomState) {
        if (this.implementBaseHeight) {
            try {
                WorldgenRandom random = getSeededRandom();
                random.setLargeFeatureWithSalt(INITIAL_SEED, SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z), 0);
                return this.generator.getBaseHeight(this.world.getWorld(), new RandomSourceWrapper.RandomWrapper(random), x, z, CraftHeightMap.fromNMS(type));
            } catch (UnsupportedOperationException e) {
                this.implementBaseHeight = false;
            }
        }
        return this.delegate.getFirstFreeHeight(x, z, type, heightAccessor, randomState);
    }

    @Override
    protected MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator> codec() {
        return MapCodec.unit(null);
    }
}
