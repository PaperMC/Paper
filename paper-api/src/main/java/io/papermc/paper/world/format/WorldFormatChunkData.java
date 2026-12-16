package io.papermc.paper.world.format;

import java.util.List;
import java.util.Map;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.bukkit.HeightMap;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Mutable data for a single chunk.
 *
 * <p>This provides format-neutral access to the chunk's blocks, biomes, light, heightmaps,
 * block entities, entities, point-of-interest data, persistent data container, and pending
 * block/fluid ticks. World formats serialize these components using their own storage format.</p>
 *
 * <p>The format is responsible for returning block entity, entity, and point-of-interest
 * compounds at the server's current data version. The server assumes returned data is
 * already at the current version. Formats that load older data can use the upgrade helpers
 * on {@link WorldFormatInstanceContext}.</p>
 */
@ApiStatus.Experimental
public interface WorldFormatChunkData {

    /**
     * Gets the minimum block Y coordinate of this chunk.
     *
     * @return the minimum Y coordinate
     */
    int getMinHeight();

    /**
     * Gets the maximum block Y coordinate of this chunk, exclusive.
     *
     * @return the maximum Y coordinate
     */
    int getMaxHeight();

    /**
     * Gets the block data at a position in this chunk.
     *
     * @param x the x coordinate relative to the chunk, from 0 to 15
     * @param y the world y coordinate
     * @param z the z coordinate relative to the chunk, from 0 to 15
     * @return the block data
     */
    BlockData getBlockData(int x, int y, int z);

    /**
     * Sets the block data at a position in this chunk.
     *
     * @param x    the x coordinate relative to the chunk, from 0 to 15
     * @param y    the world y coordinate
     * @param z    the z coordinate relative to the chunk, from 0 to 15
     * @param data the block data
     */
    void setBlockData(int x, int y, int z, BlockData data);

    /**
     * Gets all block data in a section.
     *
     * <p>The returned array has 4096 entries indexed by
     * {@code index = (y << 8) | (z << 4) | x}, where {@code x}, {@code y}, and {@code z}
     * are section-local coordinates from {@code 0} to {@code 15}. Missing sections return an
     * array filled with air. The returned array is a copy and may be modified freely.</p>
     *
     * @param sectionY the section Y coordinate
     * @return the section's block data array
     */
    BlockData[] getSectionBlockData(int sectionY);

    /**
     * Sets all block data in a section.
     *
     * <p>The array must have 4096 entries indexed by
     * {@code index = (y << 8) | (z << 4) | x}, where {@code x}, {@code y}, and {@code z}
     * are section-local coordinates from {@code 0} to {@code 15}.</p>
     *
     * @param sectionY the section Y coordinate
     * @param blocks   the section's block data array
     */
    void setSectionBlockData(int sectionY, BlockData[] blocks);

    /**
     * Gets the biome at a position in this chunk.
     *
     * @param x the x coordinate relative to the chunk, from 0 to 15
     * @param y the world y coordinate
     * @param z the z coordinate relative to the chunk, from 0 to 15
     * @return the biome
     */
    Biome getBiome(int x, int y, int z);

    /**
     * Sets the biome at a position in this chunk.
     *
     * @param x     the x coordinate relative to the chunk, from 0 to 15
     * @param y     the world y coordinate
     * @param z     the z coordinate relative to the chunk, from 0 to 15
     * @param biome the biome
     */
    void setBiome(int x, int y, int z, Biome biome);

    /**
     * Gets all biomes in a section.
     *
     * <p>The returned array has 4096 entries indexed by
     * {@code index = (y << 8) | (z << 4) | x}, where {@code x}, {@code y}, and {@code z}
     * are section-local coordinates from {@code 0} to {@code 15}. Missing sections return an
     * array filled with {@link Biome#PLAINS}. The returned array is a copy and may be modified
     * freely.</p>
     *
     * @param sectionY the section Y coordinate
     * @return the section's biome array
     */
    Biome[] getSectionBiomes(int sectionY);

    /**
     * Sets all biomes in a section.
     *
     * <p>The array must have 4096 entries indexed by
     * {@code index = (y << 8) | (z << 4) | x}, where {@code x}, {@code y}, and {@code z}
     * are section-local coordinates from {@code 0} to {@code 15}.</p>
     *
     * @param sectionY the section Y coordinate
     * @param biomes   the section's biome array
     */
    void setSectionBiomes(int sectionY, Biome[] biomes);

    /**
     * Gets the block light data for a section.
     *
     * <p>The returned array is a canonical Minecraft nibble array. A non-null array,
     * including an all-zero or all-{@code 0xFF} array, represents initialized light data for
     * the section. {@code null} means the section has no block light data.</p>
     *
     * @param sectionY the section Y coordinate
     * @return the raw 2048-byte nibble array, or {@code null} if not present
     */
    byte @Nullable [] getBlockLight(int sectionY);

    /**
     * Sets the block light data for a section.
     *
     * @param sectionY the section Y coordinate
     * @param data     the raw 2048-byte nibble array, or {@code null} to clear it
     */
    void setBlockLight(int sectionY, byte @Nullable [] data);

    /**
     * Gets the sky light data for a section.
     *
     * <p>The returned array is a canonical Minecraft nibble array. A non-null array,
     * including an all-zero or all-{@code 0xFF} array, represents initialized light data for
     * the section. {@code null} means the section has no sky light data.</p>
     *
     * @param sectionY the section Y coordinate
     * @return the raw 2048-byte nibble array, or {@code null} if not present
     */
    byte @Nullable [] getSkyLight(int sectionY);

    /**
     * Sets the sky light data for a section.
     *
     * @param sectionY the section Y coordinate
     * @param data     the raw 2048-byte nibble array, or {@code null} to clear it
     */
    void setSkyLight(int sectionY, byte @Nullable [] data);

    /**
     * Gets the chunk's heightmaps.
     *
     * <p>The returned map is mutable; values are raw packed heightmap data.</p>
     *
     * @return the mutable heightmap map
     */
    Map<HeightMap, long[]> getHeightmaps();

    /**
     * Gets the block entities in this chunk.
     *
     * <p>The returned list is mutable. Each entry is a block entity data compound. Formats
     * are free to serialize this data in their own storage format.</p>
     *
     * @return the mutable block entity list
     */
    List<CompoundBinaryTag> getBlockEntities();

    /**
     * Gets the entities in this chunk.
     *
     * <p>The returned list is mutable. Each entry is an entity data compound. Formats are
     * free to serialize this data in their own storage format.</p>
     *
     * @return the mutable entity list
     */
    List<CompoundBinaryTag> getEntities();

    /**
     * Gets the point-of-interest data for this chunk.
     *
     * <p>Formats are free to serialize this data in their own storage format.</p>
     *
     * @return the POI data compound, or {@code null} if not present
     */
    @Nullable CompoundBinaryTag getPoiData();

    /**
     * Sets the point-of-interest data for this chunk.
     *
     * @param poiData the POI data compound, or {@code null} to clear it
     */
    void setPoiData(@Nullable CompoundBinaryTag poiData);

    /**
     * Gets the chunk's persistent data container compound.
     *
     * <p>This corresponds to the {@code ChunkBukkitValues} compound exposed by
     * {@link org.bukkit.Chunk#getPersistentDataContainer()}. {@code null} represents an
     * empty persistent data container.</p>
     *
     * @return the persistent data container compound, or {@code null} if empty
     */
    @Nullable CompoundBinaryTag getPersistentDataContainer();

    /**
     * Sets the chunk's persistent data container compound.
     *
     * @param data the persistent data container compound, or {@code null} to clear it
     */
    void setPersistentDataContainer(@Nullable CompoundBinaryTag data);

    /**
     * Gets the pending block ticks in this chunk.
     *
     * <p>The returned list is an immutable snapshot.</p>
     *
     * @return the immutable block tick list
     */
    List<PendingTick> getBlockTicks();

    /**
     * Sets the pending block ticks in this chunk.
     *
     * @param ticks the block ticks to store
     */
    void setBlockTicks(List<PendingTick> ticks);

    /**
     * Gets the pending fluid ticks in this chunk.
     *
     * <p>The returned list is an immutable snapshot.</p>
     *
     * @return the immutable fluid tick list
     */
    List<PendingTick> getFluidTicks();

    /**
     * Sets the pending fluid ticks in this chunk.
     *
     * @param ticks the fluid ticks to store
     */
    void setFluidTicks(List<PendingTick> ticks);
}
