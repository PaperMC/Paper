package io.papermc.paper.configuration.type.fallback;

import io.papermc.paper.configuration.WorldConfiguration;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import org.spongepowered.configurate.serialize.SerializationException;

public class ArrowDespawnRate extends FallbackValue.Int {

    ArrowDespawnRate(final Map<ContextKey<?>, Object> context, final Object value) throws SerializationException {
        super(context, fromObject(value));
    }

    private ArrowDespawnRate(final Map<ContextKey<?>, Object> context) {
        super(context, OptionalInt.empty());
    }

    @Override
    protected OptionalInt process(final int value) {
        return Util.negToDef(value);
    }

    @Override
    public Set<ContextKey<?>> required() {
        return Set.of(FallbackValue.WORLD_CONFIG);
    }

    @Override
    protected int fallback() {
        return this.get(FallbackValue.WORLD_CONFIG).entities.spawning.arrowDespawnRate;
    }

    public static ArrowDespawnRate def(final WorldConfiguration worldConfig) {
        return new ArrowDespawnRate(FallbackValue.WORLD_CONFIG.singleton(worldConfig));
    }
}
