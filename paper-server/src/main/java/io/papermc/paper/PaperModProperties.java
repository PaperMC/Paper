package io.papermc.paper;

import java.util.Map;
import net.kyori.adventure.key.Key;

public record PaperModProperties(Map<Key, String> properties) implements ModProperties {
}
