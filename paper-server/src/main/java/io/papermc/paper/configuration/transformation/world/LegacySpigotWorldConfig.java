package io.papermc.paper.configuration.transformation.world;

import io.papermc.paper.configuration.Configuration;
import io.papermc.paper.configuration.transformation.Transformations;
import com.google.common.primitives.Longs;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;
import org.spongepowered.configurate.transformation.TransformAction;

import static io.papermc.paper.configuration.transformation.Transformations.move;
import static org.spongepowered.configurate.NodePath.path;
import static org.spongepowered.configurate.transformation.TransformAction.remove;

public final class LegacySpigotWorldConfig {

    // hunger.* keeps its paths
    private static final String[] HUNGER_KEYS = {
        "jump-walk-exhaustion", "jump-sprint-exhaustion", "combat-exhaustion", "regen-exhaustion",
        "swim-multiplier", "sprint-multiplier", "other-multiplier"
    };

    private record LegacyStructureSeed(String spigotName, String structureSet, @Nullable Long defaultValue) {
    }

    private static final List<LegacyStructureSeed> LEGACY_STRUCTURE_SEEDS = List.of(
        new LegacyStructureSeed("village", "villages", 10387312L),
        new LegacyStructureSeed("desert", "desert_pyramids", 14357617L),
        new LegacyStructureSeed("igloo", "igloos", 14357618L),
        new LegacyStructureSeed("jungle", "jungle_temples", 14357619L),
        new LegacyStructureSeed("swamp", "swamp_huts", 14357620L),
        new LegacyStructureSeed("monument", "ocean_monuments", 10387313L),
        new LegacyStructureSeed("shipwreck", "shipwrecks", 165745295L),
        new LegacyStructureSeed("ocean", "ocean_ruins", 14357621L),
        new LegacyStructureSeed("outpost", "pillager_outposts", 165745296L),
        new LegacyStructureSeed("endcity", "end_cities", 10387313L),
        new LegacyStructureSeed("nether", "nether_complexes", 30084232L),
        new LegacyStructureSeed("mansion", "woodland_mansions", 10387319L),
        new LegacyStructureSeed("fossil", "nether_fossils", 14357921L),
        new LegacyStructureSeed("portal", "ruined_portals", 34222645L),
        new LegacyStructureSeed("ancientcity", "ancient_cities", 20083232L),
        new LegacyStructureSeed("trailruins", "trail_ruins", 83469867L),
        new LegacyStructureSeed("trialchambers", "trial_chambers", 94251327L),
        new LegacyStructureSeed("abandonedcamp", "abandoned_camp", 91231127L),
        new LegacyStructureSeed("buriedtreasure", "buried_treasures", 10387320L),
        new LegacyStructureSeed("mineshaft", "mineshafts", null),
        new LegacyStructureSeed("stronghold", "strongholds", null)
    );

    private LegacySpigotWorldConfig() {
    }

    /**
     * Migrates a spigot.yml {@code world-settings} section.
     *
     * @param node            the section to migrate
     * @param source          description of the section for logging
     * @param defaultsSection whether this is {@code world-settings.default}
     */
    public static void migrate(final ConfigurationNode node, final String source, final boolean defaultsSection) throws ConfigurateException {
        final ConfigurationNode legacy = node.copy();
        toNewFormat(defaultsSection).apply(node);
        node.removeChild(Configuration.LEGACY_CONFIG_VERSION_FIELD);
        final Set<NodePath> keptInPlace = Arrays.stream(HUNGER_KEYS).map(key -> path("hunger", key)).collect(Collectors.toSet());
        Transformations.removeUnmigrated(legacy, node, source, keptInPlace);
        pruneEmptyLegacySections(node);
    }

    public static ConfigurationTransformation toNewFormat(final boolean defaultsSection) {
        return ConfigurationTransformation.versionedBuilder()
            .versionKey(Configuration.LEGACY_CONFIG_VERSION_FIELD)
            .addVersion(Configuration.FINAL_LEGACY_SPIGOT_VERSION + 1, newFormatTransformation(defaultsSection))
            .build();
    }

    private static ConfigurationTransformation newFormatTransformation(final boolean defaultsSection) {
        final ConfigurationTransformation.Builder builder = ConfigurationTransformation.builder()
            // chunks
            .addAction(path("view-distance"), move(path("chunks", "view-distance")))
            .addAction(path("simulation-distance"), move(path("chunks", "simulation-distance")))
            .addAction(path("unload-frozen-chunks"), move(path("chunks", "unload-frozen-chunks")))
            // entities: spawning
            .addAction(path("mob-spawn-range"), move(entities("spawning", "mob-spawn-range")))
            .addAction(path("nerf-spawner-mobs"), move(entities("spawning", "spawner-mobs", "nerf")))
            .addAction(path("enable-zombie-pigmen-portal-spawns"), move(entities("spawning", "portal-zombified-piglins", "enabled")))
            .addAction(path("item-despawn-rate"), move(entities("spawning", "item-despawn-rate")))
            .addAction(path("arrow-despawn-rate"), move(entities("spawning", "arrow-despawn-rate")))
            .addAction(path("trident-despawn-rate"), move(entities("spawning", "trident-despawn-rate")))
            // entities: behavior
            .addAction(path("zombie-aggressive-towards-villager"), move(entities("behavior", "zombie-aggressive-towards-villager")))
            .addAction(path("merge-radius", "item"), move(entities("behavior", "merge-radius", "item")))
            .addAction(path("merge-radius", "exp"), move(entities("behavior", "merge-radius", "experience")))
            // entities: tracking range (spigot uses plurals, the paper section is singular)
            .addAction(path("entity-tracking-range", "players"), move(entities("tracking-range", "player")))
            .addAction(path("entity-tracking-range", "animals"), move(entities("tracking-range", "animal")))
            .addAction(path("entity-tracking-range", "monsters"), move(entities("tracking-range", "monster")))
            .addAction(path("entity-tracking-range", "misc"), move(entities("tracking-range", "misc")))
            .addAction(path("entity-tracking-range", "display"), move(entities("tracking-range", "display")))
            .addAction(path("entity-tracking-range", "other"), move(entities("tracking-range", "other")))
            // collisions
            .addAction(path("max-entity-collisions"), move(path("collisions", "max-entity-collisions")))
            // environment
            .addAction(path("thunder-chance"), move(path("environment", "thunder-chance")))
            // hopper
            .addAction(path("hopper-amount"), move(path("hopper", "amount")))
            .addAction(path("hopper-can-load-chunks"), move(path("hopper", "can-load-chunks")))
            // tick rates
            .addAction(path("ticks-per", "hopper-transfer"), move(path("tick-rates", "hopper-transfer")))
            .addAction(path("ticks-per", "hopper-check"), move(path("tick-rates", "hopper-check")))
            .addAction(path("hanging-tick-frequency"), move(path("tick-rates", "hanging-entity-check")))
            .addAction(path("max-tick-time"), remove())
            // fixes
            .addAction(path("max-tnt-per-tick"), move(path("fixes", "max-tnt-per-tick")))
            // misc
            .addAction(path("dragon-death-sound-radius"), move(path("misc", "sound-radius", "dragon-death")))
            .addAction(path("wither-spawn-sound-radius"), move(path("misc", "sound-radius", "wither-spawn")))
            .addAction(path("end-portal-sound-radius"), move(path("misc", "sound-radius", "end-portal")))
            // only ever controlled SpigotWorldConfig's own startup logging, which no longer exists
            .addAction(path("verbose"), remove())
            .addAction(path("below-zero-generation-in-existing-chunks"), remove()); // moved to the global config

        // entity-activation-range.* keeps its key names, the section is just renamed
        for (final String key : new String[]{
            "animals", "monsters", "raiders", "misc", "water", "villagers", "flying-monsters",
            "villagers-work-immunity-after", "villagers-work-immunity-for", "villagers-active-for-panic",
            "tick-inactive-villagers", "ignore-spectators"
        }) {
            builder.addAction(path("entity-activation-range", key), move(entities("activation-range", key)));
        }
        for (final String category : new String[]{"animals", "monsters", "villagers", "flying-monsters"}) {
            for (final String suffix : new String[]{"max-per-tick", "every", "for"}) {
                final String key = category + "-" + suffix;
                builder.addAction(
                    path("entity-activation-range", "wake-up-inactive", key),
                    move(entities("activation-range", "wake-up-inactive", key))
                );
            }
        }

        // growth.<plant>-modifier -> growth-modifiers.<plant>, dropping the suffix
        for (final String[] pair : new String[][]{
            {"cactus", "cactus"}, {"cane", "cane"}, {"melon", "melon"}, {"mushroom", "mushroom"},
            {"pumpkin", "pumpkin"}, {"sapling", "sapling"}, {"beetroot", "beetroot"}, {"carrot", "carrot"},
            {"potato", "potato"}, {"torchflower", "torch-flower"}, {"wheat", "wheat"}, {"netherwart", "nether-wart"},
            {"vine", "vine"}, {"cocoa", "cocoa"}, {"bamboo", "bamboo"}, {"sweetberry", "sweet-berry"},
            {"kelp", "kelp"}, {"twistingvines", "twisting-vines"}, {"weepingvines", "weeping-vines"},
            {"cavevines", "cave-vines"}, {"glowberry", "glow-berry"}, {"pitcherplant", "pitcher-plant"}
        }) {
            builder.addAction(path("growth", pair[0] + "-modifier"), move(path("growth-modifiers", pair[1])));
        }

        // seed-<structure> -> structure-seeds.structure-sets.minecraft:<structure set>
        for (final LegacyStructureSeed seed : LEGACY_STRUCTURE_SEEDS) {
            final NodePath destination = path(StructureSeedsGeneration.STRUCTURE_SEEDS_KEY, StructureSeedsGeneration.STRUCTURE_SETS_KEY, Identifier.withDefaultNamespace(seed.structureSet()).toString());
            builder.addAction(path("seed-" + seed.spigotName()), seed(seed.defaultValue(), destination, defaultsSection, !seed.spigotName().equals("stronghold")));
        }
        builder.addAction(path("seed-slime"), seed(987234911L, entities("spawning", "slime-chunk-seed"), defaultsSection, true));

        return builder.build();
    }

    private static TransformAction seed(final @Nullable Long defaultValue, final NodePath destination, final boolean defaultsSection, final boolean intSeed) {
        return (_, value) -> {
            Long parsed = value.raw() instanceof final Number number ? Long.valueOf(number.longValue()) : Longs.tryParse(value.getString(""));
            if (parsed != null && intSeed) {
                parsed = (long) parsed.intValue(); // spigot.yml silently cut off the extra bits
            }
            if (parsed == null || (defaultsSection && parsed.equals(defaultValue))) {  // "default" or still at the Vanilla value
                value.raw(null);
                return null;
            }
            value.raw(parsed);
            return destination.array();
        };
    }

    public static void pruneEmptyLegacySections(final ConfigurationNode node) {
        for (final String legacy : new String[]{
            "entity-activation-range", "entity-tracking-range", "growth", "merge-radius", "ticks-per", "max-tick-time"
        }) {
            final ConfigurationNode child = node.node(legacy);
            if (!child.virtual() && isEffectivelyEmpty(child)) {
                node.removeChild(legacy);
            }
        }
    }

    private static boolean isEffectivelyEmpty(final ConfigurationNode node) {
        if (node.isMap()) {
            return node.childrenMap().values().stream().allMatch(LegacySpigotWorldConfig::isEffectivelyEmpty);
        }
        return node.empty();
    }

    private static NodePath entities(final String... other) {
        return Transformations.prefix("entities", other);
    }
}
