package io.papermc.paper.command.brigadier.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import org.jspecify.annotations.NullMarked;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;

@NullMarked
public final class APIToNativeConvertingArgumentType<M, P> implements VanillaArgumentProviderImpl.NativeWrapperArgumentType<M, P> {

    private final ArgumentType<M> nmsBase;
    private final VanillaArgumentProviderImpl.ResultConverter<M, P> converter;

    APIToNativeConvertingArgumentType(final ArgumentType<M> nmsBase, final VanillaArgumentProviderImpl.ResultConverter<M, P> converter) {
        this.nmsBase = nmsBase;
        this.converter = converter;
    }

    @Override
    public ArgumentType<M> nativeNmsArgumentType() {
        return this.nmsBase;
    }

    @Override
    public P parse(final StringReader reader) throws CommandSyntaxException {
        return this.converter.convert(this.nmsBase.parse(reader));
    }

    @Override
    public <S> P parse(final StringReader reader, final S source) throws CommandSyntaxException {
        return this.converter.convert(this.nmsBase.parse(reader, source));
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) {
        return this.nmsBase.listSuggestions(context, builder);
    }

    @Override
    public Collection<String> getExamples() {
        return this.nmsBase.getExamples();
    }
}
