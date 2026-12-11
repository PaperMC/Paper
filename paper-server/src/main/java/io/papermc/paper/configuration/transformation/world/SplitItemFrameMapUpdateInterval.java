package io.papermc.paper.configuration.transformation.world;

import io.papermc.paper.configuration.type.number.IntOr;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;
import org.spongepowered.configurate.transformation.TransformAction;

import static org.spongepowered.configurate.NodePath.path;

/**
 * Players viewing a framed map received its pixels every {@code item-frame-cursor-update-interval}
 * ticks, and its cursors every 5 times that. Each rate now has its own setting, starting with the
 * rates that the old setting resulted in. A value of 0 or less disabled both.
 * <p>
 * Not versioned on this branch, the next world config versions are already taken by later Minecraft versions.
 */
public final class SplitItemFrameMapUpdateInterval implements TransformAction {

    private static final String MAPS_KEY = "maps";
    private static final String OLD_UPDATE_INTERVAL_KEY = "item-frame-cursor-update-interval";
    private static final String UPDATE_INTERVAL_KEY = "item-frame-map-update-interval";
    private static final String CURSOR_UPDATE_INTERVAL_KEY = "item-frame-map-cursor-update-interval";
    private static final int CURSOR_UPDATE_INTERVAL_MULTIPLIER = 5;

    private static final SplitItemFrameMapUpdateInterval INSTANCE = new SplitItemFrameMapUpdateInterval();

    private SplitItemFrameMapUpdateInterval() {
    }

    public static void apply(final ConfigurationTransformation.Builder builder) {
        builder.addAction(path(MAPS_KEY, OLD_UPDATE_INTERVAL_KEY), INSTANCE);
    }

    @Override
    public Object @Nullable [] visitPath(final NodePath path, final ConfigurationNode value) throws ConfigurateException {
        final int interval = value.getInt();
        final ConfigurationNode maps = value.parent();
        if (interval > 0) {
            maps.node(UPDATE_INTERVAL_KEY).set(interval);
            maps.node(CURSOR_UPDATE_INTERVAL_KEY).set((int) Math.min((long) interval * CURSOR_UPDATE_INTERVAL_MULTIPLIER, Integer.MAX_VALUE));
        } else {
            maps.node(UPDATE_INTERVAL_KEY).set(IntOr.Disabled.DISABLED);
            maps.node(CURSOR_UPDATE_INTERVAL_KEY).set(IntOr.Disabled.DISABLED);
        }
        value.raw(null);
        return null;
    }
}
