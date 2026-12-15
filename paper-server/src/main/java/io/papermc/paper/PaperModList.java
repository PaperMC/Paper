package io.papermc.paper;

import io.papermc.paper.adventure.PaperAdventure;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Unmodifiable;

public class PaperModList implements ModList {

    final Map<Key, ModProperties> mods = new HashMap<>();

    public PaperModList(final Map<Identifier, Map<Identifier, String>> modProperties) {
        modProperties.forEach((modId, properties) -> {
            final Map<Key, String> propertyMap = new HashMap<>();
            properties.forEach((key, value) -> propertyMap.put(PaperAdventure.asAdventure(key), value));
            this.mods.put(PaperAdventure.asAdventure(modId), new PaperModProperties(PaperAdventure.asAdventure(modId), List.copyOf(propertyMap.values())));
        });
    }

    @Override
    public @Unmodifiable Map<Key, ModProperties> mods() {
        return Collections.unmodifiableMap(this.mods);
    }

    @Override
    public String toString() {
        return "PaperModList{" +
                "mods=" + this.mods +
                '}';
    }
}
