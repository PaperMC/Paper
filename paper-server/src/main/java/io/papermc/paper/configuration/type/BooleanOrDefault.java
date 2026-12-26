package io.papermc.paper.configuration.type;

import java.lang.reflect.Type;
import java.util.Locale;
import org.apache.commons.lang3.BooleanUtils;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

public record BooleanOrDefault(@Nullable Boolean value) {
    public static final BooleanOrDefault USE_DEFAULT = new BooleanOrDefault(null);
    public static final TypeSerializer<BooleanOrDefault> SERIALIZER = new Serializer();
    private static final String DEFAULT_VALUE = "default";

    public boolean or(final boolean fallback) {
        return this.value == null ? fallback : this.value;
    }

    private static final class Serializer implements TypeSerializer<BooleanOrDefault> {

        @Override
        public BooleanOrDefault deserialize(final Type type, final ConfigurationNode node) throws SerializationException {
            final Object obj = node.rawScalar();
            if (obj instanceof final String string) {
                if (DEFAULT_VALUE.equalsIgnoreCase(string)) {
                    return USE_DEFAULT;
                }
                try {
                    return new BooleanOrDefault(BooleanUtils.toBoolean(string.toLowerCase(Locale.ROOT), "true", "false"));
                } catch (final IllegalArgumentException ex) {
                    throw new SerializationException(node, BooleanOrDefault.class, obj + " is not a boolean or '" + DEFAULT_VALUE + "'", ex);
                }
            } else if (obj instanceof final Boolean bool) {
                return new BooleanOrDefault(bool);
            }
            throw new SerializationException(node, BooleanOrDefault.class, obj + " is not a boolean or '" + DEFAULT_VALUE + "'");
        }

        @Override
        public void serialize(final Type type, final @Nullable BooleanOrDefault item, final ConfigurationNode node) {
            if (item == null) {
                node.raw(null);
                return;
            }
            final Boolean value = item.value;
            node.raw(value != null ? value : DEFAULT_VALUE);
            if (value != null) {
                node.hint(YamlConfigurationLoader.SCALAR_STYLE, null); // a quoted boolean would be written as !!bool 'true'
            }
        }
    }
}
