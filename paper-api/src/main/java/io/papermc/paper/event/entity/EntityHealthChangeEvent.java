package io.papermc.paper.event.entity;

import com.google.common.base.Preconditions;
import org.bukkit.entity.Damageable;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

/**
 * Called when an {@link org.bukkit.entity.Damageable} health is changed.
 */
@NullMarked
public class EntityHealthChangeEvent extends EntityEvent implements Cancellable {

    /**
     * The cause of the health change.
     */
    public enum Cause {
        /** The maximum health attribute changed. */
        ATTRIBUTE_UPDATE,
        /** Health was restored through healing. */
        HEAL,
        /** Health was reduced by damage. */
        DAMAGE,
        /** Health was loaded from saved data. */
        LOAD,
        /** Health was restored after a death protection. */
        RESURRECTION,
        /** Health was set through the API. */
        PLUGIN,
        /** The entity was killed by the {@link Damageable#kill()} method. */
        KILL,
        /** Health was changed by game test mechanic. */
        GAME_TEST,
        /** Health was changed because {@link org.bukkit.event.entity.EntityDeathEvent} was cancelled. */
        CANCELLED_DEATH,
        /** Health was changed because the {@link org.bukkit.entity.Player} respawned. */
        RESPAWN,
        /** Health was changed because the {@link org.bukkit.entity.Player} was reset. */
        RESET,
        /** Health was changed because the {@link org.bukkit.entity.Player}'s data is restored. */
        RESTORE,
        /** Health was changed because the {@link io.papermc.paper.entity.Bucketable} was placed by a bucket. */
        BUCKET,
        /** Health was changed because the {@link org.bukkit.EntityEffect#ENTITY_DEATH} is played. */
        DEATH_EFFECT,
        /** Health was changed because the {@link org.bukkit.entity.Wolf} was tamed. */
        TAMED,
        /** Health was changed because the entity is spawned. */
        SPAWN,
        /** Health was changed because the {@link org.bukkit.entity.EnderDragon} ticking. */
        ENDER_DRAGON_TICK,
        /** Health was changed because the {@link org.bukkit.entity.EnderDragon} died. */
        ENDER_DRAGON_DEATH,
        /** Health was changed because the {@link org.bukkit.entity.Wither} entered the invulnerable state. */
        WITHER_INVULNERABLE,
        /** Health was changed because the {@link org.bukkit.entity.Creaking} lost its protection from the {@link org.bukkit.block.CreakingHeart}. */
        CREAKING_HEART_DESTROYED,
        /** Health was changed because the {@link org.bukkit.entity.AbstractCubeMob} changed its size. */
        CUBE_SIZE_CHANGE,
        /** Health was changed because the {@link org.bukkit.entity.Zombie} became a leader zombie. */
        LEADER_ZOMBIE,
        /** The cause is unknown. */
        UNKNOWN
    }

    /**
     * Gets the source of this health change.
     *
     * @return the cause
     */
    public Cause getCause() {
        return this.cause;
    }

    private static final HandlerList HANDLER_LIST = new HandlerList();
    private boolean cancelled;
    private final Cause cause;
    private final double oldHealth;
    private double newHealth;

    @ApiStatus.Internal
    public EntityHealthChangeEvent(final Damageable entity, double oldHealth, double newHealth) {
        this(entity, oldHealth, newHealth, Cause.UNKNOWN);
    }

    @ApiStatus.Internal
    public EntityHealthChangeEvent(final Damageable entity, double oldHealth, double newHealth, final Cause cause) {
        super(entity);
        this.cause = cause;
        this.oldHealth = oldHealth;
        this.newHealth = newHealth;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(final boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    @Override
    public Damageable getEntity() {
        return (Damageable) super.getEntity();
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }

    /**
     * Gets the new after the change.
     *
     * @return The new health.
     */
    public double getNewHealth() {
        return newHealth;
    }

    /**
     * Gets the health before the change.
     *
     * @return The old health.
     */
    public double getOldHealth() {
        return oldHealth;
    }

    /**
     * Sets the health after the change.
     *
     * @param newHealth The new health.
     */
    public void setNewHealth(final double newHealth) {
        Preconditions.checkArgument(!Double.isNaN(newHealth) && newHealth >= 0, "New health must be non NaN and greater than or equal to 0");
        this.newHealth = newHealth;
    }
}
