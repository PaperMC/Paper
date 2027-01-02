package io.papermc.paper.console;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.mojang.logging.LogUtils;
import io.papermc.paper.command.brigadier.CommandSourceStackSuggestionContext;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The console's view of the command tree, treating the console like a local client.
 *
 * <p>On the server thread, the full tree is filtered for the console (running command requirements once) and converted
 * the same way as the tree sent to players, so server-only suggestion providers become requests back to the server.
 * The console thread then parses, highlights, and completes against that immutable snapshot, only going back to the
 * server thread for suggestions that need it, like a client does.</p>
 *
 * <p>Like a client, the tree and the data used for suggestions (players, teams, levels, world spawn) are synced
 * separately. The tree is rebuilt lazily, the next time the console uses it after it may have changed
 * ({@link #invalidateTree()}), since that can happen often (plugins registering commands, commands being sent to
 * players). The data is refreshed soon after players, teams, levels, or the world spawn change
 * ({@link #invalidateData()}), since completion reads it right away.</p>
 */
@NullMarked
public final class ConsoleCommandView {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ClientboundCommandsPacket.NodeInspector<SuggestionContext> NODE_INSPECTOR = new ClientboundCommandsPacket.NodeInspector<>() {
        @Override
        public boolean isExecutable(final CommandNode<? extends SuggestionContext> node) {
            return node.getCommand() != null;
        }

        @Override
        public boolean isRestricted(final CommandNode<? extends SuggestionContext> node) {
            // Only used by clients to decide whether a command needs permissions/signing; not applicable to the console.
            return false;
        }
    };

    private final MinecraftServer server;
    private final AtomicBoolean treeRebuildScheduled = new AtomicBoolean();
    private final AtomicBoolean dataRefreshScheduled = new AtomicBoolean();
    // Starts stale, so the tree is built once the server can create a command source, even if the initial build is missed.
    private volatile boolean treeStale = true;
    private volatile @Nullable Tree tree;
    private volatile @Nullable Data data;

    public ConsoleCommandView(final MinecraftServer server) {
        this.server = server;
    }

    /**
     * Gets the current tree. If it has been invalidated, a rebuild is scheduled and the stale tree is returned until the
     * rebuild completes, like a client keeps using its tree until the new one arrives.
     *
     * @return tree, or {@code null} if it hasn't been built yet (worlds not loaded)
     */
    public @Nullable Tree tree() {
        if (this.treeStale) {
            this.rebuildTreeSoon();
        }
        return this.tree;
    }

    Data data() {
        // Always set before the first tree is built, and the context reading it only exists once there is a tree.
        return Objects.requireNonNull(this.data, "data");
    }

    /**
     * Parses console input against the current tree. Safe to call from any thread.
     *
     * @param reader input reader
     * @return parse result, or {@code null} if no tree is available yet
     */
    public SuggestionBox.@Nullable Result parse(final StringReader reader) {
        final Tree tree = this.tree();
        return tree == null ? null : tree.parse(reader);
    }

    /**
     * Marks the tree as possibly out of date. It is rebuilt the next time the console uses it, so changes that happen
     * while nobody is using the console cost nothing.
     */
    public void invalidateTree() {
        this.treeStale = true;
    }

    /**
     * Schedules a rebuild of the tree on the server thread. Multiple calls before it runs are coalesced.
     */
    private void rebuildTreeSoon() {
        this.scheduleOnce(this.treeRebuildScheduled, this::rebuildTree);
    }

    /**
     * Schedules a refresh of the data on the server thread. Multiple calls before it runs are coalesced.
     */
    public void invalidateData() {
        this.scheduleOnce(this.dataRefreshScheduled, this::refreshData);
    }

    private void scheduleOnce(final AtomicBoolean scheduled, final Runnable task) {
        if (scheduled.compareAndSet(false, true)) {
            // schedule rather than execute, so this is always deferred (and coalesced) even when called on the server thread
            this.server.schedule(this.server.wrapRunnable(() -> {
                scheduled.set(false);
                task.run();
            }));
        }
    }

    /**
     * Builds the tree and data. Server thread only.
     */
    public void build() {
        this.refreshData();
        this.rebuildTree();
    }

    private void rebuildTree() {
        final long start = System.nanoTime();
        final CommandSourceStack source = this.server.createCommandSourceStack();
        if (source == null) {
            return; // stays stale, so it is retried on next use
        }
        // Cleared before building, so an invalidation during the rebuild marks the new tree stale again.
        this.treeStale = false;
        if (this.data == null) {
            this.refreshData();
        }

        final SuggestionContext serverContext = CommandSourceStackSuggestionContext.from(null, source);
        // The console sees namespaced commands regardless of commands.send-namespaced, which is for clients.
        final SuggestionBox suggestionBox = this.server.getCommands().suggestionBox();
        final RootCommandNode<SuggestionContext> root = suggestionBox.buildUsableCommandRoot(suggestionBox.dispatcher.getRoot(), serverContext, true);
        final SuggestionBox box = SuggestionBox.fromPacket(new ClientboundCommandsPacket(root, NODE_INSPECTOR));

        final ConsoleClientSuggestionContext clientContext = new ConsoleClientSuggestionContext(
            this,
            serverContext.permissions(),
            serverContext.allowsSelectors(),
            serverContext.enabledFeatures(),
            serverContext.holderLookups()
        );
        this.tree = new Tree(box, clientContext);
        LOGGER.debug("Rebuilt console command tree in {}ms", (System.nanoTime() - start) / 1_000_000.0);
    }

    private void refreshData() {
        final CommandSourceStack source = this.server.createCommandSourceStack();
        if (source == null) {
            return;
        }
        this.data = new Data(
            List.of(this.server.getPlayerNames()),
            List.copyOf(this.server.getScoreboard().getTeamNames()),
            Set.copyOf(this.server.levelKeys()),
            source
        );
        LOGGER.debug("Refreshed console command data");
    }

    /**
     * Computes suggestions that need the server, on the server thread, like vanilla does for a client's request.
     *
     * @param input input up to the cursor
     * @return suggestions future
     */
    CompletableFuture<Suggestions> requestServerSuggestions(final String input) {
        return this.server.submit(() -> {
            final CommandSourceStack source = this.server.createCommandSourceStack();
            if (source == null) {
                return Suggestions.empty();
            }
            final StringReader reader = new StringReader(input);
            if (reader.canRead() && reader.peek() == '/') {
                reader.skip();
            }
            return this.server.getCommands().suggestionBox()
                .parse(reader, CommandSourceStackSuggestionContext.from(null, source))
                .computeSuggestions();
        }).thenCompose(Function.identity());
    }

    /**
     * An immutable, client-style view of the command tree.
     *
     * @param box     client-style suggestion box
     * @param context client-style context
     */
    public record Tree(SuggestionBox box, ConsoleClientSuggestionContext context) {
        public SuggestionBox.Result parse(final StringReader reader) {
            return this.box.parse(reader, this.context);
        }
    }

    /**
     * Data synced separately from the tree, like it is for clients.
     *
     * @param onlinePlayerNames online player names
     * @param teams             team names
     * @param levels            level keys
     * @param source            the console's command source (respawn level and world spawn)
     */
    record Data(List<String> onlinePlayerNames, List<String> teams, Set<ResourceKey<Level>> levels, CommandSourceStack source) {
    }
}
