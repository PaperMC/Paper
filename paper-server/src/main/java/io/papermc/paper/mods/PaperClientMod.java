package io.papermc.paper.mods;

import io.papermc.paper.adventure.PaperAdventure;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public record PaperClientMod(Key key, List<ModProperty> properties) implements ClientMod {

    public PaperClientMod {
        properties = List.copyOf(properties);
    }

    static PaperClientMod fromMinecraft(final Identifier modId, final Map<Identifier, String> properties) {
        return new PaperClientMod(
            PaperAdventure.asAdventure(modId),
            properties.entrySet().stream()
                .map(entry -> new PaperModProperty(PaperAdventure.asAdventure(entry.getKey()), entry.getValue()))
                .map(ModProperty.class::cast)
                .toList()
        );
    }

    @Override
    public @Nullable ModProperty property(final Key key) {
        return this.properties.stream()
            .filter(property -> property.key().equals(key))
            .findFirst()
            .orElse(null);
    }
}
