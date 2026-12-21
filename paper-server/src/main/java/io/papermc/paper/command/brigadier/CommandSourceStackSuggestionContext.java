package io.papermc.paper.command.brigadier;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public class CommandSourceStackSuggestionContext implements SuggestionContext {

    public static SuggestionContext from(final CommandSender commandSender, final CommandSourceStack commandSourceStack) {
        if (commandSender instanceof final CraftPlayer player)
            return new ServerPlayerSuggestionContext(player.getHandle(), commandSourceStack);
        return new CommandSourceStackSuggestionContext(commandSourceStack);
    }

    private final CommandSourceStack commandSourceStack;

    private CommandSourceStackSuggestionContext(final CommandSourceStack commandSourceStack) {
        this.commandSourceStack = commandSourceStack;
    }

    @Override
    public PermissionSet permissions() {
        return this.commandSourceStack.permissions();
    }

    @Override
    public boolean hasPermission(final net.minecraft.server.permissions.@Nullable Permission permission, final String bukkitPermission) {
        return this.commandSourceStack.hasPermission(permission, bukkitPermission);
    }

    @Override
    public boolean hasBukkitPermission(final String bukkitPermission) {
        return this.commandSourceStack.hasBukkitPermission(bukkitPermission);
    }

    @Override
    public Vec3 position() {
        return this.commandSourceStack.getPosition();
    }

    @Override
    public ServerLevel level() {
        return this.commandSourceStack.getLevel();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.commandSourceStack.enabledFeatures();
    }

    @Override
    public Entity entity() {
        return this.commandSourceStack.getEntity();
    }

    @Override
    public MinecraftServer server() {
        return this.commandSourceStack.getServer();
    }

    @Override
    public Collection<String> onlinePlayerNames() {
        return List.of(this.server().getPlayerNames());
    }

    @Override
    public Collection<String> allTeams() {
        return this.server().getScoreboard().getTeamNames();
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
    public CompletableFuture<Suggestions> suggestObjectiveNames(final CommandContext<?> context, final SuggestionsBuilder builder) {
        return SuggestionContext.suggest(this.server().getScoreboard().getObjectiveNames(), builder);
    }

    @Override
    public CompletableFuture<Suggestions> customSuggestion(final CommandContext<?> context) {
        return Suggestions.empty();
    }

    @Override
    public <E> CompletableFuture<Suggestions> suggestRegistryElements(
        final CommandContext<?> context,
        final ResourceKey<? extends Registry<? extends E>> key,
        final SuggestionContext.ElementSuggestionType elements,
        final SuggestionsBuilder builder,
        final Predicate<E> filter
    ) {
        return this.holderLookups().lookup(key).map(registry -> {
            this.suggestRegistryElements(registry, elements, builder, filter);
            return builder.buildFuture();
        }).orElseGet(Suggestions::empty);
    }

    @Override
    public Set<ResourceKey<Level>> levels() {
        return this.server().levelKeys();
    }

    @Override
    public HolderLookup.Provider holderLookups() {
        return this.commandSourceStack.holderLookups();
    }

    @Override
    public CommandSourceStack legacyCommandSourceStack() {
        return this.commandSourceStack;
    }
}
