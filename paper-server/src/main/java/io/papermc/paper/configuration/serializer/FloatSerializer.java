package io.papermc.paper.configuration.serializer;

import java.lang.reflect.Type;
import java.util.Objects;
import java.util.function.Predicate;
import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

/**
 * Writes floats as the double of their shortest representation.
 * Configurate otherwise for example turns {@code 0.1f} into {@code 0.10000000149011612}.
 */
public final class FloatSerializer extends ScalarSerializer<Float> {

    private static final ScalarSerializer<Float> DEFAULT = (ScalarSerializer<Float>) Objects.requireNonNull(TypeSerializerCollection.defaults().get(Float.class));
    public static final ScalarSerializer<Float> INSTANCE = new FloatSerializer();

    private FloatSerializer() {
        super(Float.class);
    }

    @Override
    public Float deserialize(final Type type, final Object obj) throws SerializationException {
        return DEFAULT.deserialize(type, obj);
    }

    @Override
    protected Object serialize(final Float item, final Predicate<Class<?>> typeSupported) {
        return typeSupported.test(Double.class) ? Double.parseDouble(item.toString()) : item.toString();
    }
}
