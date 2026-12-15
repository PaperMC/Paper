package io.papermc.paper.world.format;

import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Context provided when opening a {@link WorldFormatInstance} for a world.
 *
 * @param <O> the type of the format-specific options object
 */
@ApiStatus.Experimental
public interface WorldFormatInstanceContext<O> {

    /**
     * Gets the key of the format being opened.
     *
     * @return the format key
     */
    NamespacedKey formatKey();

    /**
     * Gets the key of the world being loaded.
     *
     * @return the world key
     */
    NamespacedKey worldKey();

    /**
     * Gets the legacy Bukkit name of the world being loaded.
     *
     * @return the world name
     */
    String worldName();

    /**
     * Gets the environment of the world being loaded.
     *
     * @return the world environment
     */
    World.Environment environment();

    /**
     * Gets the minimum block Y coordinate of the world.
     *
     * @return the minimum Y coordinate, inclusive
     */
    int minHeight();

    /**
     * Gets the maximum block Y coordinate of the world, exclusive.
     *
     * @return the maximum Y coordinate, exclusive
     */
    int maxHeight();

    /**
     * Gets the requested seed of the world.
     *
     * @return the seed
     */
    long seed();

    /**
     * Gets whether structures should be generated in the world.
     *
     * @return true if structures should be generated
     */
    boolean generateStructures();

    /**
     * Gets whether a bonus chest should be generated in the world.
     *
     * @return true if a bonus chest should be generated
     */
    boolean bonusChest();

    /**
     * Gets whether the world should be hardcore.
     *
     * @return true if the world should be hardcore
     */
    boolean hardcore();

    /**
     * Gets the format-specific options supplied to
     * {@link WorldCreator#format(WorldFormat, Object)}.
     *
     * <p>This is the exact object supplied by the caller, or {@code null} if none was
     * supplied. Its meaning is defined by the format implementation.</p>
     *
     * @return the format options, or {@code null}
     */
    @Nullable O options();

    /**
     * Upgrades an entity compound tag to the server's current data version.
     *
     * <p>The source data version is read from the tag's {@code DataVersion} field. If the
     * field is absent, the tag is assumed to already be at the current data version and is
     * returned unchanged.</p>
     *
     * @param tag the entity compound tag
     * @return the upgraded entity compound tag
     */
    CompoundBinaryTag upgradeEntityNbt(CompoundBinaryTag tag);

    /**
     * Upgrades an entity compound tag from a known data version to the server's current
     * data version.
     *
     * @param tag         the entity compound tag
     * @param dataVersion the data version of the supplied tag
     * @return the upgraded entity compound tag
     */
    CompoundBinaryTag upgradeEntityNbt(CompoundBinaryTag tag, int dataVersion);

    /**
     * Upgrades a block entity compound tag to the server's current data version.
     *
     * <p>The source data version is read from the tag's {@code DataVersion} field. If the
     * field is absent, the tag is assumed to already be at the current data version and is
     * returned unchanged.</p>
     *
     * @param tag the block entity compound tag
     * @return the upgraded block entity compound tag
     */
    CompoundBinaryTag upgradeBlockEntityNbt(CompoundBinaryTag tag);

    /**
     * Upgrades a block entity compound tag from a known data version to the server's current
     * data version.
     *
     * @param tag         the block entity compound tag
     * @param dataVersion the data version of the supplied tag
     * @return the upgraded block entity compound tag
     */
    CompoundBinaryTag upgradeBlockEntityNbt(CompoundBinaryTag tag, int dataVersion);
}
