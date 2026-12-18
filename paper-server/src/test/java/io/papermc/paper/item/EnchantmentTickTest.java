package io.papermc.paper.item;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.bukkit.support.RegistryHelper;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@VanillaFeature
class EnchantmentTickTest {

    private static Enchantment enchantment(final DataComponentMap components) {
        final Enchantment.EnchantmentDefinition definition = Enchantment.definition(HolderSet.direct(), 1, 1,
            Enchantment.constantCost(1), Enchantment.constantCost(1), 1, EquipmentSlotGroup.ANY);
        return new Enchantment(Component.empty(), definition, HolderSet.direct(), components);
    }

    @Test
    void skipsContextForMissingOrEmptyTickEffects() {
        final ServerLevel level = Mockito.mock(ServerLevel.class);
        final Entity entity = Mockito.mock(Entity.class);
        final EnchantedItemInUse item = new EnchantedItemInUse(ItemStack.EMPTY, null, null, ignored -> {});
        final DataComponentMap empty = DataComponentMap.builder().set(EnchantmentEffectComponents.TICK, List.of()).build();

        enchantment(DataComponentMap.EMPTY).tick(level, 1, item, entity);
        enchantment(empty).tick(level, 1, item, entity);

        Mockito.verifyNoInteractions(level, entity);
    }

    @Test
    void usesTheCurrentPositionWhenApplyingEachEffect() {
        final ServerLevel level = Mockito.mock(ServerLevel.class);
        final MinecraftServer server = Mockito.mock(MinecraftServer.class);
        Mockito.when(level.getServer()).thenReturn(server);
        Mockito.when(server.reloadableRegistries()).thenReturn(new ReloadableServerRegistries.Holder(RegistryHelper.registryAccess()));
        Mockito.when(level.getRandom()).thenReturn(RandomSource.create(40L));
        final Entity entity = Mockito.mock(Entity.class);
        final Vec3 moved = new Vec3(1, 2, 3);
        Mockito.when(entity.position()).thenReturn(Vec3.ZERO, Vec3.ZERO, moved);
        final EnchantedItemInUse item = new EnchantedItemInUse(ItemStack.EMPTY, null, null, ignored -> {});
        final EnchantmentEntityEffect first = Mockito.mock(EnchantmentEntityEffect.class);
        final EnchantmentEntityEffect last = Mockito.mock(EnchantmentEntityEffect.class);
        final DataComponentMap components = DataComponentMap.builder().set(EnchantmentEffectComponents.TICK, List.of(
            new ConditionalEffect<>(first, Optional.empty()),
            new ConditionalEffect<>(last, Optional.empty())
        )).build();

        enchantment(components).tick(level, 1, item, entity);

        final org.mockito.InOrder order = Mockito.inOrder(first, last);
        order.verify(first).apply(level, 1, item, entity, Vec3.ZERO);
        order.verify(last).apply(level, 1, item, entity, moved);
        order.verifyNoMoreInteractions();
    }
}
