package io.papermc.paper.console;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Client-style {@link SuggestionContext} for the console, modeled on vanilla's {@code ClientSuggestionContext}.
 *
 * <p>Only serves immutable snapshots (taken on the server thread), so it is safe to use off the server thread. Anything
 * it doesn't have (server-only suggestions, objective names, unknown registries) is requested from the server thread,
 * like a client asks the server.</p>
 */
@NullMarked
public final class ConsoleClientSuggestionContext implements SuggestionContext {
    private final ConsoleCommandView view;
    private final PermissionSet permissions;
    private final boolean allowsSelectors;
    private final FeatureFlagSet enabledFeatures;
    private final HolderLookup.Provider holderLookups;

    ConsoleClientSuggestionContext(
        final ConsoleCommandView view,
        final PermissionSet permissions,
        final boolean allowsSelectors,
        final FeatureFlagSet enabledFeatures,
        final HolderLookup.Provider holderLookups
    ) {
        this.view = view;
        this.permissions = permissions;
        this.allowsSelectors = allowsSelectors;
        this.enabledFeatures = enabledFeatures;
        this.holderLookups = holderLookups;
    }

    @Override
    public PermissionSet permissions() {
        return this.permissions;
    }

    /**
     * Captured when the tree is built, since it can involve Bukkit permissions, which are checked on the server thread.
     */
    @Override
    public boolean allowsSelectors() {
        return this.allowsSelectors;
    }

    /**
     * The console's command source as of the last data refresh. Plugin requirements and suggestion providers are run on
     * the server thread (they become requests to the server in the client-style tree), so this is not expected to be
     * used here.
     */
    @Override
    public CommandSourceStack legacyCommandSourceStack() {
        return this.view.data().source();
    }

    @Override
    public Collection<String> onlinePlayerNames() {
        return this.view.data().onlinePlayerNames();
    }

    @Override
    public Collection<String> allTeams() {
        return this.view.data().teams();
    }

    @Override
    public Stream<Identifier> availableSounds() {
        return BuiltInRegistries.SOUND_EVENT.stream().map(SoundEvent::location);
    }

    @Override
    public Stream<Identifier> availablePostEffects() {
        return Stream.empty();
    }

    @Override
    public @Nullable MinecraftServer server() {
        return null;
    }

    /**
     * The console source's level, matching {@link #position()}. Like a client's level, this is only for argument types
     * that need to know which level the input is for; it is not safe to read mutable world state from off-thread.
     */
    @Override
    public Level level() {
        return this.view.data().source().getLevel();
    }

    @Override
    public Set<ResourceKey<Level>> levels() {
        return this.view.data().levels();
    }

    @Override
    public @Nullable Entity entity() {
        return null;
    }

    @Override
    public Vec3 position() {
        return this.view.data().source().getPosition();
    }

    @Override
    public HolderLookup.Provider holderLookups() {
        return this.holderLookups;
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.enabledFeatures;
    }

    @Override
    public CompletableFuture<Suggestions> suggestObjectiveNames(final CommandContext<?> context, final SuggestionsBuilder builder) {
        return this.customSuggestion(context);
    }

    @Override
    public <E> CompletableFuture<Suggestions> suggestRegistryElements(
        final CommandContext<?> context,
        final ResourceKey<? extends Registry<? extends E>> key,
        final SuggestionContext.ElementSuggestionType elements,
        final SuggestionsBuilder builder,
        final Predicate<E> filter
    ) {
        return this.holderLookups.lookup(key).map(registry -> {
            this.suggestRegistryElements(registry, elements, builder, filter);
            return builder.buildFuture();
        }).orElseGet(() -> this.customSuggestion(context));
    }

    @Override
    public CompletableFuture<Suggestions> customSuggestion(final CommandContext<?> context) {
        return this.view.requestServerSuggestions(context.getInput());
    }
}
