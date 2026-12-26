package org.bukkit.craftbukkit.inventory.view.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.view.builder.LocationInventoryViewBuilder;
import org.jspecify.annotations.Nullable;

public class CraftBlockEntityInventoryViewBuilder<V extends InventoryView> extends CraftAbstractLocationInventoryViewBuilder<V> {

    private final Block block;
    private final @Nullable CraftBlockInventoryBuilder builder;

    public CraftBlockEntityInventoryViewBuilder(
        final MenuType<?> handle,
        final Block block,
        final @Nullable CraftBlockInventoryBuilder builder
    ) {
        super(handle);
        this.block = block;
        this.builder = builder;
    }

    private CraftBlockEntityInventoryViewBuilder(final CraftBlockEntityInventoryViewBuilder<V> other) {
        super(other);
        this.block = other.block;
        this.builder = other.builder;
    }

    @Override
    protected AbstractContainerMenu buildContainer(final ServerPlayer player) {
        final Level level = this.world != null ? this.world : player.level();
        if (this.position == null) {
            return buildFakeBlockEntity(player, level, player.blockPosition());
        }

        final BlockEntity entity = level.getBlockEntity(this.position);
        if (!(entity instanceof final MenuConstructor container)) {
            return buildFakeBlockEntity(player, level, this.position);
        }

        final AbstractContainerMenu atBlock = container.createMenu(player.nextContainerCounter(), player.getInventory(), player);
        if (atBlock.getType() != super.handle) {
            return buildFakeBlockEntity(player, level, this.position);
        }

        if (!(entity instanceof final MenuProvider provider)) {
            throw new IllegalStateException("Provided blockEntity during MenuType creation can not find a default title! This is a bug!");
        }

        super.defaultTitle = provider.getDisplayName();
        return atBlock;
    }

    private AbstractContainerMenu buildFakeBlockEntity(final ServerPlayer player, final Level level, final BlockPos pos) {
        final MenuProvider inventory = this.builder.build(pos, this.block.defaultBlockState());
        if (inventory instanceof final BlockEntity blockEntity) {
            blockEntity.setLevel(level);
            // marks this as "not in world" for gating general level broadcasts
            blockEntity.real = false;
            super.defaultTitle = inventory.getDisplayName();
        }

        return inventory.createMenu(player.nextContainerCounter(), player.getInventory(), player);
    }

    @Override
    public LocationInventoryViewBuilder<V> copy() {
        return new CraftBlockEntityInventoryViewBuilder<>(this);
    }

    public interface CraftBlockInventoryBuilder {
        MenuProvider build(BlockPos pos, BlockState state);
    }
}
