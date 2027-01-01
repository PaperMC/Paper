package io.papermc.paper.event.block;

import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreakingHeart;
import org.bukkit.entity.Creaking;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockSpreadEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * This event is called when a Creaking Heart spreads resin clump to a new block.
 */
public class ResinClumpSpreadEvent extends BlockSpreadEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final @Nullable Entity causingEntity;

    @ApiStatus.Internal
    public ResinClumpSpreadEvent(
        final Block block,
        final Block source,
        final BlockState newState,
        final @Nullable Entity causingEntity
    ) {
        super(block, source, newState);
        this.causingEntity = causingEntity;
    }

    /**
     * Gets the creaking protecting the {@link #getSource()} block.
     *
     * @return the creaking, or {@code null}.
     */
    public @Nullable Creaking getCreaking() {
        if (this.getSource().getState() instanceof final CreakingHeart creakingHeart) {
            return creakingHeart.getCreaking();
        }
        return null;
    }

    /**
     * Gets the entity that caused this event, if any.
     * <br>
     * Ex: player damage a creaking.
     *
     * @return the entity that caused this event, or {@code null} if no entity caused this event.
     */
    public @Nullable Entity getCausingEntity() {
        return causingEntity;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
