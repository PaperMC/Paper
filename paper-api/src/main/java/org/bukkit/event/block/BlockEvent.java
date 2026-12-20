package org.bukkit.event.block;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a block related event.
 */
public abstract class BlockEvent extends Event {

    protected Block block;

    protected BlockEvent(@NotNull final Block block) {
        this.block = block;
    }

    /**
     * Gets the block involved in this event.
     *
     * @return The Block which block is involved in this event
     */
    @NotNull
    public final Block getBlock() {
        return this.block;
    }

    // BEGIN Paper
    /**
     * Gets the World the block is located in
     *
     * @return World which the block is located in
     */
    @NotNull
    public final World getWorld() {
        return this.block.getWorld();
    }
    // END Paper
}
