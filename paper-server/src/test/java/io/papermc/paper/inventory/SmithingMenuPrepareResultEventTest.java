package io.papermc.paper.inventory;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@Normal
class SmithingMenuPrepareResultEventTest {

    @Test
    void firesPrepareResultEventOncePerSlotsChanged() {
        final ServerLevel level = mock(ServerLevel.class);
        final RecipeManager recipeManager = mock(RecipeManager.class);
        when(level.recipeAccess()).thenReturn(recipeManager);
        when(recipeManager.propertySet(any())).thenReturn(mock(RecipePropertySet.class));
        when(recipeManager.getRecipeFor(any(), any(), any())).thenReturn(Optional.empty());

        final Player player = mock(Player.class);
        when(player.level()).thenReturn(level);

        final SmithingMenu menu = new SmithingMenu(0, new Inventory(player, mock(EntityEquipment.class)));

        try (final MockedStatic<CraftEventFactory> factory = mockStatic(CraftEventFactory.class)) {
            menu.slotsChanged(menu.getSlot(0).container);

            factory.verify(
                () -> CraftEventFactory.callPrepareResultEvent(menu, SmithingMenu.RESULT_SLOT),
                times(1)
            );
        }
    }
}
