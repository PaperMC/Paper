package io.papermc.paper.event.inventory;

import com.destroystokyo.paper.event.inventory.PrepareResultEvent;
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
 * The result can only be taken while {@link #getRecipe()} is non-null and satisfied by the
 * payment items.
 */
@NullMarked
public class PrepareTradeResultEvent extends PrepareResultEvent {

    private final @Nullable MerchantRecipe recipe;

    @ApiStatus.Internal
    public PrepareTradeResultEvent(final MerchantView view, final @Nullable MerchantRecipe recipe, final @Nullable ItemStack result) {
        super(view, result);
        this.recipe = recipe;
    }

    /**
     * Gets the recipe matching the payment items, if any. The recipe may be out of stock, in
     * which case the result is empty.
     *
     * @return the matching recipe, or {@code null} if there is none
     */
    public @Nullable MerchantRecipe getRecipe() {
        return this.recipe;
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
}
