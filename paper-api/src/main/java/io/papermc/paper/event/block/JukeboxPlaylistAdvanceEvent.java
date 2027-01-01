package io.papermc.paper.event.block;

import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

/**
 * Called when a jukebox in playlist mode is about to swap its disc with a disc
 * from the container above it.
 *
 * <p>The disc in {@link #getSlot()} of the
 * {@link #getPlaylistInventory() playlist inventory} moves into the jukebox,
 * and the jukebox's current disc, if any, moves into that slot.</p>
 *
 * <p>If cancelled, the jukebox may try again the next tick, so listeners
 * should be careful to implement checks in an efficient manner.</p>
 */
@NullMarked
public class JukeboxPlaylistAdvanceEvent extends BlockEvent implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final Inventory playlistInventory;
    private final int slot;
    private final ItemStack nextDisc;
    private final ItemStack currentDisc;

    private boolean cancelled;

    @ApiStatus.Internal
    public JukeboxPlaylistAdvanceEvent(final Block jukebox, final Inventory playlistInventory, final int slot, final ItemStack nextDisc, final ItemStack currentDisc) {
        super(jukebox);
        this.playlistInventory = playlistInventory;
        this.slot = slot;
        this.nextDisc = nextDisc;
        this.currentDisc = currentDisc;
    }

    /**
     * Gets the inventory of the container above the jukebox that discs are taken from.
     *
     * @return the playlist inventory
     */
    public Inventory getPlaylistInventory() {
        return this.playlistInventory;
    }

    /**
     * Gets the slot of the {@link #getPlaylistInventory() playlist inventory} holding the next disc.
     * The jukebox's current disc will be swapped into this slot.
     *
     * @return the slot
     */
    public int getSlot() {
        return this.slot;
    }

    /**
     * Gets the disc that will be moved from the playlist inventory into the jukebox.
     * Modifying the returned item will have no effect.
     *
     * @return the next disc
     */
    public ItemStack getNextDisc() {
        return this.nextDisc.clone();
    }

    /**
     * Gets the disc that will be moved from the jukebox into the playlist inventory.
     * Modifying the returned item will have no effect.
     *
     * @return the current disc, or an empty item if the jukebox is empty
     */
    public ItemStack getCurrentDisc() {
        return this.currentDisc.clone();
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(final boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
