package io.papermc.paper.command.brigadier.argument.narrowing;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.argument.VanillaArgumentProviderImpl;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.bukkit.command.Command;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;

public class ParseNarrowingArgumentType<M, P> implements VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> {

    private final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate;

    public ParseNarrowingArgumentType(final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate) {
        this.delegate = delegate;
    }

    @Override
    public P parse(final StringReader reader) throws CommandSyntaxException {
        if (CommandBox.CONTEXT.isBound()) return this.delegate.parse(reader);

        final ServerLevel levelSource = MinecraftServer.getServer().findRespawnDimension();

        return ScopedValue.where(
            CommandBox.CONTEXT,
            new ParseContext.Simple(
                PermissionSet.ALL_PERMISSIONS,
                MinecraftServer.getServer().registryAccess(),
                levelSource == null ? FeatureFlags.VANILLA_SET : levelSource.enabledFeatures(),
                ValidationWrapper.Provider.IMMEDIATE,
                null // We do not have to pass the legacy command source stack here, vanilla nodes cannot use it.
            )
        ).call(() -> this.delegate.parse(reader));
    }

    @Override
    public <S> P parse(final StringReader reader, final S source) throws CommandSyntaxException {
        return switch (source) {
            case final ParseContext _ -> this.delegate.parse(reader, source);
            case final CommandSourceStack commandSourceStack -> this.delegate.parse(reader, ParseContext.of(commandSourceStack));
            default -> throw new IllegalArgumentException("Cannot parse argument with source of type: " + source);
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
