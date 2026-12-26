package org.bukkit.event.server;

import org.bukkit.event.HandlerList;
import org.bukkit.map.MapView;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a map is initialized: when it is created, and each time it is
 * read from disk.
 * <p>
 * Maps that are no longer used may be unloaded, so a map can be initialized
 * more than once. Its previous {@link MapView} is then no longer used. Plugins
 * that customize maps should apply their changes, such as renderers, again in
 * this event.
 *
 * @see org.bukkit.map.MapRenderer#allowsMapUnload()
 */
public class MapInitializeEvent extends ServerEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final MapView mapView;

    @ApiStatus.Internal
    public MapInitializeEvent(@NotNull final MapView mapView) {
        this.mapView = mapView;
    }

    /**
     * Gets the map initialized in this event.
     *
     * @return Map for this event
     */
    @NotNull
    public MapView getMap() {
        return this.mapView;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
