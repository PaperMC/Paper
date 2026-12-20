package org.bukkit.event.vehicle;

import org.bukkit.World;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a vehicle-related event.
 */
public abstract class VehicleEvent extends Event {

    protected Vehicle vehicle;

    protected VehicleEvent(@NotNull final Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    /**
     * Get the vehicle.
     *
     * @return the vehicle
     */
    @NotNull
    public final Vehicle getVehicle() {
        return this.vehicle;
    }

    // BEGIN Paper
    /**
     * Get the World the vehicle is located in
     *
     * @return World the vehicle is located in
     */
    @NotNull
    public final World getWorld() {
        return this.vehicle.getWorld();
    }
    // END Paper
}
