package io.papermc.paper.mods;

import java.util.Collection;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.Nullable;

/**
 * Represents a list of mods sent by the client.
 */
public interface ModList {

    /**
     * Returns a collection of mods sent by the client.
     * <br>
     * If the client didn't send this information, the collection will be empty.
     *
     * @return a collection of mods sent by the client
     */
    @Unmodifiable Collection<? extends ClientMod> mods();

    /**
     * Returns a mod sent by the client.
     *
     * @param key the key of the mod
     * @return the mod sent by the client, or {@code null} if not present
     */
    @Nullable ClientMod mod(Key key);
}
