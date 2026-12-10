package io.papermc.paper.configuration.type.fallback;

import io.papermc.paper.configuration.WorldConfiguration;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.SerializationException;

import static io.leangen.geantyref.GenericTypeReflector.erase;

public class FallbackValueSerializer extends ScalarSerializer<FallbackValue> {

    private static final Map<Class<?>, FallbackCreator<?>> REGISTRY = new HashMap<>();

    static {
        REGISTRY.put(ArrowDespawnRate.class, ArrowDespawnRate::new);
    }

    FallbackValueSerializer(final Map<FallbackValue.ContextKey<?>, Object> contextMap) {
        super(FallbackValue.class);
        this.contextMap = contextMap;
    }

    @FunctionalInterface
    private interface FallbackCreator<T extends FallbackValue> {
        T create(Map<FallbackValue.ContextKey<?>, Object> context, Object value) throws SerializationException;
    }

    private final Map<FallbackValue.ContextKey<?>, Object> contextMap;

    @Override
    public FallbackValue deserialize(final Type type, final Object obj) throws SerializationException {
        final FallbackCreator<?> creator = REGISTRY.get(erase(type));
        if (creator == null) {
            throw new SerializationException(type + " does not have a FallbackCreator registered");
        }
        return creator.create(this.contextMap, obj);
    }

    @Override
    protected Object serialize(final FallbackValue item, final Predicate<Class<?>> typeSupported) {
        return item.serialize();
    }

    public static FallbackValueSerializer create(final WorldConfiguration config, final Supplier<MinecraftServer> server) {
        return new FallbackValueSerializer(Map.of(FallbackValue.WORLD_CONFIG, config, FallbackValue.MINECRAFT_SERVER, server));
    }
}
