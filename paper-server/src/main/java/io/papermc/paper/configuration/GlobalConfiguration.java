package io.papermc.paper.configuration;

import com.mojang.logging.LogUtils;
import io.papermc.paper.configuration.constraint.Constraint;
import io.papermc.paper.configuration.constraint.Constraints;
import io.papermc.paper.configuration.docs.DocsCallout;
import io.papermc.paper.configuration.mapping.LoadEarly;
import io.papermc.paper.configuration.mapping.MergeMap;
import io.papermc.paper.configuration.mapping.PostLoad;
import io.papermc.paper.configuration.mapping.SideEffect;
import io.papermc.paper.configuration.serializer.collection.map.WriteKeyBack;
import io.papermc.paper.configuration.type.BooleanOrDefault;
import io.papermc.paper.configuration.type.number.DoubleOr;
import io.papermc.paper.configuration.type.number.IntOr;
import io.papermc.paper.util.sanitizer.ItemObfuscationBinding;
import io.papermc.paper.util.sanitizer.OversizedItemComponentSanitizer;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Required;
import org.spongepowered.configurate.objectmapping.meta.Setting;

@SuppressWarnings({"CanBeFinal", "FieldCanBeLocal", "FieldMayBeFinal", "NotNullFieldNotInitialized", "InnerClassMayBeStatic"})
public class GlobalConfiguration extends ConfigurationPart {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final int CURRENT_VERSION = 32; // (when you change the version, change the comment, so it conflicts on rebases): merge spigot.yml and bukkit.yml
    private static GlobalConfiguration instance;
    private static @Nullable Level levelBeforeDebug; // root log level to restore once logging.debug is turned off again
    public static boolean isFirstStart = false;
    public static GlobalConfiguration get() {
        return instance;
    }

    /**
     * Changes the settings whose default differs from Vanilla behavior to their Vanilla values, including the
     * settings that fix Vanilla exploits.
     *
     * @param config the configuration to change
     */
    static void applyVanillaValues(final GlobalConfiguration config) {
        config.spamLimiter.incomingPacketThreshold = IntOr.Disabled.DISABLED;
        config.unsupportedSettings.allowUnsafeEndPortalTeleportation = true;
        config.unsupportedSettings.skipTripwireHookPlacementValidation = true;
        config.unsupportedSettings.allowPermanentBlockBreakExploits = true;
        config.unsupportedSettings.allowPistonDuplication = true;
        config.unsupportedSettings.performUsernameValidation = false;
        config.unsupportedSettings.allowHeadlessPistons = true;
        config.unsupportedSettings.updateEquipmentOnPlayerActions = false;
        config.unsupportedSettings.oversizedItemComponentSanitizer = new OversizedItemComponentSanitizer.AssetOversizedItemComponentSanitizerConfiguration(
            new LinkedHashSet<>(List.of(DataComponents.CONTAINER, DataComponents.CHARGED_PROJECTILES, DataComponents.BUNDLE_CONTENTS)) // ordered, so the export is stable
        );
        config.commands.suggestPlayerNamesWhenNullTabCompletions = false;
        config.time.affectsAllWorlds = true;
        config.itemValidation.bookSize.pageMax = IntOr.Disabled.DISABLED;
        config.itemValidation.resolveSelectorsInBooks = true;
        config.packetLimiter.allPackets = config.packetLimiter.allPackets.disabled();
        config.packetLimiter.overrides = config.packetLimiter.overrides.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().disabled(), (first, second) -> first, LinkedHashMap::new));
        config.misc.maxJoinsPerTick = Integer.MAX_VALUE;
        config.misc.maxTrackingCombatEntries = IntOr.Disabled.DISABLED;
    }

    public ChunkLoadingBasic chunkLoadingBasic;

    public class ChunkLoadingBasic extends ConfigurationPart {
        @Comment("The maximum rate in chunks per second that the server will send to any individual player. Set to -1 to disable this limit.")
        public double playerMaxChunkSendRate = 75.0;

        @Comment("""
            The maximum rate at which chunks will load for any individual player. Note that this setting also affects
            chunk generations, since a chunk load is always first issued to test if a chunk is already generated. Set to
            -1 to disable this limit.""")
        public double playerMaxChunkLoadRate = 100.0;

        @Comment("The maximum rate at which chunks will generate for any individual player. Set to -1 to disable this limit.")
        public double playerMaxChunkGenerateRate = -1.0;
    }

    public ChunkLoadingAdvanced chunkLoadingAdvanced;

    public class ChunkLoadingAdvanced extends ConfigurationPart {
        @Comment("""
            Set to `true` if the server will match the chunk send radius that clients have configured in their view
            distance settings if the client is less-than the server's send distance.""")
        public boolean autoConfigSendDistance = true;

        @Comment("""
            Specifies the maximum amount of concurrent chunk loads that an individual player can have. Set to 0 to let the
            server configure it automatically per player, or set it to -1 to disable the limit.""")
        public int playerMaxConcurrentChunkLoads = 0;

        @Comment("""
            Specifies the maximum amount of concurrent chunk generations that an individual player can have. Set to 0 to
            let the server configure it automatically per player, or set it to -1 to disable the limit.""")
        public int playerMaxConcurrentChunkGenerates = 0;
    }
    static void set(final GlobalConfiguration instance) {
        GlobalConfiguration.instance = instance;
    }

    @Setting(Configuration.VERSION_FIELD)
    public int version = CURRENT_VERSION;

    public Messages messages;

    public class Messages extends ConfigurationPart {
        public Kick kick;

        public class Kick extends ConfigurationPart {
            @Comment("Message sent to players when Mojang's authentication servers are unreachable. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
            public Component authenticationServersDown = Component.translatable("multiplayer.disconnect.authservers_down");
            @Comment("Message sent to players when they are throttled for connecting too frequently. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
            public Component connectionThrottle = Component.text("Connection throttled! Please wait before reconnecting.");
            @Comment("Message sent to players who are detected flying. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
            public Component flyingPlayer = Component.translatable("multiplayer.disconnect.flying");
            @Comment("Message sent to players who are detected riding a flying vehicle. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
            public Component flyingVehicle = Component.translatable("multiplayer.disconnect.flying");
            @Comment("""
                Kick message for players that can't join because the whitelist is active, and for players that are kicked
                because they were removed from the whitelist or the whitelist was enabled, with `enforce-whitelist` enabled.
                Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).""")
            public Component whitelist = Component.translatable("multiplayer.disconnect.not_whitelisted");
            @Comment("""
                Kick message for players that can't join because the server doesn't have any open slots. Formatted using
                MiniMessage (https://docs.papermc.io/adventure/minimessage/).""")
            public Component serverFull = Component.translatable("multiplayer.disconnect.server_full");
            @Comment("""
                Kick message for players that can't join because the server version is newer than their client version.
                `%s` is replaced with the server version. Formatted using MiniMessage
                (https://docs.papermc.io/adventure/minimessage/).""")
            public Component outdatedClient = Component.translatable("multiplayer.disconnect.outdated_client");
            @Comment("""
                Kick message for players that can't join because the server version is older than their client version.
                `%s` is replaced with the server version. Formatted using MiniMessage
                (https://docs.papermc.io/adventure/minimessage/).""")
            public Component outdatedServer = Component.translatable("multiplayer.disconnect.outdated_server");
            @Comment("""
                Kick message for players when the server restarts, and for players that try to join while it is restarting.
                Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).""")
            public Component restart = Component.text("Server is restarting");
            @Comment("Kick message for players when the server shuts down. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
            public Component shutdown = Component.translatable("multiplayer.disconnect.server_shutdown");
        }

        @Comment("""
            Default message sent to players when they have insufficient permissions for an action, formatted with
            MiniMessage (https://docs.papermc.io/adventure/minimessage/). Plugins may override this for their commands.""")
        public Component noPermission = Component.text("I'm sorry, but you do not have permission to perform this command. Please contact the server administrators if you believe that this is in error.", NamedTextColor.RED);
        @Comment("Whether the server should use the player's display name (set by plugins) or actual name in quit messages.")
        public boolean useDisplayNameInQuitMessage = false;
        @Comment("""
            Whether the error message is sent when a command fails to parse, such as an unknown command or invalid
            arguments. When disabled, nothing is sent unless a plugin sets a message in `UnknownCommandEvent`.""")
        public boolean sendCommandParseFailureMessage = true;
    }

    public Spark spark;

    public class Spark extends ConfigurationPart {
        @Comment("Whether the bundled spark profiler should be enabled.")
        public boolean enabled = true;
        @Comment("""
            Whether the bundled spark profiler should be enabled as soon as possible. This can be useful for profiling the
            server during startup. By default, spark is enabled once the server has finished starting up (when the
            `Done (X.XXXs)! For help, type "help"` message is sent in the console).""")
        public boolean enableImmediately = false;
    }

    public Proxies proxies;

    public class Proxies extends ConfigurationPart {
        public BungeeCord bungeeCord;

        public class BungeeCord extends ConfigurationPart {
            @Comment("""
                Whether to enable BungeeCord support. This enables receiving forwarded player data and source IPs, and binding
                to unix domain sockets.""")
            public boolean enabled = false;
            @Comment("""
                Instructs the server how to handle player UUIDs and data when behind BungeeCord. Always set to match your
                proxy's `online-mode` setting.""")
            public boolean onlineMode = true;
        }

        public Velocity velocity;

        public class Velocity extends ConfigurationPart {
            @Comment("Whether the server should accept Velocity Modern Forwarding.")
            public boolean enabled = false;
            @Comment("""
                Instructs the server how to handle player UUIDs and data when behind Velocity. Always set to match your
                proxy's `online-mode` setting.""")
            public boolean onlineMode = true;
            @Comment("""
                The secret string that is shared by your Velocity proxy and this server. This needs to match your proxy's
                secret as defined in the `forwarding.secret` file.""")
            public String secret = "";

            @PostLoad
            private void postLoad() {
                if (!this.enabled) return;

                final String environmentSourcedVelocitySecret = System.getenv("PAPER_VELOCITY_SECRET");
                if (environmentSourcedVelocitySecret != null && !environmentSourcedVelocitySecret.isEmpty()) {
                    this.secret = environmentSourcedVelocitySecret;
                }

                if (this.secret.isEmpty()) {
                    LOGGER.error("Velocity is enabled, but no secret key was specified. A secret key is required. Disabling velocity...");
                    this.enabled = false;
                }
            }
        }
        @Comment("""
            Whether the server should process PROXY Protocol (https://www.haproxy.org/download/1.8/doc/proxy-protocol.txt)
            messages. This is completely unrelated to Velocity or BungeeCord. Only enable this if you are using HAProxy or
            similar.""")
        public boolean proxyProtocol = false;
        public boolean isProxyOnlineMode() {
            return org.bukkit.Bukkit.getOnlineMode() || (this.bungeeCord.enabled && this.bungeeCord.onlineMode) || (this.velocity.enabled && this.velocity.onlineMode);
        }

        @PostLoad
        private void postLoad() {
            if (this.bungeeCord.enabled && this.velocity.enabled) {
                LOGGER.error("Both BungeeCord and Velocity forwarding are enabled, but only one can be used. Disabling BungeeCord...");
                this.bungeeCord.enabled = false;
            }
        }
    }

    public Network network;

    public class Network extends ConfigurationPart {
        @Comment("Whether to allow the server to use io_uring transport when available.")
        public boolean useIoUringTransport = false;

        @SideEffect
        private void apply(final MinecraftServer server) {
            if (!this.useIoUringTransport) return;

            if (!io.netty.channel.uring.IoUring.isAvailable()) {
                LOGGER.error("Linux io_uring transport is enabled but is not supported on this system. Disabling io_uring...");
                this.useIoUringTransport = false;
            }

            if (!server.useNativeTransport()) {
                LOGGER.error("Linux io_uring transport is enabled but native transports are disabled in server.properties. Disabling io_uring...");
                this.useIoUringTransport = false;
            }
        }

    }

    public Console console;

    public class Console extends ConfigurationPart {
        @Comment("Enables Mojang's Brigadier highlighting in the server console.")
        public boolean enableBrigadierHighlighting = true;
        @Comment("Enables Mojang's Brigadier (advanced) command completions in the server console.")
        public boolean enableBrigadierCompletions = true;
        @Comment("Whether the console command sender has all permissions.")
        public boolean hasAllPermissions = false;
    }

    public Watchdog watchdog;

    public class Watchdog extends ConfigurationPart {
        @Comment("""
            Time in seconds since the last server tick after which the server is deemed not responding, and is stopped or
            restarted by the watchdog.""")
        public int timeoutSeconds = 60;
        @Comment("""
            Whether to run `restart-script` when the server is killed by the watchdog. This doesn't restart the server if
            it gets killed externally, like by the OS.""")
        public boolean restartOnCrash = true;
        @Comment("""
            The script that is run when the server restarts.
            On Windows this is passed to `cmd /c start`, which normally means specifying a batch file (`*.bat`).
            On other platforms this is passed to `sh`, as an absolute or relative path to a shell script (`*.sh`).""")
        public String restartScript = "./start.sh";
        @Comment("The interval in milliseconds between printed thread dumps while the server is hanging.")
        public int earlyWarningEvery = 5000;
        @Comment("""
            The number of milliseconds before the watchdog thread starts printing thread dumps after the server starts
            hanging.""")
        public int earlyWarningDelay = 10000;
    }

    public SpamLimiter spamLimiter;

    public class SpamLimiter extends ConfigurationPart {
        @Comment("The number that the internal tab spam counter increases by when a player presses tab in the chat window.")
        public int tabSpamIncrement = 1;
        @Comment("The number that the internal tab spam counter can reach until the server kicks the player for spam.")
        public int tabSpamLimit = 500;
        @Comment("The number that the recipe spam counter increases by when a player presses a recipe.")
        public int recipeSpamIncrement = 1;
        @Comment("The number that the recipe spam counter can reach until the server kicks the player for spam.")
        public int recipeSpamLimit = 20;
        @Comment("Sets the threshold at which the server will consider incoming packets spam and ignore them.")
        public IntOr.Disabled incomingPacketThreshold = new IntOr.Disabled(OptionalInt.of(300));

        @Comment("Commands that do not count towards the chat spam limit, matched by prefix.")
        public Commands commands;
        public class Commands extends ConfigurationPart {
            @Comment("Whether the exclusions are applied.")
            public boolean enabled = false;
            @Comment("""
                Any chat message or command that prefix matches an entry in this list will be excluded from the built-in spam
                filter.
                Commands need a `/` to be counted as commands.""")
            public Set<String> exclusions = Set.of("/skill");
        }
    }

    @Comment("""
        The following settings are provided by Paper but are not officially supported. Use them at your own risk and
        they may be removed at any time.""")
    @DocsCallout(DocsCallout.Severity.DANGER)
    public UnsupportedSettings unsupportedSettings;

    public class UnsupportedSettings extends ConfigurationPart {
        @Comment("""
            This setting allows for exploits related to end portal teleportation to be possible, for example sand
            duplication. This setting is not recommended to be enabled, but is provided for those who wish to use it.""")
        public boolean allowUnsafeEndPortalTeleportation = false;
        @Comment("This setting controls the ability to enable dupes related to tripwires.")
        public boolean skipTripwireHookPlacementValidation = false;
        @Comment("""
            Whether unbreakable blocks can be broken with Vanilla exploits. This includes bedrock, end portal frames, end
            portal blocks, and more.""")
        public boolean allowPermanentBlockBreakExploits = false;
        @Comment("Whether to allow duplication of TNT, carpets, and rails. This does not control sand duplication.")
        public boolean allowPistonDuplication = false;
        @Comment("""
            Whether the server should validate usernames. While this may allow users with special characters in their name
            to join, it can also cause issues with commands and plugins.""")
        public boolean performUsernameValidation = true;
        @Comment("""
            Whether the server should allow the creation of headless pistons. These are often used to break permanent
            blocks.""")
        public boolean allowHeadlessPistons = false;
        @Comment("""
            Whether the server should skip damage ticks when entities are blocking damage via a shield. While Vanilla does
            process a damage tick, this behavior was a long standing bug in Paper. Enabling this option means that the
            damage tick will be skipped, which may result in rapid damage on shields due to the missing invulnerability.""")
        public boolean skipVanillaDamageTickWhenShieldBlocked = false;
        @Comment("""
            This setting controls if equipment should be updated when handling certain player actions. If set to `false`
            this will allow players to exploit attributes by e.g. switching equipment before using it.""")
        public boolean updateEquipmentOnPlayerActions = true;
        @Comment("This setting controls what item data components don't need to be sanitized in oversized item obfuscation. Adding them re-enables exploits, but may be needed for certain resource packs. (Expected: `minecraft:container`, `minecraft:charged_projectiles` and `minecraft:bundle_contents`)")
        public OversizedItemComponentSanitizer.AssetOversizedItemComponentSanitizerConfiguration oversizedItemComponentSanitizer = new OversizedItemComponentSanitizer.AssetOversizedItemComponentSanitizerConfiguration(Set.of());
    }

    public Commands commands;

    public class Commands extends ConfigurationPart {
        @Comment("""
            Instructs the server to return a list of players when tab-completing when there are no other completions
            available.""")
        public boolean suggestPlayerNamesWhenNullTabCompletions = true;
        @Comment("""
            Requests dimension command suggestions from the server so they reflect worlds loaded or unloaded after a
            player joins. Applies only to dimension arguments without a custom suggestion provider. After changing this
            setting, online players must reconnect or have their command trees resent for the change to take effect.""")
        public boolean serverSideDimensionSuggestions = true;
        @Comment("Allow mounting entities to a player in the Vanilla `/ride` command.")
        public boolean rideCommandAllowPlayerAsVehicle = false;
        @Comment("Send commands with namespace prefixes to clients")
        public boolean sendNamespacedCommands = true;
        @Comment("Send tab completions to clients")
        public boolean tabCompletion = true;
        @Comment("Hide command block output from the console, regardless of the `command_block_output` game rule.")
        public boolean silentCommandBlockConsole = false;
    }

    public Time time;

    public class Time extends ConfigurationPart {
        @Comment("""
            Whether the worlds share a clock by dimension type or each runs independently. This for example affects the
            time command where it should act on all worlds or just the sender's current world. This also affects World
            time API.""")
        public boolean affectsAllWorlds = false;
    }

    public Logging logging;

    public class Logging extends ConfigurationPart {
        @Comment("Raise the root logger to trace level. Very noisy; only useful when debugging the server itself.")
        public boolean debug = false;
        @Comment("Log commands executed by players, in chat or on signs.")
        public boolean commandExecution = true;
        @Comment("Log villager deaths and witch transformations.")
        public boolean villagerDeaths = true;
        @Comment("Log the deaths of named living entities")
        public boolean namedLivingEntityDeaths = true;

        @SideEffect
        private void apply() {
            final LoggerContext context = (LoggerContext) LogManager.getContext(false);
            final org.apache.logging.log4j.core.config.Configuration configuration = context.getConfiguration();
            final org.apache.logging.log4j.core.config.LoggerConfig root = configuration.getLoggerConfig(LogManager.ROOT_LOGGER_NAME);
            if (this.debug && levelBeforeDebug == null && !LogManager.getRootLogger().isTraceEnabled()) {
                levelBeforeDebug = root.getLevel();
                root.setLevel(Level.ALL);
                context.updateLoggers(configuration);
            } else if (!this.debug && levelBeforeDebug != null) {
                root.setLevel(levelBeforeDebug);
                levelBeforeDebug = null;
                context.updateLoggers(configuration);
            }
            if (LogManager.getRootLogger().isTraceEnabled()) {
                LOGGER.info("Debug logging is enabled");
            }
        }
    }

    public Scoreboards scoreboards;

    public class Scoreboards extends ConfigurationPart {
        @Comment("""
            Whether the server should track plugin scoreboards with only dummy objectives. This is a breaking change;
            however, it provides a much more sensible default value. Enabling this with plugins using many scoreboards
            will incur a performance degradation.""")
        public boolean trackPluginScoreboards = false;
        @Comment("""
            Some scoreboard plugins leave hundreds of empty scoreboard teams around, dramatically slowing down login
            times. This sets whether the server should remove those empty teams automatically.""")
        public boolean saveEmptyScoreboardTeams = true;
    }

    @SuppressWarnings("unused") // used in postProcess
    public ChunkSystem chunkSystem;

    public class ChunkSystem extends ConfigurationPart {

        @Comment("""
            Sets the number of threads to be used for read and write operations with chunks. If any value below zero is
            set, only one thread will be used.""")
        public int ioThreads = -1;
        @Comment("""
            Sets the number of threads to be used for parallel chunk generation. If a value below zero is set, the server
            will automatically determine the optimal number of threads based on the available physical CPU cores (**not
            logical cores**). For systems with 3 or fewer physical cores, only 1 thread will be used. In all other cases,
            the number of threads is capped at half of the physical cores.""")
        public int workerThreads = -1;
        @Comment("Ticks a chunk stays loaded after a plugin loads it through `World#loadChunk`. Does not affect plugin chunk tickets.")
        public int pluginLoadedChunkTimeout = 600;

        @SideEffect
        private void apply() {
            ca.spottedleaf.moonrise.common.util.FMA.init();
            ca.spottedleaf.moonrise.common.util.MoonriseCommon.adjustWorkerThreads(this.workerThreads, this.ioThreads);
        }
    }

    public ItemValidation itemValidation;

    public class ItemValidation extends ConfigurationPart {
        public BookSize bookSize;

        public class BookSize extends ConfigurationPart {
            @Comment("""
                The max number of bytes a single page in a book can contribute to the allowed byte total for a book, or
                `disabled` to disable non-vanilla restrictions on the book size.""")
            public IntOr.Disabled pageMax = new IntOr.Disabled(OptionalInt.of(2560));
            @Comment("""
                Each page has this multiple of bytes from the last page as its contribution to the allowed byte total for a
                book (with the first page being having a multiplier of 1.0).""")
            public double totalMultiplier = 0.98D;
        }
        @Comment("""
            Whether to resolve selectors in books. With this enabled, players given creative mode will be able to crash
            the server in yet another way.""")
        public boolean resolveSelectorsInBooks = false;
    }

    public PacketLimiter packetLimiter;

    public class PacketLimiter extends ConfigurationPart {
        @Comment("The message players are kicked with for sending too many packets. Formatted using MiniMessage (https://docs.papermc.io/adventure/minimessage/).")
        public Component kickMessage = Component.translatable("disconnect.exceeded_packet_rate", NamedTextColor.RED);
        @Comment("""
            The limit that applies to all incoming packets of a player.
            - `action`: the action to take once the limit has been violated. `DROP` ignores packets over the limit, `KICK`
              kicks players for exceeding the limit.
            - `interval`: the interval, in seconds, for which `max-packet-rate` applies.
            - `max-packet-rate`: the number of packets allowed per player within the interval.""")
        public PacketLimit allPackets = new PacketLimit(7.0, 500.0, PacketLimit.ViolateAction.KICK);
        @Comment("""
            Overrides `action`, `interval` and `max-packet-rate` for individual serverbound packets.
            The identifiers of packets are listed on https://minecraft.wiki/w/Java_Edition_protocol/Packets.""")
        @DocsCallout
        public Map<@WriteKeyBack Class<? extends Packet<?>>, PacketLimit> overrides = Map.of(ServerboundPlaceRecipePacket.class, new PacketLimit(4.0, 5.0, PacketLimit.ViolateAction.DROP));

        @ConfigSerializable
        public record PacketLimit(@Required double interval, @Required double maxPacketRate, ViolateAction action) {
            public PacketLimit(final double interval, final double maxPacketRate, final @Nullable ViolateAction action) {
                this.interval = interval;
                this.maxPacketRate = maxPacketRate;
                this.action = Objects.requireNonNullElse(action, ViolateAction.KICK);
            }

            public boolean isEnabled() {
                return this.interval > 0.0 && this.maxPacketRate > 0.0;
            }

            PacketLimit disabled() {
                return new PacketLimit(-1.0, this.maxPacketRate, this.action);
            }

            public enum ViolateAction {
                KICK,
                DROP;
            }
        }
    }


    @Comment("""
        Plugin-provided generators, keyed by world name. Read while a world is being created, before its
        own config exists, which is why these live here rather than in the world config.""")
    public Map<String, WorldGenerators> worldGenerators = Map.of();

    @ConfigSerializable
    public record WorldGenerators(@Nullable String generator, @Nullable String biomeProvider) {
    }

    public Collisions collisions;

    public class Collisions extends ConfigurationPart {
        @Comment("""
            Sets whether the server should allow players to collide with one another. This option can be broken by plugins
            interacting with the scoreboard. If you are having trouble with this option, try without plugins installed.""")
        public boolean enablePlayerCollisions = true;
    }

    public Players players;

    public class Players extends ConfigurationPart {

        @Comment("Prevents saving player data.")
        public boolean disableSaving = false;
        public AutoSave autoSave;
        @Comment("How many players to keep in the user cache.")
        public int userCacheSize = 1000;
        @Comment("If `false`, the server saves the user-cache on every update.")
        public boolean saveUserCacheOnStopOnly = false;
        @Comment("""
            How many players to display the names of in the player-count hover. The selected players, and their positions
            in the list, are randomized.""")
        @Constraint(Constraints.Positive.class)
        public int sampleCount = 12;
        @Comment("""
            Ticks between shuffles of the order player connections are ticked in. Set to 0 to disable.
            This prevents players from strategically re-logging to increase their position in the tick order. Low values
            can have a performance impact.""")
        public int connectionShuffleInterval = 0;
        public class AutoSave extends ConfigurationPart {
            @Comment("How often player data should be saved in ticks. A value of -1 will use `misc.auto-save-interval`.")
            public int rate = -1;
            @Comment("""
                How many players should be saved at most in a single tick. A value of -1 will set a recommended value based on
                `players.auto-save.rate` of either 10 or 20.""")
            private int maxPerTick = -1;
            public int maxPerTick() {
                if (this.maxPerTick < 0) {
                    return (this.rate == 1 || this.rate > 100) ? 10 : 20;
                }
                return this.maxPerTick;
            }
        }
    }

    public Misc misc;

    public class Misc extends ConfigurationPart {

        @SuppressWarnings("unused") // used in postProcess
        public ChatThreads chatThreads;
        public class ChatThreads extends ConfigurationPart {
            @Comment("Sets the core number of threads in the chat thread pool. Values smaller than 0 will have the same effect as 0.")
            private int chatExecutorCoreSize = -1;
            @Comment("Limits the number of allowed threads in the chat thread pool. Values Smaller or equal to 0 result in no limit.")
            private int chatExecutorMaxSize = -1;

            @SideEffect
            private void apply(final MinecraftServer server) {
                int _chatExecutorMaxSize = (this.chatExecutorMaxSize <= 0) ? Integer.MAX_VALUE : this.chatExecutorMaxSize; // This is somewhat dumb, but, this is the default, do we cap this?;
                int _chatExecutorCoreSize = Math.max(this.chatExecutorCoreSize, 0);

                if (_chatExecutorMaxSize < _chatExecutorCoreSize) {
                    _chatExecutorMaxSize = _chatExecutorCoreSize;
                }

                java.util.concurrent.ThreadPoolExecutor executor = (java.util.concurrent.ThreadPoolExecutor) server.chatExecutor;
                executor.setCorePoolSize(_chatExecutorCoreSize);
                executor.setMaximumPoolSize(_chatExecutorMaxSize);
            }
        }
        @Comment("""
            Sets the maximum amount of players that may join the server in a single tick. If more players join, they will
            be postponed until later ticks to join but not kicked. This is not related to `connection-throttle`.""")
        public int maxJoinsPerTick = 5;
        @Comment("""
            Sets the maximum number of ticks the server can speedup after a lag spike. A value of `default` defaults to 5.
            Set to 1 or lower to disable the catchup.""")
        @Constraints.Min(0)
        public IntOr.Default catchupTicks = IntOr.Default.USE_DEFAULT;
        @Comment("Loads the permissions file before plugins, allowing them to check information set there immediately on enable.")
        public boolean loadPermissionsYmlBeforePlugins = true;
        @Comment("The maximum size of the region file cache.")
        @Constraints.Min(4)
        public int regionFileCacheSize = 256;
        @LoadEarly
        @Comment("""
            Whether chunks generated before 1.18 get the extended world height applied when they are next loaded.
            Global rather than per-world: it is also consulted by the world upgrader and the legacy structure
            file fix, which run over region files without a loaded world.""")
        public boolean belowZeroGenerationInExistingChunks = true;
        @Comment("""
            Use an alternative luck formula allowing luck to be applied to items that have no quality defined. Makes major
            changes to fishing formulas.
            See https://gist.github.com/aikar/40281f6c73ec9b6fef7588e6461e1ba9.""")
        public boolean useAlternativeLuckFormula = false;
        @Comment("""
            Whether phantoms, wandering traders, etc. should be able to spawn in custom overworlds. Defaults to `false` in
            order to match Vanilla behavior.""")
        public boolean useDimensionTypeForCustomSpawners = false;
        @Comment("Sets the network compression level. A value of `default` uses the default level of the compression library.")
        public IntOr.Default compressionLevel = IntOr.Default.USE_DEFAULT;
        @Comment("Defines the leniency distance added on the server to the interaction range of a player when validating interact packets.")
        public DoubleOr.Default clientInteractionLeniencyDistance = DoubleOr.Default.USE_DEFAULT;
        @Comment("""
            The amount of equal value experience orb groups that can exist in a given area. By default, the server uses
            40. Experience orbs that do not share the same value will not be merged by Vanilla's merging algorithm.""")
        @Constraints.Min(1)
        public IntOr.Default xpOrbGroupsPerArea = IntOr.Default.USE_DEFAULT;
        @Comment("""
            Fixes MC-163962 (https://bugs.mojang.com/browse/MC/issues/MC-163962). Prevents the villager demand from going negative, but may
            introduce parity issues with Vanilla.""")
        public boolean preventNegativeVillagerDemand = false;
        @Comment("""
            Ticks between server-wide saves of global data and player data.
            Per-world chunk saving is configured separately, with `chunks.auto-save-interval` in the world config.""")
        public int autoSaveInterval = 6000;
        @Comment("Whether the nether dimension is enabled and will be loaded.")
        public boolean enableNether = true;
        @Comment("Whether the end dimension is enabled and will be loaded.")
        public boolean enableEnd = true;
        @Comment("File that plugin permissions are loaded from, relative to the server root.")
        public String permissionsFile = "permissions.yml";
        @LoadEarly
        @Comment("""
            The directory inside the plugins folder that plugin updates are loaded from. Set to an empty string to disable auto updating.
            Read before plugins are discovered, so changes require a restart.""")
        public String updateFolder = "update";
        @LoadEarly
        @Comment("""
            The directory worlds are stored in, relative to the server root.
            Read before the world folder is opened, so changes require a restart. Overridden by the `--universe` launch
            argument.""")
        public String worldContainer = ".";
        @Comment("Milliseconds that must pass between connections from the same IP address. Set to 0 or below to disable.")
        public int connectionThrottle = 4000;
        @Comment("Whether the plugin list is included in GS4 query responses.")
        public boolean queryPlugins = true;
        @Comment("""
            Whether deprecation warnings are printed when a plugin uses a deprecated API.
            `default` defers to the plugin's own author-declared preference.""")
        public BooleanOrDefault deprecatedVerbose = BooleanOrDefault.USE_DEFAULT;
        @Comment("Lowest plugin API version the server will load. `none` allows any.")
        public String minimumApi = "none";
        @Comment("Cache map colors between renders. Uses more memory but is faster.")
        public boolean useMapColorCache = true;
        @Comment("""
            The maximum number of combat entries that the server will track, older entries are discarded.
            Fixes the memory leak on constant entity damage, MC-301114 (https://bugs.mojang.com/browse/MC/issues/MC-301114).""")
        public IntOr.Disabled maxTrackingCombatEntries = new IntOr.Disabled(OptionalInt.of(10240));
        @Comment("The number of Netty threads.")
        public int nettyThreads = 4;

        @SideEffect
        private void apply() {
            System.setProperty("io.netty.eventLoopThreads", Integer.toString(this.nettyThreads));
        }
    }

    public BlockUpdates blockUpdates;

    public class BlockUpdates extends ConfigurationPart {
        @Comment("""
            Whether to disable any form of block updates for note blocks on the server. Disabling block updates leads to
            note blocks no longer updating their block state, allowing for technically invalid note blocks to remain in
            the world, which might be useful for mapmakers.""")
        public boolean disableNoteblockUpdates = false;
        @Comment("""
            Whether to disable any form of block updates for tripwires on the server. Disabling block updates leads to
            tripwires no longer updating their block state, allowing for technically invalid tripwires to remain in the
            world, which might be useful for mapmakers.""")
        public boolean disableTripwireUpdates = false;
        @Comment("""
            Whether to disable any form of block updates for chorus plants on the server. Disabling block updates leads to
            chorus plants no longer updating their block state, allowing for technically invalid chorus plant
            configurations to remain in the world, which might be useful for mapmakers.""")
        public boolean disableChorusPlantUpdates = false;
        @Comment("""
            Whether to disable any form of block updates for mushroom blocks on the server. Disabling block updates leads
            to mushroom blocks no longer updating their block state, allowing for technically invalid mushroom block
            configurations to remain in the world, which might be useful for mapmakers.""")
        public boolean disableMushroomBlockUpdates = false;
    }

    public Anticheat anticheat;

    public class Anticheat extends ConfigurationPart {

        @Comment("""
            Controls how far the client can move per move-packet, defined as the distance in blocks squared. If triggered,
            the server logs to console and prevents the move.""")
        public double movedWronglyThreshold = 0.0625D;
        @Comment("""
            Controls how fast a client can move in one packet. If triggered, the server logs to console and prevents the
            move.""")
        public double movedTooQuicklyMultiplier = 10.0D;

        public Obfuscation obfuscation;

        public class Obfuscation extends ConfigurationPart {
            public Items items;

            public class Items extends ConfigurationPart {

                @Comment("""
                    Controls whether unnecessary item information (such as enchantments, lore, etc.) that can give cheat clients
                    an advantage should be sent to other players' clients. This may break resource packs that rely on information
                    such as enchantments, lore or item names when observing other players. The hidden data components can be
                    extended or reduced via `also-obfuscate` and `dont-obfuscate` respectively.""")
                public boolean enableItemObfuscation = false;
                @Comment("""
                    Controls which data components of items are hidden from other players. Applies to all items without an entry
                    in `model-overrides`.
                    - `also-obfuscate`: additional data components that are hidden. It's generally not recommended to configure
                      this unless you know what you are doing, as you may change how items look to other players.
                    - `dont-obfuscate`: data components that are not hidden, because hiding them would change the item's
                      appearance. For example, lodestone trackers may reveal critical locations, but hiding the location causes
                      the compass to shake around for other players.
                    - `sanitize-count`: whether the item's count is hidden.""")
                public ItemObfuscationBinding.AssetObfuscationConfiguration allModels = new ItemObfuscationBinding.AssetObfuscationConfiguration(
                    true,
                    Set.of(DataComponents.LODESTONE_TRACKER),
                    Set.of()
                );

                @Comment("""
                    Overrides `all-models` for items with the listed item models, with the same options.
                    By default, `minecraft:damage` is not hidden for `minecraft:elytra` as elytras with 1 durability have a
                    special texture.""")
                public Map<Identifier, ItemObfuscationBinding.AssetObfuscationConfiguration> modelOverrides = Map.of(
                    Objects.requireNonNull(net.minecraft.world.item.Items.ELYTRA.components().get(DataComponents.ITEM_MODEL)),
                    new ItemObfuscationBinding.AssetObfuscationConfiguration(
                        true,
                        Set.of(DataComponents.DAMAGE),
                        Set.of()
                    )
                );

                public transient ItemObfuscationBinding binding;

                @PostLoad
                private void bindDataSanitizer(final RegistryAccess registries) {
                    this.binding = new ItemObfuscationBinding(this, registries);
                }
            }
        }
    }

    public UpdateChecker updateChecker;

    public class UpdateChecker extends ConfigurationPart {
        @Comment("Whether Paper should check for updates automatically on startup. See https://docs.papermc.io/paper/misc/update-checker/.")
        public boolean enabled = true;
    }

    public Advancements advancements;
    public class Advancements extends ConfigurationPart {
        @Comment("""
            Disables the attempts to translate worlds that use the same generation as the Overworld, The Nether, or The
            End to general dimensions rather than the specific dimension key of the world.""")
        public boolean strictDimensionCheck = false;
        @Comment("Prevents saving of advancements.")
        public boolean disableSaving = false;
        @LoadEarly
        @Comment("""
            Advancements that will not be loaded at all. Accepts `*` to disable every advancement,
            a namespace to disable all advancements in it, or individual advancement keys.
            Read before datapacks are loaded, so changes require a restart.""")
        public Set<String> disabled = Set.of("minecraft:story/disabled");
    }

    public Stats stats;
    public class Stats extends ConfigurationPart {
        @Comment("Whether to prevent saving stats.")
        public boolean disableSaving = false;
        @Comment("""
            Forces custom statistics to a fixed value, by statistic id.
            The ids are listed on https://minecraft.wiki/w/Statistics#List_of_custom_statistic_names.""")
        public Object2IntMap<Holder<Identifier>> forcedCustomStatValues = new Object2IntOpenHashMap<>();
    }

    public AttributesSection attributes;
    public class AttributesSection extends ConfigurationPart {
        @ConfigSerializable
        public record AttributeOverride(double max) {
        }

        @Comment("Overrides the maximum value of attributes, by attribute id.")
        @MergeMap
        public Map<Holder<Attribute>, AttributeOverride> overrides = Stream.of(Attributes.MAX_ABSORPTION, Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE)
            .collect(Collectors.toMap(Function.identity(), a -> new AttributeOverride(((RangedAttribute) a.value()).maxValue)));

        @SideEffect
        private void apply() {
            this.overrides.forEach((attribute, override) -> {
                if (attribute.value() instanceof final RangedAttribute ranged) {
                    ranged.maxValue = override.max();
                } else {
                    LOGGER.warn("Ignoring attribute max override for {}, it is not a ranged attribute", attribute.getRegisteredName());
                }
            });
        }
    }
}
