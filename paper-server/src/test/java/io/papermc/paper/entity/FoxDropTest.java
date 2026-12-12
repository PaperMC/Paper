package io.papermc.paper.entity;

import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@VanillaFeature
class FoxDropTest {

    private static class TestFox extends Fox {
        TestFox(final ServerLevel level) {
            super(EntityTypes.FOX, level);
        }

        @Override
        public void dropAllDeathLoot(final ServerLevel level, final DamageSource source) {
            super.dropAllDeathLoot(level, source);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void babyFoxDropsHeldItemOnlyWhenMobDropsEnabled(final boolean mobDrops) {
        final ServerLevel level = mock(ServerLevel.class);
        final GameRules rules = mock(GameRules.class);
        when(level.getGameRules()).thenReturn(rules);
        when(rules.get(GameRules.MOB_DROPS)).thenReturn(mobDrops);
        final TestFox fox = mock(TestFox.class);
        fox.postDeathEventTasks = new ArrayList<>();
        when(fox.isBaby()).thenReturn(true);
        final ItemStack held = new ItemStack(Items.DIAMOND);
        when(fox.getItemBySlot(EquipmentSlot.MAINHAND)).thenReturn(held);
        final DamageSource source = mock(DamageSource.class);
        doCallRealMethod().when(fox).dropAllDeathLoot(level, source);

        fox.dropAllDeathLoot(level, source);

        verify(fox, times(mobDrops ? 1 : 0)).spawnAtLocation(level, held);
        verify(fox, never()).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        fox.postDeathEventTasks.forEach(Runnable::run);
        verify(fox, times(mobDrops ? 1 : 0)).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }
}
