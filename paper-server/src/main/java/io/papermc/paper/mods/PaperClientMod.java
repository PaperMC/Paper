package io.papermc.paper.mods;

import java.util.Collection;
import java.util.Map;
import net.kyori.adventure.key.Key;
import org.jspecify.annotations.Nullable;

public final class PaperClientMod implements ClientMod {

    private final Key key;
    private final Map<Key, PaperModProperty> properties;

    PaperClientMod(final Key key, final Map<Key, PaperModProperty> properties) {
        this.key = key;
        this.properties = Map.copyOf(properties);
    }

    @Override
    public Key key() {
        return this.key;
    }

    @Override
    public Collection<PaperModProperty> properties() {
        return this.properties.values();
    }

    @Override
    public @Nullable PaperModProperty property(final Key key) {
        return this.properties.get(key);
    }
}
