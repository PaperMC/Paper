package io.papermc.paper.world.format;

import java.io.IOException;
import org.bukkit.World;
import org.jetbrains.annotations.ApiStatus;

/**
 * An open instance of a {@link WorldFormat} for a single loaded world.
 *
 * <p>Chunk read and write methods may be called concurrently from the server's chunk I/O
 * threads, so implementations must be thread-safe.</p>
 */
@ApiStatus.Experimental
public interface WorldFormatInstance extends AutoCloseable {

    /**
     * Reads a chunk from the format into the provided mutable chunk data.
     *
     * <p>The format may populate any components of the chunk it supports. Components that
     * are not populated retain their default empty values. Returning {@code false} indicates
     * that the chunk does not exist in the format; the server will then generate the chunk
     * normally using the world's generator.</p>
     *
     * @param chunkX the chunk x coordinate
     * @param chunkZ the chunk z coordinate
     * @param data   the mutable chunk data to populate
     * @return {@code true} if the chunk existed and was read, {@code false} if it should be generated
     * @throws IOException if an I/O error occurs
     */
    boolean readChunk(int chunkX, int chunkZ, WorldFormatChunkData data) throws IOException;

    /**
     * Writes a chunk to the format.
     *
     * <p>This is called whenever the server saves any component of a chunk, including
     * autosaves, chunk unloads, explicit world saves, and shutdown. The provided chunk data
     * contains the current representation of the chunk's blocks, biomes, light, heightmaps,
     * block entities, entities, and point-of-interest data. The format chooses which of
     * these components it supports and how to serialize them into its own storage format.</p>
     *
     * @param chunkX the chunk x coordinate
     * @param chunkZ the chunk z coordinate
     * @param data   the chunk data to write
     * @throws IOException if an I/O error occurs
     */
    void writeChunk(int chunkX, int chunkZ, WorldFormatChunkData data) throws IOException;

    /**
     * Called once after the world has been created and registered with the server, before
     * its chunks are prepared and before {@link org.bukkit.event.world.WorldLoadEvent} is
     * called.
     *
     * <p>This method is called on the main server thread and can be used to apply world
     * properties such as spawn location, time, game rules, or persistent data from the
     * format's metadata.</p>
     *
     * @param world the loaded world
     * @throws IOException if an I/O error occurs
     */
    default void onWorldLoaded(World world) throws IOException {
    }

    /**
     * Called when the world is saved, after any pending chunk writes for that save have
     * been flushed to this instance.
     *
     * <p>This method is called on the main server thread. Implementations that store the
     * world in a single file or database record should commit the accumulated chunk data
     * here. The default implementation does nothing.</p>
     *
     * @param world the world being saved
     * @throws IOException if an I/O error occurs
     */
    default void save(World world) throws IOException {
    }

    /**
     * Releases any resources held by this instance.
     *
     * <p>This is called when the world is unloaded or the server shuts down, after the final
     * save (if saving was enabled). This method should be idempotent. Once closed, the server
     * stops forwarding chunk reads and writes to this instance.</p>
     *
     * @throws IOException if an I/O error occurs
     */
    @Override
    default void close() throws IOException {
    }
}
