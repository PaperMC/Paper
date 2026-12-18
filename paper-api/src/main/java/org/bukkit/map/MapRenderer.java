package org.bukkit.map;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a renderer for a map.
 */
public abstract class MapRenderer {

    private boolean contextual;

    /**
     * Initialize the map renderer base to be non-contextual. See {@link
     * #isContextual()}.
     */
    public MapRenderer() {
        this(false);
    }

    /**
     * Initialize the map renderer base with the given contextual status.
     *
     * @param contextual Whether the renderer is contextual. See {@link
     *     #isContextual()}.
     */
    public MapRenderer(boolean contextual) {
        this.contextual = contextual;
    }

    /**
     * Get whether the renderer is contextual, i.e. has different canvases for
     * different players.
     *
     * @return True if contextual, false otherwise.
     */
    public final boolean isContextual() {
        return contextual;
    }

    /**
     * Gets whether this renderer allows its map to be unloaded.
     * <p>
     * Maps whose renderers were changed are normally kept loaded, since their
     * renderers would be lost when the map is read from disk again. If every
     * renderer that plugins added to a map allows unloading, the server may
     * unload it. The plugins that own the renderers must then restore them,
     * including removing any default renderer they removed, in
     * {@link org.bukkit.event.server.MapInitializeEvent}.
     * <p>
     * A map without any renderers is never unloaded, since there is no
     * renderer to allow it. To show nothing on a map and still allow it to be
     * unloaded, add a renderer that draws nothing and allows unloading instead
     * of removing all renderers.
     * <p>
     * An unloaded map stays in memory while anything still references its
     * {@link MapView}. To let it be freed, keep per-map state in the renderer
     * itself, or reference the map weakly, e.g. by its id or with a
     * {@link java.lang.ref.WeakReference}.
     * <p>
     * The return value should not change over the lifetime of the renderer.
     *
     * @return whether this renderer allows its map to be unloaded
     */
    public boolean allowsMapUnload() {
        return false;
    }

    /**
     * Initialize this MapRenderer for the given map.
     *
     * @param map The MapView being initialized.
     */
    public void initialize(@NotNull MapView map) {}

    /**
     * Render to the given map.
     *
     * @param map The MapView being rendered to.
     * @param canvas The canvas to use for rendering.
     * @param player The player who triggered the rendering.
     */
    public abstract void render(@NotNull MapView map, @NotNull MapCanvas canvas, @NotNull Player player);

}
