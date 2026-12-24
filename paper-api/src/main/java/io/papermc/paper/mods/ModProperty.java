package io.papermc.paper.mods;

import net.kyori.adventure.key.Key;

/**
 * Represents a property of a mod sent by the client.
 */
public interface ModProperty {

    /**
     * Returns the key of this property.
     *
     * @return the property key
     */
    Key key();

    /**
     * Returns the value of this property.
     *
     * @return the property value
     */
    String value();
}
