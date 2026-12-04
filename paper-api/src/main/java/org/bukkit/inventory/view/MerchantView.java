package org.bukkit.inventory.view;

import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;
import org.jetbrains.annotations.NotNull;

/**
 * An instance of {@link InventoryView} which provides extra methods related to
 * merchant view data.
 */
public interface MerchantView extends InventoryView {

    @NotNull
    @Override
    MerchantInventory getTopInventory();

    /**
     * Gets the merchant that this view is for.
     *
     * @return The merchant that this view uses
     */
    @NotNull
    Merchant getMerchant();

    /**
     * Resends the merchant's recipes to the viewer and recalculates the
     * trade result from the input items.
     * <p>
     * Changes to the merchant's recipes, like {@link Merchant#setRecipes(java.util.List)}
     * or {@link org.bukkit.inventory.MerchantRecipe#setUses(int)}, are not
     * shown to players already viewing the merchant until this is called.
     * <p>
     * Does nothing if this view is no longer open.
     */
    void updateRecipes();
}
