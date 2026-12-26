package org.bukkit.inventory.view;

import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.JukeboxInventory;

/**
 * An instance of {@link InventoryView} which provides extra methods related to
 * jukebox view data.
 */
public interface JukeboxView extends InventoryView {

    @Override
    JukeboxInventory getTopInventory();
}
