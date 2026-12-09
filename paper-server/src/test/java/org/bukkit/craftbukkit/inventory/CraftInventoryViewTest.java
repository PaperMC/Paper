package org.bukkit.craftbukkit.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerEquipment;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.bukkit.GameMode;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

@Normal
public class CraftInventoryViewTest {

    @Test
    public void testCountSlotsMatchesMenu() {
        Inventory playerInventory = new Inventory(null, new PlayerEquipment(null));
        InventoryMenu menu = new InventoryMenu(playerInventory, false, null);
        CraftInventoryCrafting top = new CraftInventoryCrafting(menu.craftSlots, menu.resultSlots);
        CraftHumanEntity player = mock(CraftHumanEntity.class);
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(player.getInventory()).thenReturn(new CraftInventoryPlayer(playerInventory));

        CraftInventoryView<InventoryMenu, CraftInventoryCrafting> view = new CraftInventoryView<>(player, top, menu);

        // The player inventory contains equipment slots that the menu does not expose,
        // so counting the inventories reports more slots than the view can actually serve.
        assertEquals(48, top.getSize() + view.getBottomInventory().getSize());
        assertEquals(46, menu.slots.size());
        assertEquals(menu.slots.size(), view.countSlots());
    }

    @Test
    public void testSlotTypeUsesMenuSlots() {
        Inventory playerInventory = new Inventory(null, new PlayerEquipment(null));
        TestMenu menu = new TestMenu(new SimpleContainer(27), playerInventory);
        CraftHumanEntity player = mock(CraftHumanEntity.class);
        when(player.getInventory()).thenReturn(new CraftInventoryPlayer(playerInventory));

        CraftInventoryView<TestMenu, CraftInventory> view = new CraftInventoryView<>(player, new CraftInventory(menu.top), menu);

        assertEquals(63, view.countSlots());
        assertEquals(SlotType.CONTAINER, view.getSlotType(53)); // last main inventory slot
        assertEquals(SlotType.QUICKBAR, view.getSlotType(54)); // first hotbar slot
        assertEquals(SlotType.QUICKBAR, view.getSlotType(62)); // last hotbar slot
    }

    private static final class TestMenu extends AbstractContainerMenu {
        private final SimpleContainer top;

        private TestMenu(final SimpleContainer top, final Inventory playerInventory) {
            super(MenuType.GENERIC_9x3, 0);
            this.top = top;
            for (int i = 0; i < top.getContainerSize(); i++) {
                this.addSlot(new Slot(top, i, 0, 0, Slot.Section.CONTAINER));
            }
            for (int i = 0; i < 36; i++) {
                this.addSlot(new Slot(playerInventory, i, 0, 0, i < 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR));
            }
        }

        @Override
        public boolean stillValid(final Player player) {
            return true;
        }

        @Override
        public ItemStack quickMoveStack(final Player player, final int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public org.bukkit.inventory.InventoryView getBukkitView() {
            return null;
        }
    }
}
