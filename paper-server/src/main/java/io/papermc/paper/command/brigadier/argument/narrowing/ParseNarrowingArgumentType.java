package io.papermc.paper.command.brigadier.argument.narrowing;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.argument.VanillaArgumentProviderImpl;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;

public class ParseNarrowingArgumentType<M, P> implements VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> {

    private final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate;

    public ParseNarrowingArgumentType(final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate) {
        this.delegate = delegate;
    }

    @Override
    public P parse(final StringReader reader) throws CommandSyntaxException {
        if (CommandBox.CONTEXT.isBound()) return this.delegate.parse(reader);

        final ServerLevel levelSource = MinecraftServer.getServer().findRespawnDimension();
        final FeatureFlagSet featureFlagSet = levelSource == null ? FeatureFlags.VANILLA_SET : levelSource.enabledFeatures();

        return ScopedValue.where(
            CommandBox.CONTEXT,
            new ParseContext.Simple(
                PermissionSet.ALL_PERMISSIONS,
                MinecraftServer.getServer().reloadableRegistries().lookup().filterFeatures(featureFlagSet),
                featureFlagSet,
                ValidationWrapper.Provider.IMMEDIATE,
                MinecraftServer.getServer().createCommandSourceStack()
            )
        ).call(() -> this.delegate.parse(reader));
    }

    @Override
    public <S> P parse(final StringReader reader, final S source) throws CommandSyntaxException {
        return switch (source) {
            case ParseContext _ -> this.delegate.parse(reader, source);
            case final CommandSourceStack commandSourceStack -> this.delegate.parse(reader, ParseContext.of(commandSourceStack));
            case null, default -> throw new IllegalArgumentException("Cannot parse argument with source of type: " + source);
        };
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) {
        return this.delegate.listSuggestions(context, builder);
    }

    @Override
    public Collection<String> getExamples() {
        return this.delegate.getExamples();
    }

    @Override
    public ArgumentType<M> nativeNmsArgumentType() {
        return this.delegate.nativeNmsArgumentType();
    }
}
