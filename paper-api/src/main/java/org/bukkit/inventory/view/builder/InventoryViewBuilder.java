package org.bukkit.inventory.view.builder;

import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryView;
import org.jspecify.annotations.Nullable;

/**
 * Generic Builder for InventoryView's with no special attributes or parameters
 *
 * @param <V> the type of InventoryView created from this builder
 */
public interface InventoryViewBuilder<V extends InventoryView> {

    /**
     * Makes a copy of this builder
     *
     * @return a copy of this builder
     */
    InventoryViewBuilder<V> copy();

    /**
     * Sets the title of the builder
     *
     * @param title the title, or null for a default title
     * @return this builder
     */
    InventoryViewBuilder<V> title(final @Nullable Component title);

    /**
     * Sets a validator that must stay true for the view to remain open,
     * replacing any previously set validator.
     * <p>
     * The validator is tested with the viewer at least once per tick and
     * before handling their actions, in addition to the menu's own validity
     * checks (such as {@link LocationInventoryViewBuilder#checkReachable(boolean)}),
     * so it should be cheap. When it returns false, the viewer's actions are
     * ignored and the view is closed with
     * {@link org.bukkit.event.inventory.InventoryCloseEvent.Reason#CANT_USE}.
     *
     * @param validator the validator, or null to remove it
     * @return this builder
     */
    InventoryViewBuilder<V> validator(final @Nullable Predicate<? super HumanEntity> validator);

    /**
     * Builds this builder into a InventoryView
     *
     * @param player the player to assign to the view
     * @return the created InventoryView
     */
    V build(final HumanEntity player);
}
