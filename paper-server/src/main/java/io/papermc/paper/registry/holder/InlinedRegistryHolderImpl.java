package io.papermc.paper.registry.holder;

import io.papermc.paper.registry.PaperRegistries;
import io.papermc.paper.registry.RegistryElement;
import io.papermc.paper.registry.RegistryKey;
import java.util.Objects;
import net.minecraft.core.Holder;
import org.bukkit.Keyed;
import org.bukkit.craftbukkit.CraftRegistry;
import org.jspecify.annotations.Nullable;

final class InlinedRegistryHolderImpl<API extends Keyed & RegistryElement.Buildable<API, ENTRY, ?>, ENTRY, M> implements RegistryHolder.Inlined<API, ENTRY> { // TODO remove Keyed

    private final RegistryKey<API> registryKey;
    private final ENTRY entry;
    private final Holder.Direct<M> holder;

    InlinedRegistryHolderImpl(final RegistryKey<API> registryKey, final ENTRY entry, final Holder.Direct<M> holder) {
        this.registryKey = registryKey;
        this.entry = entry;
        this.holder = holder;
    }

    @Override
    public RegistryKey<API> registryKey() {
        return this.registryKey;
    }

    @Override
    public ENTRY entry() {
        return this.entry;
    }

    Holder.Direct<M> holder() {
        return this.holder;
    }

    @Override
    public API value() {
        //noinspection RedundantTypeArguments
        return CraftRegistry.<API, M>minecraftHolderToBukkit(this.holder, PaperRegistries.registryToNms(this.registryKey));
    }

    // the entry is derived from the holder and doesn't implement equals, so it's excluded
    @Override
    public boolean equals(final @Nullable Object o) {
        if (this == o) return true;
        if (!(o instanceof final InlinedRegistryHolderImpl<?, ?, ?> other)) return false;
        return this.registryKey.equals(other.registryKey) && this.holder.equals(other.holder);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.registryKey, this.holder);
    }

    @Override
    public String toString() {
        return "InlinedRegistryHolder[registryKey=" + this.registryKey + ", value=" + this.holder.value() + "]";
    }
}
