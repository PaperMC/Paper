package io.papermc.paper.configuration.docs;

import io.papermc.paper.configuration.Configuration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.geysermc.configurate.yaml.NodeStyle;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNodeIntermediary;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.HeaderMode;
import org.spongepowered.configurate.serialize.SerializationException;

/**
 * Writes a configuration's settings, defaults, comments and docs metadata as a structured YAML document,
 * for consumption by documentation tooling.
 *
 * <p>Format:</p>
 * <pre>{@code
 * schema-version: 1
 * config-version: <the config's _version>
 * settings:
 *   <key>:
 *     comment: <optional>
 *     callout: <optional, default|warning|danger>
 *     children: { <key>: ... }   # for sections and maps
 *     default: <value>           # for everything else
 *     vanilla: <optional, the value for Vanilla behavior, if it differs from the default>
 * }</pre>
 *
 * <p>Keys are kept in the order the configuration file uses.</p>
 */
public final class ConfigDocsExporter {

    public static final int SCHEMA_VERSION = 1;

    private ConfigDocsExporter() {
    }

    /**
     * Exports a configuration.
     *
     * @param config        the configuration with its default values
     * @param vanilla       the same configuration with its Vanilla values
     * @param configVersion the configuration's version
     * @param file          the file to write to
     * @throws IOException  if the file can't be written
     */
    public static void export(final ConfigurationNode config, final ConfigurationNode vanilla, final int configVersion, final Path file) throws IOException {
        final BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("schema-version").raw(SCHEMA_VERSION);
        root.node("config-version").raw(configVersion);
        writeChildren(config, vanilla, root.node("settings"));

        Files.createDirectories(file.toAbsolutePath().getParent());
        YamlConfigurationLoader.builder()
            .indent(2)
            .nodeStyle(NodeStyle.BLOCK)
            .headerMode(HeaderMode.NONE)
            .commentsEnabled(false)
            .path(file)
            .build()
            .save(root);
    }

    private static void writeChildren(final ConfigurationNode source, final ConfigurationNode vanilla, final ConfigurationNode destination) throws SerializationException {
        destination.raw(Map.of()); // keep empty sections as maps
        for (final Map.Entry<Object, ? extends ConfigurationNode> entry : source.childrenMap().entrySet()) {
            if (Configuration.VERSION_FIELD.equals(entry.getKey())) {
                continue;
            }
            writeEntry(entry.getValue(), vanilla.node(entry.getKey()), destination.node(entry.getKey()));
        }
    }

    private static void writeEntry(final ConfigurationNode source, final ConfigurationNode vanilla, final ConfigurationNode destination) throws SerializationException {
        final String comment = source instanceof final CommentedConfigurationNodeIntermediary<?> commented ? commented.comment() : null;
        if (comment != null) {
            destination.node("comment").raw(comment);
        }
        final DocsCallout.Severity callout = source.ownHint(DocsHints.CALLOUT);
        if (callout != null) {
            destination.node("callout").raw(callout.name().toLowerCase(Locale.ROOT));
        }

        if (source.isMap() && !source.empty()) {
            writeChildren(source, vanilla, destination.node("children"));
        } else {
            destination.node("default").from(source);
            if (!vanilla.virtual() && !Objects.equals(source.raw(), vanilla.raw())) {
                destination.node("vanilla").from(vanilla);
            }
        }
    }
}
