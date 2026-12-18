package io.papermc.paper.mods;

import io.papermc.paper.adventure.PaperAdventure;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.minecraft.server.network.ClientDebugInfo;
import org.jspecify.annotations.Nullable;

public final class PaperModList implements ModList {

    private final Map<Key, ClientMod> mods;

    PaperModList(final Map<Key, ClientMod> mods) {
        this.mods = Map.copyOf(mods);
    }

    @Override
    public Collection<ClientMod> mods() {
        return this.mods.values();
    }

    @Override
    public @Nullable ClientMod mod(final Key key) {
        return this.mods.get(key);
    }

    public static PaperModList fromMinecraft(final @Nullable Map<ClientDebugInfo.PropertyKey, String> modProperties) {
        if (modProperties == null || modProperties.isEmpty()) {
            return new PaperModList(Map.of());
        }

        final Map<Key, Map<Key, PaperModProperty>> propertiesByMod = new HashMap<>();
        modProperties.forEach((propertyKey, value) -> {
            final Key mod = PaperAdventure.asAdventure(propertyKey.mod());
            final Key property = PaperAdventure.asAdventure(propertyKey.property());
            propertiesByMod.computeIfAbsent(mod, ignored -> new HashMap<>())
                .put(property, new PaperModProperty(property, value));
        });

        final Map<Key, ClientMod> convertedMods = new HashMap<>(propertiesByMod.size());
        propertiesByMod.forEach((key, properties) -> convertedMods.put(key, new PaperClientMod(key, properties)));
        return new PaperModList(convertedMods);
    }
}
