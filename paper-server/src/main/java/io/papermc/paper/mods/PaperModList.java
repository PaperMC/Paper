package io.papermc.paper.mods;

import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public record PaperModList(List<ClientMod> mods) implements ModList {

    public PaperModList {
        mods = List.copyOf(mods);
    }

    public static PaperModList fromMinecraft(final Map<Identifier, Map<Identifier, String>> modProperties) {
        return new PaperModList(modProperties.entrySet().stream()
            .map(entry -> PaperClientMod.fromMinecraft(entry.getKey(), entry.getValue()))
            .map(ClientMod.class::cast)
            .toList()
        );
    }

    @Override
    public @Nullable ClientMod mod(final Key key) {
        return this.mods.stream()
            .filter(mod -> mod.key().equals(key))
            .findFirst()
            .orElse(null);
    }
}
