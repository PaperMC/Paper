package io.papermc.paper;

import java.util.Map;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;

/**
 * Represents the properties of a mod sent by the client.
 */
public interface ModProperties {

    /**
     * Returns a map of properties sent by the client for this mod.
     *
     * @return a map of properties sent by the client for this mod
     */
    @Unmodifiable
    Map<Key, String> properties();
}
