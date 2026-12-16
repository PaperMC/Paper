package io.papermc.paper.configuration.transformation;

import java.util.Properties;
import java.util.function.Consumer;
import joptsimple.OptionSet;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.DedicatedServerSettings;

/**
 * Access to {@code server.properties} for transformations moving options between it and the Paper configs.
 */
public interface ServerPropertiesAccess {

    DedicatedServerProperties current();

    /**
     * Edits a copy of the raw properties, then reloads and saves {@code server.properties} from it.
     *
     * @param editor edits the raw properties
     */
    void update(Consumer<Properties> editor);

    static ServerPropertiesAccess of(final DedicatedServer server) {
        return of(server.settings, server.registryAccess(), server.options);
    }

    static ServerPropertiesAccess of(final DedicatedServerSettings settings, final HolderGetter.Provider registries, final OptionSet options) {
        return new ServerPropertiesAccess() {
            @Override
            public DedicatedServerProperties current() {
                return settings.getProperties();
            }

            @Override
            public void update(final Consumer<Properties> editor) {
                settings.update(config -> {
                    // same as Settings#cloneProperties, used by Settings.MutableValue#update
                    final Properties properties = new Properties();
                    properties.putAll(config.properties);
                    editor.accept(properties);
                    return config.reload(registries, properties, options);
                });
            }
        };
    }
}
