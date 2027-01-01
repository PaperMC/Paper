package io.papermc.paper.mods;

import net.kyori.adventure.key.Key;

public record PaperModProperty(Key key, String value) implements ModProperty {
}
