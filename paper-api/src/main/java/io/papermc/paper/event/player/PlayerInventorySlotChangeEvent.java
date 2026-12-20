package io.papermc.paper.event.player;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

/**
 * Called when a slot contents change in a player's inventory.
 */
@NullMarked
public class PlayerInventorySlotChangeEvent extends PlayerEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final int rawSlot;
    private final int slot;
    private final ItemStack oldItemStack;
    private final ItemStack newItemStack;
    private boolean triggerAdvancements = true;

    @Deprecated(forRemoval = true)
    @ApiStatus.Internal
    public PlayerInventorySlotChangeEvent(final Player player, final int rawSlot, final ItemStack oldItemStack, final ItemStack newItemStack) {
        this(player, rawSlot, player.getOpenInventory().convertSlot(rawSlot), oldItemStack, newItemStack);
    }

    @ApiStatus.Internal
    public PlayerInventorySlotChangeEvent(final Player player, final int rawSlot, final int slot, final ItemStack oldItemStack, final ItemStack newItemStack) {
        super(player);
        this.rawSlot = rawSlot;
        this.slot = slot;
        this.oldItemStack = oldItemStack;
        this.newItemStack = newItemStack;
    }

    /**
     * The raw slot number that was changed, relative to the inventory view
     * that detected the change.
     * <p>
     * This is not necessarily the view the player currently has open. For
     * example, changes to the armor and off-hand slots are detected by the
     * player's own inventory view, even while another inventory is open.
     * As the event does not expose which view detected the change, this value
     * is not safe to use with {@link Player#getOpenInventory()}. Use
     * {@link #getSlot()} to identify the changed slot regardless of the open
     * view.
     *
     * @return The raw slot number.
     */
    public int getRawSlot() {
        return this.rawSlot;
    }

    /**
     * The slot number that was changed in the player's inventory, ready for
     * passing to {@link Inventory#getItem(int)} on the inventory returned by
     * {@link Player#getInventory()}.
     * <p>
     * This does not depend on the inventory view the player currently has open.
     *
     * @return The slot number.
     */
    public int getSlot() {
        return this.slot;
    }

    /**
     * Clone of ItemStack that was in the slot before the change.
     *
     * @return The old ItemStack in the slot.
     */
    public ItemStack getOldItemStack() {
        return this.oldItemStack;
    }

    /**
     * Clone of ItemStack that is in the slot after the change.
     *
     * @return The new ItemStack in the slot.
     */
    public ItemStack getNewItemStack() {
        return this.newItemStack;
    }

    /**
     * Gets whether the slot change advancements will be triggered.
     *
     * @return Whether the slot change advancements will be triggered.
     */
    public boolean shouldTriggerAdvancements() {
        return this.triggerAdvancements;
    }

    /**
     * Sets whether the slot change advancements will be triggered.
     *
     * @param triggerAdvancements Whether the slot change advancements will be triggered.
     */
    public void setShouldTriggerAdvancements(final boolean triggerAdvancements) {
        this.triggerAdvancements = triggerAdvancements;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
