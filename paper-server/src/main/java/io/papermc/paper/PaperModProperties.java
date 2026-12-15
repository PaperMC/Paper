package io.papermc.paper;

import java.util.List;
import net.kyori.adventure.key.Key;

public record PaperModProperties(Key key, List<String> properties) implements ModProperties {
}
