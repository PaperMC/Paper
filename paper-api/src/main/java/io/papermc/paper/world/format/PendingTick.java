package io.papermc.paper.world.format;

import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.ApiStatus;

/**
 * A pending block or fluid tick stored in a chunk.
 *
 * <p>The position uses world block coordinates. The tick type is a block or fluid key
 * depending on whether the tick came from block or fluid tick data.</p>
 *
 * @param x        the world block x coordinate
 * @param y        the world block y coordinate
 * @param z        the world block z coordinate
 * @param type     the block or fluid type key
 * @param delay    the delay in ticks until the tick executes
 * @param priority the tick priority, from {@code -3} (highest) to {@code 3} (lowest)
 */
@ApiStatus.Experimental
public record PendingTick(int x, int y, int z, NamespacedKey type, int delay, int priority) {
}
