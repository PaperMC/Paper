package io.papermc.paper;

import java.util.Map;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;

/**
 * Represents a list of mods sent by the client.
 */
public interface ModList {

    /**
     * Returns a map of mods sent by the client.
     * <br>
     * If the client didn't send this information, the map will be empty.
     *
     * @return a map of mods sent by the client
     */
    @Unmodifiable Map<Key, ModProperties> mods();
}
