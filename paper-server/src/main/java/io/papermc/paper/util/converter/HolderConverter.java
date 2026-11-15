package io.papermc.paper.util.converter;

import io.papermc.paper.registry.PaperRegistries;
import io.papermc.paper.registry.RegistryKey;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * A converter for a value that is a single holder of a data-driven registry value,
 * which can also be read and written as a {@link io.papermc.paper.registry.holder.RegistryHolder}.
 *
 * @param registryKey      the registry of the held value
 * @param unwrap           gets the holder from the value
 * @param wrap             creates the value from a holder
 * @param elementConverter converts the held value
 * @param <V>              the vanilla value type
 * @param <M>              the registry value type
 * @param <A>              the API type
 */
public record HolderConverter<V, M, A>(
    ResourceKey<? extends Registry<M>> registryKey,
    Function<V, Holder<M>> unwrap,
    Function<Holder<M>, V> wrap,
    Converter<Holder<M>, A> elementConverter
) implements Converter<V, A> {

    public RegistryKey<?> apiRegistryKey() {
        return PaperRegistries.registryFromNms(this.registryKey);
    }

    @Override
    public V toVanilla(final A value) {
        return this.wrap.apply(this.elementConverter.toVanilla(value));
    }

    @Override
    public A fromVanilla(final V value) {
        return this.elementConverter.fromVanilla(this.unwrap.apply(value));
    }
}
