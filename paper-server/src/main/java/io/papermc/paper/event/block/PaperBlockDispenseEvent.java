package io.papermc.paper.event.block;

import net.minecraft.core.dispenser.DispenseBehavior;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jspecify.annotations.NullMarked;

/**
 * Server side subtype of the block dispense event used to track more state through the call chain.
 */
@NullMarked
public class PaperBlockDispenseEvent extends BlockDispenseEvent {

    public DispenseBehavior.DispenseResult result = null;

    public PaperBlockDispenseEvent(final Block block, final ItemStack item, final Vector velocity) {
        super(block, item, velocity);
    }

    public PaperBlockDispenseEvent trackResult(final DispenseBehavior.DispenseResult result) {
        this.result = result;
        return this;
    }
}
