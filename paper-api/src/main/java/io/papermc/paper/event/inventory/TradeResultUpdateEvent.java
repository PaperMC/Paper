package io.papermc.paper.event.inventory;

import org.bukkit.event.HandlerList;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.view.MerchantView;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Called when the result of a merchant inventory is recalculated, for example after the
 * payment items or the selected trade change.
 * <p>
 * This may be called several times for a single action, and is also called when the payment
 * slots are emptied, without the result necessarily changing.
 */
@NullMarked
public class TradeResultUpdateEvent extends InventoryEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final @Nullable MerchantRecipe recipe;
    private final @Nullable ItemStack result;

    @ApiStatus.Internal
    public TradeResultUpdateEvent(final MerchantView view, final @Nullable MerchantRecipe recipe, final @Nullable ItemStack result) {
        super(view);
        this.recipe = recipe;
        this.result = result;
    }

    /**
     * Gets the recipe matching the payment items, if one is found. The recipe may be out of
     * stock, in which case {@link #getResult()} is {@code null}.
     *
     * @return the matching recipe, or {@code null} if none is found
     */
    public @Nullable MerchantRecipe getRecipe() {
        return this.recipe;
    }

    /**
     * Gets the calculated result.
     *
     * @return a copy of the result, or {@code null} if there is none
     */
    public @Nullable ItemStack getResult() {
        return this.result == null ? null : this.result.clone();
    }

    /**
     * Gets the merchant involved.
     *
     * @return the merchant
     */
    public Merchant getMerchant() {
        return this.getInventory().getMerchant();
    }

    @Override
    public MerchantInventory getInventory() {
        return (MerchantInventory) super.getInventory();
    }

    @Override
    public MerchantView getView() {
        return (MerchantView) super.getView();
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
