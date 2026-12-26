package io.papermc.paper.registry.holder;

import io.papermc.paper.registry.PaperRegistries;
import io.papermc.paper.registry.RegistryElement;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.util.Conversions;
import java.util.function.Function;
import net.minecraft.core.Holder;
import org.bukkit.Keyed;
import org.bukkit.craftbukkit.CraftRegistry;
import org.jspecify.annotations.Nullable;

final class ReferenceRegistryHolderImpl<API extends Keyed & RegistryElement.Buildable<API, ENTRY, ?>, ENTRY, M> implements PaperReferenceHolder<API, ENTRY, M> { // TODO remove Keyed

    private final RegistryKey<API> registryKey;
    private final Holder.Reference<M> holder;
    private final Function<M, ? extends ENTRY> entryCreator;

    ReferenceRegistryHolderImpl(final Holder.Reference<M> holder, final Function<M, ? extends ENTRY> entryCreator) {
        this.registryKey = PaperRegistries.registryFromNms(holder.key().registryKey());
        this.holder = holder;
        this.entryCreator = entryCreator;
    }

    @Override
    public RegistryKey<API> registryKey() {
        return this.registryKey;
    }

    @Override
    public Holder.Reference<M> getHolder(final Conversions conversions) {
        return this.holder;
    }

    @Override
    public TypedKey<API> key() {
        return PaperRegistries.fromNms(this.holder.key());
    }

    private void checkBound() {
        if (!this.holder.isBound()) {
            throw new IllegalStateException("Holder for " + this.key() + " is not bound");
        }
    }

    @Override
    public API value() {
        this.checkBound();
        return CraftRegistry.minecraftHolderToBukkit(this.holder);
    }

    @Override
    public ENTRY entry() {
        this.checkBound();
        return this.entryCreator.apply(this.holder.value());
    }

    // equality is based only on the referenced key, see RegistryHolder.Reference
    @Override
    public boolean equals(final @Nullable Object o) {
        return this == o || (o instanceof final RegistryHolder.Reference<?, ?> other && this.key().equals(other.key()));
    }

    @Override
    public int hashCode() {
        return this.key().hashCode();
    }

    @Override
    public String toString() {
        return "ReferenceRegistryHolder[key=" + this.key() + "]";
    }
}
