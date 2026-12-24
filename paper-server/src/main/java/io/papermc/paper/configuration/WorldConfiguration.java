package io.papermc.paper.configuration;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import com.mojang.logging.LogUtils;
import io.papermc.paper.FeatureHooks;
import io.papermc.paper.configuration.constraint.Constraints;
import io.papermc.paper.configuration.docs.DocsCallout;
import io.papermc.paper.configuration.mapping.MergeMap;
import io.papermc.paper.configuration.mapping.PostLoad;
import io.papermc.paper.configuration.mapping.SideEffect;
import io.papermc.paper.configuration.serializer.NbtPathSerializer;
import io.papermc.paper.configuration.serializer.collection.map.ThrowExceptions;
import io.papermc.paper.configuration.transformation.world.FeatureSeedsGeneration;
import io.papermc.paper.configuration.transformation.world.StructureSeedsGeneration;
import io.papermc.paper.configuration.type.BooleanOrDefault;
import io.papermc.paper.configuration.type.DespawnRange;
import io.papermc.paper.configuration.type.EngineMode;
import io.papermc.paper.configuration.type.fallback.ArrowDespawnRate;
import io.papermc.paper.configuration.type.number.BelowZeroToEmpty;
import io.papermc.paper.configuration.type.number.DoubleOr;
import io.papermc.paper.configuration.type.number.IntOr;
import io.papermc.paper.configuration.type.number.LongOr;
import io.papermc.paper.configuration.type.time.DateTimeFormatterOrDefault;
import io.papermc.paper.configuration.type.time.Duration;
import io.papermc.paper.configuration.type.time.DurationOrDisabled;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Required;
import org.spongepowered.configurate.objectmapping.meta.Setting;
import org.spongepowered.configurate.serialize.SerializationException;

@SuppressWarnings({"FieldCanBeLocal", "FieldMayBeFinal", "NotNullFieldNotInitialized", "InnerClassMayBeStatic"})
public class WorldConfiguration extends ConfigurationPart {
    private static final Logger LOGGER = LogUtils.getClassLogger();
    static final int CURRENT_VERSION = 33; // (when you change the version, change the comment, so it conflicts on rebases): split item frame map update interval

    private final transient Identifier worldKey;

    WorldConfiguration(final Identifier worldKey) {
        this.worldKey = worldKey;
    }

    public boolean isDefault() {
        return this.worldKey.equals(PaperConfigurations.WORLD_DEFAULTS_KEY);
    }

    /**
     * Changes the settings whose default differs from Vanilla behavior to their Vanilla values, including the
     * settings that fix Vanilla exploits.
     *
     * @param config the configuration to change
     */
    static void applyVanillaValues(final WorldConfiguration config) {
        config.entities.activationRange.animals = 0;
        config.entities.activationRange.monsters = 0;
        config.entities.activationRange.raiders = 0;
        config.entities.activationRange.misc = 0;
        config.entities.activationRange.water = 0;
        config.entities.activationRange.villagers = 0;
        config.entities.activationRange.flyingMonsters = 0;
        config.fixes.maxTntPerTick = 0;
        config.entities.spawning.maxArrowDespawnInvulnerability = IntOr.Disabled.DISABLED;
        config.entities.spawning.filterBadTileEntityNbtFromFallingBlocks = false;
        config.entities.spawning.filteredEntityTagNbtPaths = List.of();
        config.entities.spawning.perPlayerMobSpawns = false;
        config.entities.spawning.countAllMobsForSpawning = true;
        config.entities.spawning.duplicateUuid.mode = Entities.Spawning.DuplicateUUID.DuplicateUUIDMode.NOTHING;
        config.entities.behavior.phantomsDoNotSpawnOnCreativePlayers = false;
        config.entities.behavior.phantomsOnlyAttackInsomniacs = false;
        config.entities.behavior.onlyMergeItemsHorizontally = true;
        config.entities.behavior.cooldownFailedBeehiveReleases = false;
        config.entities.behavior.stuckEntityPoiRetryDelay = IntOr.Disabled.DISABLED;
        config.scoreboards.useVanillaWorldScoreboardNameColoring = true;
        config.maps.itemFrameCursorLimit = Integer.MAX_VALUE;
        config.unsupportedSettings.fixInvulnerableEndCrystalExploit = false;
        config.unsupportedSettings.disableWorldTickingWhenEmpty = true;
        config.hopper.cooldownWhenFull = false;
        config.collisions.maxEntityCollisions = Integer.MAX_VALUE;
        config.collisions.allowPlayerCrammingDamage = true;
        config.chunks.maxAutoSaveChunksPerTick = 200;
        config.chunks.minChunkUnloadCount = Integer.MAX_VALUE;
        config.chunks.delayChunkUnloadsBy = Duration.of("0s");
        config.misc.allowRemoteEnderDragonRespawning = true;
    }

    @Setting(Configuration.VERSION_FIELD)
    public int version = CURRENT_VERSION;

    public Anticheat anticheat;

    public class Anticheat extends ConfigurationPart {

        public AntiXray antiXray;

        public class AntiXray extends ConfigurationPart {
            @Comment("Controls the on/off state for the Anti-Xray system.")
            public boolean enabled = false;
            @Comment("""
                Sets the Anti-Xray engine mode. 1 replaces specified blocks (`hidden-blocks`) with other "fake" blocks, stone
                (deepslate at y < 0), netherrack, or `end_stone` based on the dimension. In contrast, 2 will replace both
                `hidden-blocks` and `replacement-blocks` with randomly generated `hidden-blocks`. Similarly to engine mode 2,
                mode 3 will replace each chunk layer with a random block from the `hidden-blocks` list.""")
            public EngineMode engineMode = EngineMode.HIDE;
            @Comment("""
                Sets the maximum height (y coordinate, starting from the bottom of the world) to which anti-xray will operate.
                Only integer multiples of 16 are accepted. All other values will be rounded down. The Minecraft Wiki page
                about Ore (https://minecraft.wiki/w/Ore) may be helpful in determining the best value for you.""")
            public int maxBlockHeight = 64;
            @Comment("""
                Radius for block updates which will be sent containing real block data when the client interacts with a block.
                Only values 0, 1, and 2 are accepted. Values smaller than 0 will be rounded up to 0, while values larger than
                2 will be rounded down to 2. 0 is only designed for testing purposes. Do not use it in production.""")
            public int updateRadius = 2;
            @Comment("""
                Whether to obfuscate blocks touching lava. Does not work well with non-stone-like ore textures. This is
                because lava, while being mostly opaque, does not cover blocks fully at the surface.""")
            public boolean lavaObscures = false;
            @Comment("""
                Whether to allow players with the `paper.antixray.bypass` permission to bypass anti-xray. Checking this
                permission is disabled by default as legacy permission plugins may struggle with the number of checks made.
                This should only be used with modern permission plugins.""")
            public boolean usePermission = false;
            @Comment("""
                With `engine-mode: 1`, these blocks will be replaced by stone (deepslate at y < 0), netherrack, or
                `end_stone`, based on the dimension. All types of air are ignored on this list.
                With `engine-mode: 2`, these blocks will be randomly placed in the world, replacing both `hidden-blocks` and
                `replacement-blocks`. Tile entities, such as chests or spawners, are not allowed on this list. Individual
                blocks may be added multiple times, increasing their chance of being placed.
                `engine-mode: 3` is very similar to 2, but these blocks will be randomly placed where each vertical chunk
                layer will take the same block from the list.""")
            public List<Block> hiddenBlocks = List.of(
                //<editor-fold desc="Anti-Xray Hidden Blocks" defaultstate="collapsed">
                Blocks.COPPER_ORE,
                Blocks.DEEPSLATE_COPPER_ORE,
                Blocks.RAW_COPPER_BLOCK,
                Blocks.GOLD_ORE,
                Blocks.DEEPSLATE_GOLD_ORE,
                Blocks.IRON_ORE,
                Blocks.DEEPSLATE_IRON_ORE,
                Blocks.RAW_IRON_BLOCK,
                Blocks.COAL_ORE,
                Blocks.DEEPSLATE_COAL_ORE,
                Blocks.LAPIS_ORE,
                Blocks.DEEPSLATE_LAPIS_ORE,
                Blocks.MOSSY_COBBLESTONE,
                Blocks.OBSIDIAN,
                Blocks.CHEST,
                Blocks.DIAMOND_ORE,
                Blocks.DEEPSLATE_DIAMOND_ORE,
                Blocks.REDSTONE_ORE,
                Blocks.DEEPSLATE_REDSTONE_ORE,
                Blocks.CLAY,
                Blocks.EMERALD_ORE,
                Blocks.DEEPSLATE_EMERALD_ORE,
                Blocks.ENDER_CHEST
                //</editor-fold>
            );
            @Comment("""
                With `engine-mode: 1`, replacement blocks are not used. Changing this list will have no effect.
                With `engine-mode: 2`, both `replacement-blocks` and `hidden-blocks` are randomly replaced by `hidden-blocks`.
                While tile entities are ignored in the `hidden-blocks` list, they may be added to the `replacement-blocks`
                list. All types of air blocks are ignored here.
                With `engine-mode: 3`, the behavior is the same as `engine-mode: 2`, but the `replacement-blocks` list is used
                to determine which blocks are used for each vertical chunk layer.""")
            public List<Block> replacementBlocks = List.of(Blocks.STONE, Blocks.OAK_PLANKS, Blocks.DEEPSLATE);
        }
    }

    public Entities entities;

    public class Entities extends ConfigurationPart {
        public MobEffects mobEffects;

        public class MobEffects extends ConfigurationPart {
            @Comment("If spiders should be immune to poison.")
            public boolean spidersImmuneToPoisonEffect = true;
            public ImmuneToWitherEffect immuneToWitherEffect;

            public class ImmuneToWitherEffect extends ConfigurationPart {
                @Comment("If withers should be immune to the wither effect.")
                public boolean wither = true;
                @Comment("If wither skeletons should be immune to the wither effect.")
                public boolean witherSkeleton = true;
            }

            public boolean configWitherImmunityOrTrue(final LivingEntity entity) {
                if (entity instanceof WitherBoss) return immuneToWitherEffect.wither;
                if (entity instanceof WitherSkeleton) return immuneToWitherEffect.witherSkeleton;
                return true;
            }
        }

        public ArmorStands armorStands;

        public class ArmorStands extends ConfigurationPart {
            @Comment("Instructs armor stand entities to do entity collision checks.")
            public boolean doCollisionEntityLookups = true;
            @Comment("Disable to prevent armor stands from ticking. Can improve performance with many armor stands.")
            public boolean tick = true;
        }

        public Markers markers;

        public class Markers extends ConfigurationPart {
            @Comment("Disable to prevent markers from ticking. This may affect how they behave as passengers of other entities.")
            public boolean tick = true;
        }

        public Sniffer sniffer;

        public class Sniffer extends ConfigurationPart {
            @Comment("The non-boosted hatch time, in ticks, a sniffer egg requires to hatch.")
            public IntOr.Default hatchTime = IntOr.Default.USE_DEFAULT;
            @Comment("""
                The boosted hatch time, in ticks, a sniffer egg requires to hatch. Boosted hatching occurs when planted on
                specific blocks.""")
            public IntOr.Default boostedHatchTime = IntOr.Default.USE_DEFAULT;
        }

        public Spawning spawning;

        public class Spawning extends ConfigurationPart {
            @Comment("The radius around a player, in chunks, that mobs may naturally spawn in.")
            public int mobSpawnRange = 8;
            @Comment("Mobs spawned by monster spawners.")
            public SpawnerMobs spawnerMobs;

            public class SpawnerMobs extends ConfigurationPart {
                @Comment("Spawn them without AI.")
                public boolean nerf = false;
                @Comment("Whether nerfed mobs still jump and float in water.")
                public boolean nerfedShouldJump = false;
            }

            @Comment("Zombified piglins spawned by nether portals.")
            public PortalZombifiedPiglins portalZombifiedPiglins;

            public class PortalZombifiedPiglins extends ConfigurationPart {
                @Comment("""
                    Whether to allow zombified piglins to spawn inside nether portals. This setting does not affect portal travel
                    for any mobs.""")
                public boolean enabled = true;
                @Comment("Spawn them without AI.")
                public boolean nerf = false;
            }

            @Comment("Ticks before a dropped item despawns. Per-item rates are set in `alt-item-despawn-rate`.")
            public int itemDespawnRate = 6000;
            @Comment("Ticks before a stuck arrow despawns.")
            public int arrowDespawnRate = 1200;
            @Comment("Ticks before a stuck trident despawns. Defaults to the arrow despawn rate.")
            public IntOr.Default tridentDespawnRate = IntOr.Default.USE_DEFAULT;
            @Comment("""
                The rate, in ticks, at which arrows shot from non-player entities are despawned. The default value uses
                `arrow-despawn-rate`.""")
            public ArrowDespawnRate nonPlayerArrowDespawnRate = ArrowDespawnRate.def(WorldConfiguration.this);
            @Comment("The rate, in ticks, at which arrows shot from players in creative mode are despawned.")
            public ArrowDespawnRate creativeArrowDespawnRate = ArrowDespawnRate.def(WorldConfiguration.this);
            @Comment("""
                Workaround for MC-125757 (https://bugs.mojang.com/browse/MC/issues/MC-125757). Makes all arrows advance
                their despawn timer as if they were stuck in the ground, after a delay (in ticks).""")
            public IntOr.Disabled maxArrowDespawnInvulnerability = new IntOr.Disabled(OptionalInt.of(200));
            @Comment("""
                Instructs the server to remove certain NBT data from falling blocks. **Note**: Some adventure maps may require
                this to be turned off to function correctly, but we do not recommend turning it off on a public server.""")
            public boolean filterBadTileEntityNbtFromFallingBlocks = true;
            @Comment("""
                A list of NBT tags that will be removed from the `entity_data` component on items which spawn entities. The
                format of these strings follows the same format used to select NBT tags in Vanilla commands. If the spawning
                was directly caused by a player and the player has the `minecraft.nbt.place` permission, the filter list will
                be ignored. The defaults are set to prevent entities from spawning or moving to a place other than the
                location they were placed. For example, if `Pos` wasn't included, a spawn egg could place an entity at any
                location.
                **Note**: Some adventure maps may require this to be an empty list to function correctly, but we do not
                recommend turning it off on a public server.""")
            public List<NbtPathArgument.NbtPath> filteredEntityTagNbtPaths = NbtPathSerializer.fromString(List.of("Pos", "Motion", "sleeping_pos"));
            @Comment("Whether to block players from changing the type of mob spawners with a spawn egg.")
            public boolean disableMobSpawnerSpawnEggTransformation = false;
            @Comment("""
                Determines whether the mob limit (`spawn-limits`) is counted per player or for the entire server. Enabling
                this setting results in roughly the same number of mobs, but with a more even distribution that prevents one
                player from using the entire mob cap and provides a more single-player like experience.""")
            public boolean perPlayerMobSpawns = true;
            @Comment("""
                Determines if the server attempts to start the ender dragon fight. Setting this to `false` will make the ender
                dragon not spawn in the end, even with a new world.""")
            public boolean scanForLegacyEnderDragon = true;
            @Comment("The constant used to determine how many mobs of each category are naturally spawned per world.")
            @MergeMap
            public Reference2IntMap<MobCategory> spawnLimits = Util.make(new Reference2IntOpenHashMap<>(NaturalSpawner.SPAWNING_CATEGORIES.length), map -> {
                map.put(MobCategory.MONSTER, 70);
                map.put(MobCategory.CREATURE, 10);
                map.put(MobCategory.WATER_CREATURE, 5);
                map.put(MobCategory.WATER_AMBIENT, 20);
                map.put(MobCategory.UNDERGROUND_WATER_CREATURE, 5);
                map.put(MobCategory.AXOLOTLS, 5);
                map.put(MobCategory.AMBIENT, 15);
            });
            @Comment("""
                The number of blocks away from a player at which mobs of each category despawn.
                - `soft`: mobs further away are randomly selected to be despawned.
                - `hard`: mobs further away are forcibly despawned.

                Both take a single value that is used horizontally and vertically, or separate horizontal and vertical values.""")
            @MergeMap
            public Map<MobCategory, DespawnRangePair> despawnRanges = Arrays.stream(MobCategory.values()).collect(Collectors.toMap(Function.identity(), category -> DespawnRangePair.createDefault()));
            @Comment("""
                The shape of the despawn range. Can be one of the following values:
                - `ELLIPSOID`: The despawn range is an ellipsoid, with the horizontal and vertical despawn ranges being
                  separate. This is the default Minecraft behavior.
                - `CYLINDER`: The vertical despawn range is checked separately from the horizontal despawn range, but the
                  horizontal despawn range is a circle.
                - `HYBRID`: Combines a configurable cube range with the vanilla 128-block ellipsoid range. This more closely
                  preserves vanilla behavior when modifying the horizontal despawn range, preventing the despawn area from
                  becoming excessively narrow vertically.""")
            public DespawnRange.Shape despawnRangeShape = DespawnRange.Shape.ELLIPSOID;
            @Comment("""
                How many ticks there are between attempts to spawn mobs of each category:
                `ambient` (bats), `axolotls`, `creature` (animals), `monster` (hostile monsters), `underground_water_creature`
                (glow squid), `water_ambient` (tropical fish) and `water_creature` (squid, dolphins).""")
            @MergeMap
            public Reference2IntMap<MobCategory> ticksPerSpawn = Util.make(new Reference2IntOpenHashMap<>(NaturalSpawner.SPAWNING_CATEGORIES.length), map -> {
                map.put(MobCategory.MONSTER, 1);
                map.put(MobCategory.CREATURE, 400);
                map.put(MobCategory.WATER_CREATURE, 1);
                map.put(MobCategory.WATER_AMBIENT, 1);
                map.put(MobCategory.UNDERGROUND_WATER_CREATURE, 1);
                map.put(MobCategory.AXOLOTLS, 1);
                map.put(MobCategory.AMBIENT, 1);
            });

            @ConfigSerializable
            public record DespawnRangePair(@Required DespawnRange hard, @Required DespawnRange soft) {
                public static DespawnRangePair createDefault() {
                    return new DespawnRangePair(
                        new DespawnRange(IntOr.Default.USE_DEFAULT),
                        new DespawnRange(IntOr.Default.USE_DEFAULT)
                    );
                }
            }

            @Comment("""
                A server-introduced despawn time after which entities of the listed types are forcefully despawned.
                If disabled or not specified, the entity despawns according to Vanilla rules.""")
            public @ThrowExceptions Reference2ObjectMap<EntityType<?>, IntOr.Disabled> despawnTime = Util.make(new Reference2ObjectOpenHashMap<>(), map -> {
                map.put(EntityTypes.SNOWBALL, IntOr.Disabled.DISABLED);
                map.put(EntityTypes.LLAMA_SPIT, IntOr.Disabled.DISABLED);
            });

            @PostLoad
            public void precomputeDespawnDistances() throws SerializationException {
                for (final Map.Entry<MobCategory, DespawnRangePair> entry : this.despawnRanges.entrySet()) {
                    final MobCategory category = entry.getKey();
                    final DespawnRangePair range = entry.getValue();
                    range.hard().preComputed(category.getDespawnDistance(), category.getSerializedName());
                    range.soft().preComputed(category.getNoDespawnDistance(), category.getSerializedName());
                }
            }

            public WaterAnimalSpawnHeight wateranimalSpawnHeight;

            public class WaterAnimalSpawnHeight extends ConfigurationPart {
                @Comment("""
                    The maximum height at which water animals will spawn. **Note**: The default value defers to Minecraft's
                    default setting, which as of 1.12 is the sea level of the world (usually Y: 64).""")
                public IntOr.Default maximum = IntOr.Default.USE_DEFAULT;
                @Comment("""
                    The minimum height at which water animals will spawn. **Note**: The default value defers to Minecraft's
                    default setting, which as of 1.12 is the sea level of the world (usually Y: 64).""")
                public IntOr.Default minimum = IntOr.Default.USE_DEFAULT;
            }

            public SlimeSpawnHeight slimeSpawnHeight;

            public class SlimeSpawnHeight extends ConfigurationPart {

                public SurfaceSpawnableSlimeBiome surfaceBiome;

                public class SurfaceSpawnableSlimeBiome extends ConfigurationPart {
                    @Comment("Sets the maximum Y position for natural Slime spawn in Surface Biomes.")
                    public double maximum = 70;
                    @Comment("Sets the minimum Y position for natural Slime spawn in Surface Biomes.")
                    public double minimum = 50;
                }

                public SlimeChunk slimeChunk;

                public class SlimeChunk extends ConfigurationPart {
                    @Comment("Sets the maximum Y position for natural Slime spawn in Slime Chunks.")
                    public double maximum = 40;
                }
            }

            public WanderingTrader wanderingTrader;

            public class WanderingTrader extends ConfigurationPart {
                @Comment("The length of the wandering trader spawn minute in ticks.")
                public int spawnMinuteLength = 1200;
                @Comment("Time between wandering trader spawn attempts in ticks.")
                public int spawnDayLength = net.minecraft.world.entity.npc.wanderingtrader.WanderingTraderSpawner.DEFAULT_SPAWN_DELAY;
                @Comment("How much the spawn chance will be increased on every failed wandering trader spawn.")
                public int spawnChanceFailureIncrement = 25;
                @Comment("The minimum chance that a wandering trader will be spawned.")
                public int spawnChanceMin = 25;
                @Comment("The maximum chance that a wandering trader will be spawned.")
                public int spawnChanceMax = 75;
            }

            @Comment("""
                Instructs the server to treat all chunks like slime chunks, allowing them to spawn in any chunk. This may
                actually decrease your chances of running into a Slime as they now have a much larger potential spawn area.""")
            public boolean allChunksAreSlimeChunks = false;
            @Comment("""
                The seed used to decide which chunks are slime chunks. Set to `default` to use the Vanilla value.""")
            public LongOr.Default slimeChunkSeed = LongOr.Default.USE_DEFAULT;
            @Comment("""
                Sets the chance that a "Skeleton Trap" (4 skeleton horsemen) will spawn in a thunderstorm. Takes a double
                between 0 and 1, where 0 is 0% chance.""")
            @BelowZeroToEmpty
            public DoubleOr.Default skeletonHorseThunderSpawnChance = DoubleOr.Default.USE_DEFAULT;
            @Comment("Sets whether iron golems can spawn in the air. Iron farms may break depending on this setting.")
            public boolean ironGolemsCanSpawnInAir = false;
            @Comment("Determines whether spawner mobs and other misc mobs are counted towards the global mob limit.")
            public boolean countAllMobsForSpawning = false;
            @Comment("""
                When set to `default`, the Vanilla default will be used (=0). Set to 15 or greater to revert to pre-1.18
                behavior.""")
            @BelowZeroToEmpty
            public IntOr.Default monsterSpawnMaxLightLevel = IntOr.Default.USE_DEFAULT;
            public DuplicateUUID duplicateUuid;

            public class DuplicateUUID extends ConfigurationPart {
                @Comment("""
                    Specifies the method the server uses to resolve entities with duplicate UUIDs. This can be one of the
                    following values:
                    - `SAFE_REGEN`: Regenerate a UUID for the entity, or delete it if they are close.
                    - `DELETE`: Delete the entity.
                    - `NOTHING`: Does nothing, not printing logs.
                    - `WARN`: Does nothing, printing logs.""")
                public DuplicateUUIDMode mode = DuplicateUUIDMode.SAFE_REGEN;
                @Comment("""
                    If multiple entities with duplicate UUIDs are within this many blocks, `SAFE_REGEN` will delete all but 1 of
                    them.""")
                public int safeRegenDeleteRange = 32;

                public enum DuplicateUUIDMode {
                    SAFE_REGEN, DELETE, NOTHING, WARN;
                }
            }
            public AltItemDespawnRate altItemDespawnRate;

            public class AltItemDespawnRate extends ConfigurationPart {
                @Comment("Determines if items will have different despawn rates.")
                public boolean enabled = false;
                @Comment("""
                    The time, in ticks, after which each listed item despawns. The item ids are the same as those used in the
                    `/give` command.
                    They can be viewed in-game by enabling advanced item tooltips with `F3 + H`; the id is shown at the bottom of
                    an item's tooltip.""")
                public Reference2IntMap<Item> items = new Reference2IntOpenHashMap<>(Map.of(Items.COBBLESTONE, 300));
            }
        }

        public Behavior behavior;

        public class Behavior extends ConfigurationPart {
            @Comment("Allows you to open chests even if they have a cat sitting on top of them.")
            public boolean disableChestCatDetection = false;
            @Comment("""
                Instructs the server to put a maximum value on experience orbs, preventing them all from merging down into 1
                single orb. A value of -1 instructs the server to use no max value, allowing them to merge down into a single
                orb. This is especially noticeable when defeating boss monsters.""")
            public int experienceMergeMaxValue = -1;
            @Comment("Sets whether to remove the dragon if it exists without a portal.")
            public boolean shouldRemoveDragon = false;
            @Comment("""
                Sets whether zombies and zombified piglins should target turtle eggs. Setting this to `false` may help with
                performance, as they won't search for nearby eggs.""")
            public boolean zombiesTargetTurtleEggs = true;
            @Comment("If piglins should attempt to guard chests when angered.")
            public boolean piglinsGuardChests = true;
            @Comment("""
                Modifies the speed that baby zombies move at, where 0.5 is 50% faster than the mob base speed, and -0.4 would
                be 40% slower.""")
            public double babyZombieMovementModifier = 0.5;
            @Comment("Whether spiders should be able to climb on the world border, as if it were a regular wall.")
            public boolean allowSpiderWorldBorderClimbing = true;

            private static final List<EntityType<?>> ZOMBIE_LIKE = List.of(EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.ZOMBIE_VILLAGER, EntityTypes.ZOMBIFIED_PIGLIN);
            @Comment("""
                The difficulties (`PEACEFUL`, `EASY`, `NORMAL`, `HARD`) at which each listed entity type attempts to break
                doors. Applies to vindicators and zombie-like entities (husks, zombies, zombie villagers and zombified
                piglins).""")
            @MergeMap
            public Map<EntityType<?>, List<Difficulty>> doorBreakingDifficulty = Util.make(new IdentityHashMap<>(), map -> {
                for (final EntityType<?> type : ZOMBIE_LIKE) {
                    map.put(type, Arrays.stream(Difficulty.values()).filter(Zombie.DOOR_BREAKING_PREDICATE).toList());
                }
                map.put(EntityTypes.VINDICATOR, Arrays.stream(Difficulty.values()).filter(Vindicator.DOOR_BREAKING_PREDICATE).toList());
            });

            @Comment("Disables creepers randomly leaving behind a lingering area effect cloud.")
            public boolean disableCreeperLingeringEffect = false;
            @Comment("Controls whether ender dragons should always drop dragon eggs on death.")
            public boolean enderDragonsDeathAlwaysPlacesDragonEgg = false;
            @Comment("Disables spawning of phantoms on players in creative mode.")
            public boolean phantomsDoNotSpawnOnCreativePlayers = true;
            @Comment("Prevents phantoms from attacking players who have slept.")
            public boolean phantomsOnlyAttackInsomniacs = true;
            @Comment("""
                Number of ticks a player must stay awake before phantoms can start spawning.
                Default (72000) is 3 Minecraft days, -1 disables phantom spawning.""")
            public int playerInsomniaStartTicks = 72000;
            @Comment("Sets the minimum number of seconds between phantom spawn attempts.")
            public int phantomsSpawnAttemptMinSeconds = 60;
            @Comment("Sets the maximum number of seconds between phantom spawn attempts.")
            public int phantomsSpawnAttemptMaxSeconds = 119;
            @Comment("""
                Makes parrots "sticky" so they do not fall off a player's shoulder when they move. Use crouch to shake them
                off.""")
            public boolean parrotsAreUnaffectedByPlayerMovement = false;
            @Comment("""
                Sets the chance for villager conversion to zombie villager. Set to `default` for default behavior based on
                game difficulty. Set to 0.0 to always have villagers die when killed by zombies. Set to 100.0 to always
                convert villagers to zombie villagers.""")
            @BelowZeroToEmpty
            public DoubleOr.Default zombieVillagerInfectionChance = DoubleOr.Default.USE_DEFAULT;
            public MobsCanAlwaysPickUpLoot mobsCanAlwaysPickUpLoot;

            public class MobsCanAlwaysPickUpLoot extends ConfigurationPart {
                @Comment("""
                    Instructs the server to allow zombies to pick up loot. If set to `false`, the probability that a zombie picks
                    up items depends on the world's difficulty (Vanilla behavior).""")
                public boolean zombies = false;
                @Comment("""
                    Instructs the server to allow skeletons to pick up loot. If set to `false`, the probability that a skeleton
                    picks up items depends on the world's difficulty (Vanilla behavior).""")
                public boolean skeletons = false;
            }

            @Comment("Instructs the server to disable critical hits in PvP, treating them as normal hits instead.")
            public boolean disablePlayerCrits = false;
            @Comment("Prevents merging items that are not on the same y level, preventing potential visual artifacts.")
            public boolean onlyMergeItemsHorizontally = false;
            public PillagerPatrols pillagerPatrols;

            public class PillagerPatrols extends ConfigurationPart {
                @Comment("Disables Pillager patrols and associated AI.")
                public boolean disable = false;
                @Comment("Modifies the spawn chance for patrols.")
                public double spawnChance = 0.2;
                public SpawnDelay spawnDelay;
                public Start start;

                public class SpawnDelay extends ConfigurationPart {
                    @Comment("Sets the delay to be independent for each player.")
                    public boolean perPlayer = false;
                    @Comment("Delay in ticks between patrol spawn attempts.")
                    public int ticks = 12000;
                }

                public class Start extends ConfigurationPart {
                    @Comment("Sets the start to be independent for each player.")
                    public boolean perPlayer = false;
                    @Comment("The day from which patrols can start to spawn.")
                    public int day = 5;
                }
            }

            @Comment("Adds a cooldown to bees being released after a failed release, which can occur if the hive is blocked or it being night.")
            public boolean cooldownFailedBeehiveReleases = true;
            @Comment("The delay before retrying POI acquisition when entity navigation is stuck. This will reduce pathfinding performance impact. Measured in ticks.")
            public IntOr.Disabled stuckEntityPoiRetryDelay = new IntOr.Disabled(OptionalInt.of(200));
            @Comment("If specified, this setting controls how often to tick inactive mobs' goal selectors. Higher values reduce the performance impact of ticking mobs that are far away. Measured in ticks.")
            public IntOr.Disabled inactiveMobGoalSelectorThrottleRate = IntOr.Disabled.DISABLED;
            @Comment("Whether zombies try to seek out and attack villagers.")
            public boolean zombieAggressiveTowardsVillager = true;

            @Comment("The radius, in blocks, within which dropped items and experience orbs merge.")
            public MergeRadius mergeRadius;

            public class MergeRadius extends ConfigurationPart {
                @Comment("The range, in blocks, that items combine within.")
                public double item = 0.5;
                @Comment("""
                    The range, in blocks, that experience orbs combine at when they spawn. This behavior is not present in Vanilla
                    and doesn't impact the usual merge range once spawned. Set to 0 or less to disable.""")
                public double experience = -1.0;
            }
        }

        @Comment("""
            The horizontal distance, in blocks, at which entities of each category are sent to players.
            Scaled by `entity-broadcast-range-percentage` in `server.properties`.""")
        public TrackingRange trackingRange;

        public class TrackingRange extends ConfigurationPart {
            public int player = 128;
            public int animal = 96;
            public int monster = 96;
            public int misc = 96;
            public int display = 128;
            public int other = 64;
        }

        @Comment("The distance, in blocks, at which entities of each category are ticked. Entities outside it are mostly frozen.")
        public ActivationRange activationRange;

        public class ActivationRange extends ConfigurationPart {
            public int animals = 32;
            public int monsters = 32;
            public int raiders = 64;
            @Comment("""
                The activation range for miscellaneous entities, including dropped items. Outside of this range, items moving
                through water streams may appear to visually lag, rubber-band, or move backward.""")
            public int misc = 16;
            public int water = 16;
            public int villagers = 32;
            public int flyingMonsters = 32;
            @Comment("The time in ticks a villager has to be inactive and working to be woken up.")
            public int villagersWorkImmunityAfter = 100;
            @Comment("How long a villager should be woken up for, in ticks, after `villagers-work-immunity-after`.")
            public int villagersWorkImmunityFor = 20;
            @Comment("Whether villagers stay active while panicking.")
            public boolean villagersActiveForPanic = true;
            @Comment("Whether to keep ticking villagers that are outside of their activation range.")
            public boolean tickInactiveVillagers = true;
            @Comment("Whether spectators are ignored, so that they do not activate entities within range.")
            public boolean ignoreSpectators = false;

            @Comment("Periodically wakes a limited number of deactivated entities so they do not stay frozen forever.")
            public WakeUpInactive wakeUpInactive;

            public class WakeUpInactive extends ConfigurationPart {
                @Comment("A limit of how many inactive animals can be woken up on the same tick.")
                public int animalsMaxPerTick = 4;
                @Comment("""
                    How often an inactive animal outside of range will be woken up, in ticks. This is a minimum due to being
                    limited to `animals-max-per-tick`.""")
                public int animalsEvery = 1200;
                @Comment("How long to wake an inactive animal up for, in ticks.")
                public int animalsFor = 100;
                @Comment("A limit of how many inactive monsters can be woken up on the same tick.")
                public int monstersMaxPerTick = 8;
                @Comment("""
                    How often an inactive monster outside of range will be woken up, in ticks. This is a minimum due to being
                    limited to `monsters-max-per-tick`.""")
                public int monstersEvery = 400;
                @Comment("How long to wake an inactive monster up for, in ticks.")
                public int monstersFor = 100;
                @Comment("A limit of how many inactive villagers can be woken up on the same tick.")
                public int villagersMaxPerTick = 4;
                @Comment("""
                    How often an inactive villager outside of range will be woken up, in ticks. This is a minimum due to being
                    limited to `villagers-max-per-tick`.""")
                public int villagersEvery = 600;
                @Comment("How long to wake an inactive villager up for, in ticks.")
                public int villagersFor = 100;
                @Comment("A limit of how many inactive flying monsters can be woken up on the same tick.")
                public int flyingMonstersMaxPerTick = 8;
                @Comment("""
                    How often an inactive flying monster outside of range will be woken up, in ticks. This is a minimum due to
                    being limited to `flying-monsters-max-per-tick`.""")
                public int flyingMonstersEvery = 200;
                @Comment("How long to wake an inactive flying monster up for, in ticks.")
                public int flyingMonstersFor = 100;
            }
        }

        public TrackingRangeY trackingRangeY;

        public class TrackingRangeY extends ConfigurationPart {
            @Comment("Enables separate ranges for tracking ranges in the vertical (Y) direction.")
            public boolean enabled = false;
            @Comment("Controls how far vertically in blocks players are tracked (sent to) the player.")
            public IntOr.Default player = IntOr.Default.USE_DEFAULT;
            @Comment("Controls how far vertically in blocks animals are tracked (sent to) the player.")
            public IntOr.Default animal = IntOr.Default.USE_DEFAULT;
            @Comment("Controls how far vertically in blocks monsters are tracked (sent to) the player.")
            public IntOr.Default monster = IntOr.Default.USE_DEFAULT;
            @Comment("Controls how far vertically in blocks miscellaneous are tracked (sent to) the player.")
            public IntOr.Default misc = IntOr.Default.USE_DEFAULT;
            @Comment("Controls how far vertically in blocks display entities are tracked (sent to) the player.")
            public IntOr.Default display = IntOr.Default.USE_DEFAULT;
            @Comment("Controls how far vertically in blocks other entities are tracked (sent to) the player.")
            public IntOr.Default other = IntOr.Default.USE_DEFAULT;

            public int get(Entity entity, int def) {
                if (entity instanceof EnderDragon) {
                    return -1; // Ender dragon is exempt
                } else if (entity instanceof Display) {
                    return display.or(def);
                } else if (entity instanceof Player) {
                    return player.or(def);
                } else if (entity instanceof HangingEntity || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
                    return misc.or(def);
                }
                switch (entity.activationType) {
                    case ANIMAL, WATER, VILLAGER -> {
                        return animal.or(def);
                    }
                    case MONSTER, FLYING_MONSTER, RAIDER -> {
                        return monster.or(def);
                    }
                    default -> {
                        return other.or(def);
                    }
                }
            }
        }
    }

    public Lootables lootables;

    public class Lootables extends ConfigurationPart {
        @Comment("""
            Instructs the server to automatically replenish lootable containers. This feature is useful for long-term
            worlds in which players are not expected to constantly explore to generate new chunks. Breaking such lootable
            containers disables replenishing after their initial looting.""")
        public boolean autoReplenish = false;
        @Comment("Prevents the same players from coming back and re-looting the same containers over and over.")
        public boolean restrictPlayerReloot = true;
        @Comment("""
            Per-player cooldown between reloots. Formatted as a duration with a single unit e.g. `10h` or `25m`. Supports
            `d`, `h`, `m`, and `s`.""")
        public DurationOrDisabled restrictPlayerRelootTime = DurationOrDisabled.USE_DISABLED;
        @Comment("""
            Resets the loot seed each time the lootable is refilled, effectively randomizing the new loot items on each
            refill.""")
        public boolean resetSeedOnFill = true;
        @Comment("""
            Sets the maximum number of times a lootable may be refilled. **Note**: The default value will allow a lootable
            to refill an infinite number of times.""")
        public int maxRefills = -1;
        @Comment("""
            The minimum amount of time that must pass before a lootable will be eligible to be refilled. Formatted as a
            duration with a single unit e.g. `10h` or `25m`. Supports `d`, `h`, `m`, and `s`.""")
        public Duration refreshMin = Duration.of("12h");
        @Comment("""
            The maximum amount of time that can pass before a lootable is refilled. Formatted as a duration with a single
            unit e.g. `10h` or `25m`. Supports `d`, `h`, `m`, and `s`.""")
        public Duration refreshMax = Duration.of("2d");
        @Comment("""
            Configures if breaking a shulker box via non-player means, e.g. a piston, should retain the shulker box's loot
            table if the shulker box has not been looted yet. Setting this option to `false` prevents players from moving
            shulker boxes with potentially refilling loot tables to new locations by breaking them via the likes of
            pistons.""")
        public boolean retainUnlootedShulkerBoxLootTableOnNonPlayerBreak = true;
    }

    public MaxGrowthHeight maxGrowthHeight;

    public class MaxGrowthHeight extends ConfigurationPart {
        @Comment("Maximum height cactus blocks will naturally grow to.")
        public int cactus = 3;
        @Comment("Maximum height sugar cane/reeds blocks will naturally grow to.")
        public int reeds = 3;
        public Bamboo bamboo;

        public class Bamboo extends ConfigurationPart {
            @Comment("Maximum height bamboo will naturally grow to.")
            public int max = BambooStalkBlock.MAX_HEIGHT;
            @Comment("Minimum height bamboo will naturally grow to.")
            public int min = 11;
        }
    }

    public Scoreboards scoreboards;

    public class Scoreboards extends ConfigurationPart {
        @Comment("""
            Instructs the server to always treat non-player entities as if they are never on a team. Disabling this may
            slightly decrease the amount of time the server spends calculating entity collisions.""")
        public boolean allowNonPlayerEntitiesOnScoreboards = true;
        @Comment("""
            Instructs the server to use the Vanilla scoreboard for player nickname coloring. Useful when playing on
            adventure maps made for the Vanilla server and client.""")
        public boolean useVanillaWorldScoreboardNameColoring = false;
    }

    @Comment("""
        Percentage chance that a growth tick actually advances the plant.
        100 is vanilla speed, 50 is half as fast, 200 is twice as fast.""")
    public GrowthModifiers growthModifiers;

    public class GrowthModifiers extends ConfigurationPart {
        public int cactus = 100;
        public int cane = 100;
        public int melon = 100;
        public int mushroom = 100;
        public int pumpkin = 100;
        public int sapling = 100;
        public int beetroot = 100;
        public int carrot = 100;
        public int potato = 100;
        public int torchFlower = 100;
        public int wheat = 100;
        public int netherWart = 100;
        public int vine = 100;
        public int cocoa = 100;
        public int bamboo = 100;
        public int sweetBerry = 100;
        public int kelp = 100;
        public int twistingVines = 100;
        public int weepingVines = 100;
        public int caveVines = 100;
        public int glowBerry = 100;
        public int pitcherPlant = 100;
    }

    @Comment("Exhaustion added by each action. Higher values make the hunger bar drain faster.")
    public Hunger hunger;

    public class Hunger extends ConfigurationPart {
        @Comment("How much exhaustion to give from jump walking.")
        public float jumpWalkExhaustion = 0.05f;
        @Comment("How much exhaustion to give from sprint jumping.")
        public float jumpSprintExhaustion = 0.2f;
        @Comment("How much exhaustion to give from attacking.")
        public float combatExhaustion = 0.1f;
        @Comment("How much exhaustion to give from regenerating health.")
        public float regenExhaustion = 6.0f;
        @Comment("""
            The exhaustion multiplier for when "swimming". This occurs when the player is:
            - actually swimming
            - walking underwater (eyes below surface)
            - walking on water (eyes above surface)""")
        public float swimMultiplier = 0.01f;
        @Comment("The exhaustion multiplier for sprinting on the ground.")
        public float sprintMultiplier = 0.1f;
        @Comment("The exhaustion multiplier for normal walking and crouching.")
        public float otherMultiplier = 0.0f;
    }

    @Comment("""
        Salts used when deciding where structures generate.
        Changing these changes where they appear in newly generated chunks.""")
    @Setting(StructureSeedsGeneration.STRUCTURE_SEEDS_KEY)
    public StructureSeeds structureSeeds;

    public class StructureSeeds extends ConfigurationPart {
        @Comment("Fills `structure-sets` with a random seed for every structure set that isn't listed yet.")
        @SuppressWarnings("unused") // Is used in StructureSeedsGeneration
        @Setting(StructureSeedsGeneration.GENERATE_KEY)
        public boolean generateRandomSeedsForAll = false;
        @Comment("""
            Seeds for structure sets, by structure set id, e.g. `minecraft:villages: 10387312`. Structure sets that are
            not listed use their vanilla (or datapack) value. The seed has to be a whole number between -2147483648 and
            2147483647 (32-bit). Only strongholds accept 64-bit values.
            For mineshafts and buried treasure, this replaces the salt used for their frequency check.""")
        @Setting(StructureSeedsGeneration.STRUCTURE_SETS_KEY)
        public Reference2LongMap<Holder<StructureSet>> structureSets = new Reference2LongOpenHashMap<>();
        private final transient Reference2LongMap<ResourceKey<StructureSet>> seedsByKey = new Reference2LongOpenHashMap<>();

        @PostLoad
        private void postLoad() {
            this.seedsByKey.clear();
            for (final Reference2LongMap.Entry<Holder<StructureSet>> entry : this.structureSets.reference2LongEntrySet()) {
                final Holder<StructureSet> holder = entry.getKey();
                final ResourceKey<StructureSet> key = holder.unwrapKey().orElseThrow();
                final long seed = entry.getLongValue();
                final StructurePlacement placement = holder.value().placement();
                if (placement instanceof ConcentricRingsStructurePlacement) {
                    this.seedsByKey.put(key, seed);
                } else if (placement instanceof RandomSpreadStructurePlacement) {
                    if (seed != (int) seed) {
                        LOGGER.warn("Ignoring structure seed {} for {} in world {}, seeds for this structure set have to be integers", seed, key.identifier(), WorldConfiguration.this.worldKey);
                        continue;
                    }
                    this.seedsByKey.put(key, seed);
                } else {
                    LOGGER.warn("Ignoring structure seed for {} in world {}, placement type {} does not support seeds", key.identifier(), WorldConfiguration.this.worldKey, placement.getClass().getSimpleName());
                }
            }
        }

        public OptionalLong seed(final ResourceKey<StructureSet> structureSet) {
            return this.seedsByKey.containsKey(structureSet) ? OptionalLong.of(this.seedsByKey.getLong(structureSet)) : OptionalLong.empty();
        }

        public @Nullable Integer intSeed(final ResourceKey<StructureSet> structureSet) {
            return this.seedsByKey.containsKey(structureSet) ? (int) this.seedsByKey.getLong(structureSet) : null;
        }
    }

    public Environment environment;

    public class Environment extends ConfigurationPart {
        @Comment("Disables thunderstorms.")
        public boolean disableThunder = false;
        @Comment("""
            The chance of lightning occurring during a thunderstorm, as a probability of 1/`thunder-chance` per chunk,
            every tick.""")
        public int thunderChance = 100000;
        @Comment("Disables ice and snow formation. This also causes cauldrons to no longer be filled by rain or snow.")
        public boolean disableIceAndSnow = false;
        @Comment("""
            Instructs the server to cache entity lookups during an explosion, rather than recalculating throughout the
            process. This speeds up explosions significantly.""")
        public boolean optimizeExplosions = false;
        @Comment("Instructs the server to completely block any knockback that occurs as a result of an explosion.")
        public boolean disableExplosionKnockback = false;
        @Comment("Instructs the server to generate bedrock as a single flat layer.")
        public boolean generateFlatBedrock = false;
        @Comment("Fixes MC-119599 (https://bugs.mojang.com/browse/MC/issues/MC-119599). Vanilla places snow on a chunk while generating that chunk's features, so tree parts that neighboring chunks generate into it afterwards are left without snow, causing snowless patches of leaves with straight edges at chunk borders. Vanilla also only places snow on the top block of each column, so lower leaf layers and the ground under leaves never get snow. When enabled, snow is placed again as neighboring chunks generate their features, including on lower leaf layers and the ground under leaves. This changes world generation and only affects newly generated chunks.")
        public boolean fixMissingTreeSnow = false;
        public FrostedIce frostedIce;
        @Comment("""
            The amount of void damage dealt per void damage attempt. May be set to `disabled` to completely disable void
            damage in the world.""")
        public DoubleOr.Disabled voidDamageAmount = new DoubleOr.Disabled(OptionalDouble.of(4));
        @Comment("The offset from a world's minimum build height at which entities should receive void damage.")
        public double voidDamageMinBuildHeightOffset = -64.0;

        public class FrostedIce extends ConfigurationPart {
            @Comment("Instructs the server to enable (and tick) frosted ice blocks.")
            public boolean enabled = true;
            public Delay delay;

            public class Delay extends ConfigurationPart {
                @Comment("Minimum RNG value to apply frosted-ice effects at.")
                public int min = 20;
                @Comment("Maximum RNG value to apply frosted-ice effects at.")
                public int max = 40;
            }
        }

        public TreasureMaps treasureMaps;
        public class TreasureMaps extends ConfigurationPart {
            @Comment("If villagers should trade treasure maps and treasure maps from chests should lead to a feature.")
            public boolean enabled = true;
            @NestedSetting({"find-already-discovered", "villager-trade"})
            @Comment("Instructs the server to target the first treasure location found for maps obtained via trading with villagers.")
            public boolean findAlreadyDiscoveredVillager = false;
            @NestedSetting({"find-already-discovered", "loot-tables"})
            @Comment("""
                Overrides the loot table-configured check for undiscovered structures. `default` allows loot tables to
                individually determine if the map should allow discovered locations in its search. All Vanilla loot tables
                default to skipping discovered locations so changing this to `false` would override that behavior and force
                them to search discovered locations.""")
            public BooleanOrDefault findAlreadyDiscoveredLootTable = BooleanOrDefault.USE_DEFAULT;
        }

        @Comment("Sets the minimum delay between fire ticks.")
        public int fireTickDelay = 30;
        @Comment("Sets the speed at which water flows while over lava.")
        public int waterOverLavaFlowSpeed = 5;
        @Comment("""
            The maximum range the server will use to look for an existing nether portal. If it can't find one in that
            range, it will generate a new one.""")
        public int portalSearchRadius = 128;
        @Comment("The maximum range the server will try to create a portal around when generating a new portal.")
        public int portalCreateRadius = 16;
        @Comment("Whether to apply Vanilla dimension scaling to `portal-search-radius`.")
        public boolean portalSearchVanillaDimensionScaling = true;
        @Comment("""
            Sets the level above which players in the nether will take void damage. This is a Vanilla-friendly way to
            restrict players from using the nether ceiling as a buildable area. Setting to `disabled` disables this
            feature.""")
        public IntOr.Disabled netherCeilingVoidDamageHeight = IntOr.Disabled.DISABLED;
        @Comment("""
            The maximum number of fluid ticks that can be processed in a single tick. This is a safety measure to prevent
            the server from hanging when there is a large number of fluid updates.""")
        public int maxFluidTicks = 65536;
        @Comment("""
            The maximum number of block ticks that can be processed in a single tick. This is a safety measure to prevent
            the server from hanging when there is a large amount of block updates.""")
        public int maxBlockTicks = 65536;
        @Comment("If the server should be able to locate structures in chunks that are outside the world border.")
        public boolean locateStructuresOutsideWorldBorder = false;
    }

    public Spawn spawn;

    public class Spawn extends ConfigurationPart {
        @Comment("Allows players to use signs while inside spawn protection.")
        public boolean allowUsingSignsInsideSpawnProtection = false;
    }

    public Maps maps;

    public class Maps extends ConfigurationPart {
        @Comment("The number of cursors (markers) allowed per map. A large number of cursors may be used to lag clients.")
        public int itemFrameCursorLimit = 128;
        @Comment("How often maps in item frames are updated and their pixels sent to players who only see them in item frames. Measured in ticks. When disabled, item frames no longer update their maps, so new frame markers are not added, and those players only get the map's pixels once, when they start tracking the frame.")
        @Constraints.Min(1)
        public IntOr.Disabled itemFrameMapUpdateInterval = new IntOr.Disabled(OptionalInt.of(10));
        @Comment("How often players who only see a map in item frames are sent its markers. Measured in ticks. When disabled, those players only get the markers once, when they start tracking the frame.")
        @Constraints.Min(1)
        public IntOr.Disabled itemFrameMapCursorUpdateInterval = new IntOr.Disabled(OptionalInt.of(50));
    }

    public Fixes fixes;

    public class Fixes extends ConfigurationPart {
        @Comment("""
            Whether items should be prevented from merging through walls. Enabling this will incur a performance
            degradation. This is only necessary when `entities.behavior.merge-radius.item` is large enough to merge items
            through walls.""")
        public boolean fixItemsMergingThroughWalls = false;
        @Comment("The maximum number of primed TNT entities ticked per tick. Set to 0 or below to disable the limit.")
        public int maxTntPerTick = 100;
        @Comment("Prevent enderpearls from storing the thrower when in an unloaded chunk.")
        public boolean disableUnloadedChunkEnderpearlExploit = false;
        @Comment("Instructs the server to keep Primed TNT entities from moving in flowing water.")
        public boolean preventTntFromMovingInWater = false;
        @Comment("""
            When set to `false`, loot tables will not attempt to split items with a stack size higher than the maximum
            into items of smaller stack sizes. This will prevent overstacked items from being lost or causing a chunk to
            become uninhabitable (due to players getting constantly kicked because of oversized packets) when a shulker
            box is broken in survival.""")
        public boolean splitOverstackedLoot = true;
        @Comment("""
            The height at which falling blocks will be removed from the server. A value of `disabled` will disable this
            feature.""")
        public IntOr.Disabled fallingBlockHeightNerf = IntOr.Disabled.DISABLED;
        @Comment("""
            The height at which Primed TNT entities will be removed from the server. A value of `disabled` will disable
            this feature.""")
        public IntOr.Disabled tntEntityHeightNerf = IntOr.Disabled.DISABLED;
    }

    @Comment("""
        The following settings are provided by Paper but are not officially supported. Use them at your own risk and
        they may be removed at any time.""")
    @DocsCallout(DocsCallout.Severity.DANGER)
    public UnsupportedSettings unsupportedSettings;

    public class UnsupportedSettings extends ConfigurationPart {
        @Comment("If set to `false`, the creation of invulnerable end crystals will be allowed. Fixes MC-108513 (https://bugs.mojang.com/browse/MC/issues/MC-108513).")
        public boolean fixInvulnerableEndCrystalExploit = true;
        @Comment("Stops the ticking of the world when there are no players or force loaded chunks present in the world.")
        public boolean disableWorldTickingWhenEmpty = false;
        public Ticking ticking;

        public class Ticking extends ConfigurationPart {
            @Comment("""
                Controls whether the server ticks chunks. This includes mob spawning, random block ticking, thunder, and ice
                and snow creation.""")
            public boolean chunks = true;
            @Comment("Controls whether the server ticks block entities.")
            public boolean blockEntities = true;
        }
    }

    public Hopper hopper;

    public class Hopper extends ConfigurationPart {
        @Comment("""
            Instructs the server to apply a short cooldown when the hopper is full, instead of constantly trying to pull
            new items.""")
        public boolean cooldownWhenFull = true;
        @Comment("The number of items a hopper moves at a time, limited to the stack size.")
        public int amount = 1;
        @Comment("Whether hoppers may load chunks to pull from or push into containers across a chunk border.")
        public boolean canLoadChunks = false;
        @Comment("""
            Completely disables the `InventoryMoveItemEvent` for hoppers. Dramatically improves hopper performance but
            will break protection plugins and any others that depend on this event.""")
        public boolean disableMoveEvent = false;
        @Comment("""
            Determines if hoppers will ignore containers inside occluding blocks, like a hopper minecart inside a sand
            block. Enabling this will improve performance for hoppers checking where to insert items.""")
        public boolean ignoreOccludingBlocks = false;
    }

    public Collisions collisions;

    public class Collisions extends ConfigurationPart {
        @Comment("Only calculate collisions if a player is one of the two entities colliding.")
        public boolean onlyPlayersCollide = false;
        @Comment("Whether vehicles should also be able to collide while `only-players-collide` is enabled.")
        public boolean allowVehicleCollisions = true;
        @Comment("""
            Sets whether climbing should bypass the entity cramming limit (`max_entity_cramming` game rule). If set to
            `true`, climbing entities will also be counted towards the entity cramming limit so that they can take
            suffocation damage.""")
        public boolean fixClimbingBypassingCrammingRule = false;
        @Comment("Instructs the server to stop processing collisions after this value is reached.")
        public int maxEntityCollisions = 8;
        @Comment("""
            Allows players to take damage from cramming when colliding with more entities than set in the
            `max_entity_cramming` game rule.""")
        public boolean allowPlayerCrammingDamage = false;
    }

    public Chunks chunks;

    public class Chunks extends ConfigurationPart {
        @Comment("Ticks between saves of this world. Set to 0 or below to disable automatic saving.")
        public int autoSaveInterval = 6000;
        @Comment("Per-world view distance. Defaults to the `server.properties` value.")
        public IntOr.Default viewDistance = IntOr.Default.USE_DEFAULT;
        @Comment("Per-world simulation distance. Defaults to the `server.properties` value.")
        public IntOr.Default simulationDistance = IntOr.Default.USE_DEFAULT;
        @Comment("Experimental option that controls whether chunks can unload while ticks are frozen via `/tick freeze`.")
        public boolean unloadFrozenChunks = false;
        @Comment("The maximum number of chunks the auto-save system will save in a single tick.")
        public int maxAutoSaveChunksPerTick = 24;
        @Comment("""
            If 0 or greater, set the chunk inhabited time to a fixed number. Fixed in this instance means static or
            unchanging. This is **not** fixing a bug. The timer is increased when chunks are kept loaded because of player
            activity.""")
        public int fixedChunkInhabitedTime = -1;
        @Comment("""
            The minimum number of eligible chunks to unload each tick. The chunks will unload from world chunk map, and
            save to disk asynchronously.
            See `min-chunk-unload-fraction` for more. Increasing these takes more tick time on chunk unloading, but may
            help with memory usage in specific scenarios.""")
        public int minChunkUnloadCount = 50;
        @Comment("""
            The minimum fraction of eligible chunks to unload each tick.
            The final number of chunk unloads per tick is the maximum of `min-chunk-unload-count` and
            `eligible-chunks * min-chunk-unload-fraction`.""")
        public double minChunkUnloadFraction = 0.05;
        @Comment("Sets whether the server will prevent players from moving into unloaded chunks or not.")
        public boolean preventMovingIntoUnloadedChunks = false;
        @Comment("""
            Delays chunk unloads by the specified time. Formatted as a duration with a single unit e.g. `10h` or `25m`.
            Supports `d`, `h`, `m`, and `s`.""")
        public Duration delayChunkUnloadsBy = Duration.of("10s");
        @Comment("""
            Limits the number of entities of each listed type that are saved and loaded per chunk. A value of -1 disables
            the limit for that type.
            **Any entity type may be added**, beyond the listed defaults.""")
        public Reference2IntMap<EntityType<?>> entityPerChunkSaveLimit = Util.make(new Reference2IntOpenHashMap<>(BuiltInRegistries.ENTITY_TYPE.size()), map -> {
            map.defaultReturnValue(-1);
            map.put(EntityTypes.EXPERIENCE_ORB, -1);
            map.put(EntityTypes.SNOWBALL, -1);
            map.put(EntityTypes.ENDER_PEARL, -1);
            map.put(EntityTypes.ARROW, -1);
            map.put(EntityTypes.FIREBALL, -1);
            map.put(EntityTypes.SMALL_FIREBALL, -1);
        });
        @Comment("Sets whether the server will flush chunks to disk when they are saved. This may have a performance impact.")
        public boolean flushRegionsOnSave = false;

        @SideEffect
        private void apply() {
            FeatureHooks.setPlayerChunkUnloadDelay(this.delayChunkUnloadsBy.ticks());
        }
    }

    public FishingTimeRange fishingTimeRange;

    public class FishingTimeRange extends ConfigurationPart {
        @Comment("The minimum number of RNG ticks needed to catch a fish.")
        public int minimum = 100;
        @Comment("The maximum number of RNG ticks before catching a fish.")
        public int maximum = 600;
    }

    public TickRates tickRates;

    public class TickRates extends ConfigurationPart {
        @Comment("""
            Sets the delay, in ticks, at which the server attempts to spread grass. Higher values will result in a slower
            spread.""")
        public int grassSpread = 1;
        @Comment("Ticks between hopper transfer attempts.")
        public int hopperTransfer = 8;
        @Comment("""
            Ticks a hopper waits before trying again after it could not move any item. 1 tries every tick, like vanilla.
            Keep this below `hopper-transfer`, otherwise a hopper can miss items that the hopper above it pushes onwards
            first.""")
        public int hopperCheck = 1;
        @Comment("Ticks between checks whether a hanging entity (item frame, painting) is still attached.")
        public int hangingEntityCheck = 100;

        @Comment("""
            The rate, in ticks, at which the server updates containers and inventories. Higher values than 1 can cause
            item desync/ghosting or make block breaking progress appear to reset randomly. It can also create visual
            artifacts mimicking server lag to clients, despite this not being the case.""")
        public int containerUpdate = 1;
        @Comment("""
            How often mob spawners should tick to calculate available spawn areas and spawn new entities into the world. A
            value of -1 will disable all spawners.""")
        public int mobSpawner = 1;
        @Comment("""
            Controls how frequently wet farmland blocks are ticked.
            Higher values slow down the rate at which farmland checks for moisture updates.
            Default (1) uses Vanilla behavior, -1 disables wet farmland random ticks.""")
        public int wetFarmland = 1;
        @Comment("""
            Controls how frequently dry farmland blocks are ticked.
            Higher values slow down the rate at which farmland checks for moisture updates.
            Default (1) uses Vanilla behavior, -1 disables dry farmland random ticks.""")
        public int dryFarmland = 1;
        @Comment("""
            Sets the tick rate of sensors, by entity type and sensor name. -1 uses Vanilla. The names might change between
            updates!""")
        public Table<EntityType<?>, String, Integer> sensor = Util.make(HashBasedTable.create(), table -> table.put(EntityTypes.VILLAGER, "secondarypoisensor", 40));
        @Comment("""
            Sets the tick rate of behaviors, by entity type and behavior name. -1 uses Vanilla. The names might change
            between updates!""")
        public Table<EntityType<?>, String, Integer> behavior = Util.make(HashBasedTable.create(), table -> table.put(EntityTypes.VILLAGER, "validatenearbypoi", -1));

        @PostLoad
        private void postLoad() {
            if (Configurations.WORLD_DEFAULTS_KEY.equals(WorldConfiguration.this.worldKey)) {
                return; // reported for each world that ends up with these values
            }
            if (this.hopperCheck > 1 && this.hopperCheck >= this.hopperTransfer) {
                LOGGER.warn(
                    "tick-rates.hopper-check ({}) is not below tick-rates.hopper-transfer ({}) in world {}. Stacked hoppers, such as item filters, can miss items; use a value from 1 to {}.",
                    this.hopperCheck, this.hopperTransfer, WorldConfiguration.this.worldKey, Math.max(1, this.hopperTransfer - 1)
                );
            }
        }
    }

    @Setting(FeatureSeedsGeneration.FEATURE_SEEDS_KEY)
    public FeatureSeeds featureSeeds;

    public class FeatureSeeds extends ConfigurationPart {
        @Comment("""
            Enables autofilling random seeds for all available features you haven't already set a seed to. Using this in a
            controlled environment is also a good way of receiving a full list of features you can set seeds for.""")
        @SuppressWarnings("unused") // Is used in FeatureSeedsGeneration
        @Setting(FeatureSeedsGeneration.GENERATE_KEY)
        public boolean generateRandomSeedsForAll = false;
        @Comment("""
            The population seed of each listed feature, by feature id. Takes any whole number in the 64-bit range
            (-9223372036854775808 to 9223372036854775807). If set to -1, the Vanilla population seed stays unchanged
            and will not be overridden by `generate-random-seeds-for-all`.""")
        @Setting(FeatureSeedsGeneration.FEATURES_KEY)
        public Reference2LongMap<Holder<Feature>> features = new Reference2LongOpenHashMap<>();

        @PostLoad
        private void postLoad() {
            this.features.defaultReturnValue(-1);
        }
    }

    public CommandBlocks commandBlocks;

    public class CommandBlocks extends ConfigurationPart {
        @Comment("Default Vanilla permission level for command blocks.")
        public int permissionsLevel = 2;
        @Comment("""
            Require that command blocks meet both the Bukkit permission requirements and the Vanilla permission level.
            Otherwise, only 1 of those is required.""")
        public boolean forceFollowPermLevel = true;
        @Comment("""
            The time format to use in command block outputs, accepts any `DateTimeFormatter` pattern.
            See https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/format/DateTimeFormatter.html.""")
        public DateTimeFormatterOrDefault timeFormatPattern = DateTimeFormatterOrDefault.USE_DEFAULT;
    }

    public Misc misc;

    public class Misc extends ConfigurationPart {
        @Comment("""
            The number of blocks that these sounds are audible in. Set to 0 to use the Vanilla default (64 blocks).
            Has no effect while the `global_sound_events` game rule is `true`, which is the default.""")
        public SoundRadius soundRadius;

        public class SoundRadius extends ConfigurationPart {
            public int dragonDeath = 0;
            public int witherSpawn = 0;
            public int endPortal = 0;
        }

        @Comment("""
            Controls whether the pathfinding of mobs is updated when a block is updated in the world. Disabling this
            option can improve the server performance significantly, while there is almost no noticeable effect on the
            game mechanics. This is recommended when there are lots of entities loaded, and you have automated farms or
            redstone clocks.""")
        public boolean updatePathfindingOnBlockUpdate = true;
        @Comment("Whether commands executed by sign click should show failure messages to players.")
        public boolean showSignClickCommandFailureMsgsToPlayer = false;
        @Comment("""
            Specifies the redstone implementation that the server uses. Alternative implementations can greatly reduce the
            lag caused by redstone dust by optimizing power calculations and reducing the number of block and shape
            updates emitted.
            - `VANILLA`: The Vanilla redstone implementation.
            - `EIGENCRAFT`: The Eigencraft redstone implementation by theosib.
            - `ALTERNATE_CURRENT`: The Alternate Current redstone implementation by Space Walker.

            Both the Eigencraft and Alternate Current implementations change the behavior of redstone dust.
            For Eigencraft, see theosib's comments at https://bugs.mojang.com/browse/MC/issues/MC-81098#comment-id-71035.
            For Alternate Current, see https://github.com/SpaceWalkerRS/alternate-current/blob/main/README.md.""")
        public RedstoneImplementation redstoneImplementation = RedstoneImplementation.VANILLA;
        @Comment("""
            Controls the order in which Alternate Current updates wires and neighboring blocks. Only has an effect when
            using the `ALTERNATE_CURRENT` redstone implementation. This can be one of the following values:
            - `HORIZONTAL_FIRST_OUTWARD`
            - `HORIZONTAL_FIRST_INWARD`
            - `VERTICAL_FIRST_OUTWARD`
            - `VERTICAL_FIRST_INWARD`""")
        public AlternateCurrentUpdateOrder alternateCurrentUpdateOrder = AlternateCurrentUpdateOrder.HORIZONTAL_FIRST_OUTWARD;
        @Comment("Instructs the server to never send the end game credits when leaving the End.")
        public boolean disableEndCredits = false;
        @Comment("""
            Configure the maximum distance of a leash. If the distance to the leashed entity is greater, the leash will
            break.""")
        public DoubleOr.Default maxLeashDistance = DoubleOr.Default.USE_DEFAULT;
        @Comment("""
            Determines if the server will interrupt a sprinting player if they are attacked. When set to `true`, you may
            be subject to a Vanilla bug where sprinting is stopped and started when attacking players.""")
        public boolean disableSprintInterruptionOnAttack = false;
        @Comment("Instructs the server to ignore shooter velocity when calculating the velocity of a fired arrow.")
        public boolean disableRelativeProjectileVelocity = false;
        @Comment("""
            Determines if the server uses legacy (pre-1.21.2) ender pearl behavior. If enabled, ender pearls will no
            longer load chunks and will not be saved with the launching player, instead being saved as independent
            entities in the world.""")
        public boolean legacyEnderPearlBehavior = false;
        @Comment("""
            Disables an optimization which verifies that end crystals placed in the end are placed on the portal frame
            before any attempt is made at respawning the ender dragon. Enabling this setting allows remote ender dragon
            respawning to work again.""")
        public boolean allowRemoteEnderDragonRespawning = false;

        public enum RedstoneImplementation {
            VANILLA, EIGENCRAFT, ALTERNATE_CURRENT
        }

        public enum AlternateCurrentUpdateOrder {
        	HORIZONTAL_FIRST_OUTWARD, HORIZONTAL_FIRST_INWARD, VERTICAL_FIRST_OUTWARD, VERTICAL_FIRST_INWARD
        }
    }
}
