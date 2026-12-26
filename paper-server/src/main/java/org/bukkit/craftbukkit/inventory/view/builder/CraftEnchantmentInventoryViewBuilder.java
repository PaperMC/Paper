package org.bukkit.craftbukkit.inventory.view.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import org.bukkit.inventory.view.EnchantmentView;
import org.bukkit.inventory.view.builder.LocationInventoryViewBuilder;

public class CraftEnchantmentInventoryViewBuilder extends CraftAbstractLocationInventoryViewBuilder<EnchantmentView> {

    public CraftEnchantmentInventoryViewBuilder(final MenuType<?> handle) {
        super(handle);
    }

    private CraftEnchantmentInventoryViewBuilder(final CraftEnchantmentInventoryViewBuilder other) {
        super(other);
    }

    @Override
    protected AbstractContainerMenu buildContainer(final ServerPlayer player) {
        final Level level = this.world != null ? this.world : player.level();
        if (this.position == null) {
            final BlockPos pos = player.blockPosition();
            super.defaultTitle = new EnchantingTableBlockEntity(pos, Blocks.ENCHANTING_TABLE.defaultBlockState()).getDisplayName();
            return new EnchantmentMenu(player.nextContainerCounter(), player.getInventory(), ContainerLevelAccess.create(level, pos));
        }

        final BlockEntity entity = level.getBlockEntity(this.position);
        if (entity instanceof final EnchantingTableBlockEntity enchantingBlockEntity) {
            super.defaultTitle = enchantingBlockEntity.getDisplayName();
        } else {
            super.defaultTitle = new EnchantingTableBlockEntity(this.position, Blocks.ENCHANTING_TABLE.defaultBlockState()).getDisplayName();
        }

        return new EnchantmentMenu(player.nextContainerCounter(), player.getInventory(), ContainerLevelAccess.create(level, this.position));
    }

    @Override
    public LocationInventoryViewBuilder<EnchantmentView> copy() {
        return new CraftEnchantmentInventoryViewBuilder(this);
    }
}
