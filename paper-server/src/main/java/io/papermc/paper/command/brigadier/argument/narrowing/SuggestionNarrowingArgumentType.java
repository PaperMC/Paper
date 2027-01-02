package io.papermc.paper.command.brigadier.argument.narrowing;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStackSuggestionContext;
import io.papermc.paper.command.brigadier.argument.VanillaArgumentProviderImpl;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;

public class SuggestionNarrowingArgumentType<M, P> implements VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> {

    private final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate;

    public SuggestionNarrowingArgumentType(final VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> delegate) {
        this.delegate = delegate;
    }

    @Override
    public P parse(final StringReader reader) throws CommandSyntaxException {
        return this.delegate.parse(reader);
    }

    @Override
    public <S> P parse(final StringReader reader, final S source) throws CommandSyntaxException {
        return this.delegate.parse(reader, source);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) {
        return switch (context.getSource()) {
            case SuggestionContext _ -> this.delegate.listSuggestions(context, builder);
            case final CommandSourceStack commandSourceStack -> this.delegate.listSuggestions(
                ((CommandContext) context).copyFor(CommandSourceStackSuggestionContext.from(commandSourceStack.getBukkitSender(), commandSourceStack)),
                builder
            );
            case null, default -> throw new IllegalArgumentException("Cannot list suggestions for context with source of type: " + context.getSource());
        };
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
