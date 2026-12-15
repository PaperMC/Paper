package io.papermc.paper;

import java.util.List;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;

/**
 * Represents the properties of a mod sent by the client.
 */
public interface ModProperties {

    /**
     * Returns the mod id.
     *
     * @return the mod id
     */
    Key key();

    /**
     * Returns a list of properties sent by the client for this mod.
     * <br>
     * If the client didn't send this information, the list will be empty.
     *
     * @return a list of properties sent by the client for this mod
     */
    @Unmodifiable List<String> properties();

}
