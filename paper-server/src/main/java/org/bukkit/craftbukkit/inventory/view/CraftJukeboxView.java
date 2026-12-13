package org.bukkit.craftbukkit.inventory.view;

import net.minecraft.world.inventory.JukeboxMenu;
import org.bukkit.craftbukkit.inventory.CraftInventoryView;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.JukeboxInventory;
import org.bukkit.inventory.view.JukeboxView;

public class CraftJukeboxView extends CraftInventoryView<JukeboxMenu, JukeboxInventory> implements JukeboxView {

    public CraftJukeboxView(final HumanEntity player, final JukeboxInventory viewing, final JukeboxMenu container) {
        super(player, viewing, container);
    }

}
