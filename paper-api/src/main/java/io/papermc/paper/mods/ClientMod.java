package io.papermc.paper.mods;

import java.util.Collection;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.Nullable;

/**
 * Represents the properties of a mod sent by the client.
 */
public interface ClientMod {

    /**
     * Returns the key of this mod properties.
     *
     * @return the key of this mod properties
     */
    Key key();

    /**
     * Returns a collection of properties sent by the client for this mod.
     *
     * @return a collection of properties sent by the client for this mod
     */
    @Unmodifiable Collection<ModProperty> properties();


    /**
     * Returns a property sent by the client for this mod.
     *
     * @param key the key of the property
     * @return the property sent by the client for this mod, or {@code null} if not present
     */
    @Nullable ModProperty property(Key key);
}
