package io.papermc.paper.world.format;

import java.io.IOException;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.ApiStatus;

/**
 * A custom world format that can be provided by a plugin to load and save worlds.
 *
 * <p>A world format is responsible for converting its own storage representation into
 * {@link WorldFormatChunkData} when the server loads chunks and for persisting chunk data in its own
 * storage format when the server saves it. Formats are not required to use the vanilla
 * chunk NBT format. Worlds using a custom format do not read or write standard Anvil region
 * files, and all saves for those worlds are routed through the format's
 * {@link WorldFormatInstance}.</p>
 *
 * <p>A world can be created or loaded with a format instance using
 * {@link org.bukkit.WorldCreator#format(WorldFormat, Object)}.</p>
 *
 * @param <O> the type of the format-specific options object
 */
@ApiStatus.Experimental
public interface WorldFormat<O> extends Keyed {

    /**
     * The key of this format.
     *
     * @return the key
     */
    @Override
    NamespacedKey key();

    @Override
    default NamespacedKey getKey() {
        return this.key();
    }

    /**
     * Opens a new instance for a world that is being created or loaded.
     *
     * <p>This method is called on the main server thread. The returned instance is used for
     * the lifetime of the loaded world.</p>
     *
     * @param context information about the world being opened
     * @return a new format instance
     * @throws IOException if the world could not be opened
     */
    WorldFormatInstance openInstance(WorldFormatInstanceContext<O> context) throws IOException;
}
