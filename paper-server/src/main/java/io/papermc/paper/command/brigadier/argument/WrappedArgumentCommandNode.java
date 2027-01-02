package io.papermc.paper.command.brigadier.argument;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.RedirectModifier;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.minecraft.server.permissions.PermissionSetSupplier;
import java.util.function.Predicate;

/*
Basically this converts the argument to a different type when parsing.
 */
public class WrappedArgumentCommandNode<NMS, API, S> extends ArgumentCommandNode<S, NMS> {

    private final ArgumentType<API> pureArgumentType;

    public WrappedArgumentCommandNode(
        final String name,
        final ArgumentType<API> pureArgumentType,
        final ArgumentType<NMS> nmsNativeType,
        final Command<S> command,
        final Predicate<S> requirement,
        final CommandNode<S> redirect,
        final RedirectModifier<S> modifier,
        final boolean forks,
        final SuggestionProvider<S> customSuggestions
    ) {
        super(name, nmsNativeType, command, requirement, redirect, modifier, forks, customSuggestions);
        if (!SerializableArgumentMapper.canMapToSerializable(nmsNativeType)) {
            // Is this argument an NMS argument?
            throw new IllegalArgumentException("Unexpected argument type was passed: " + nmsNativeType.getClass() + ". This should be an NMS type!");
        }

        this.pureArgumentType = pureArgumentType;
    }

    // See ArgumentCommandNode#parse
    @Override
    public void parse(final StringReader reader, final CommandContextBuilder<S> contextBuilder) throws CommandSyntaxException {
        final int start = reader.getCursor();
        final S source = contextBuilder.getSource();
        // Use the api argument parser
        final API result = this.pureArgumentType instanceof CustomArgumentType<?, ?> && source instanceof final PermissionSetSupplier supplier
            ? this.pureArgumentType.parse(reader, supplier.legacyCommandSourceStack()) // Plugins expect a command source stack
            : this.pureArgumentType.parse(reader, source);
        final ParsedArgument<S, API> parsed = new ParsedArgument<>(start, reader.getCursor(), result); // Return an API parsed argument instead.

        contextBuilder.withArgument(this.getName(), parsed);
        contextBuilder.withNode(this, parsed.getRange());
    }

    public ArgumentType<API> getPureArgumentType() {
        return pureArgumentType;
    }

    public static class WrappedArgumentCommandNodeBuilder<NMS, API, S> extends ArgumentBuilder<S, WrappedArgumentCommandNodeBuilder<NMS, API, S>> {

        private final String name;
        private final ArgumentType<NMS> nmsArgumentType;
        private final ArgumentType<API> pureArgumentType;
        private SuggestionProvider<S> suggestionsProvider;

        public WrappedArgumentCommandNodeBuilder(final String name, final ArgumentType<NMS> nmsArgumentType, final ArgumentType<API> pureArgumentType) {
            this.name = name;
            this.nmsArgumentType = nmsArgumentType;
            this.pureArgumentType = pureArgumentType;
        }

        public WrappedArgumentCommandNodeBuilder<NMS, API, S> suggests(final SuggestionProvider<S> provider) {
            this.suggestionsProvider = provider;
            return getThis();
        }

        @Override
        protected WrappedArgumentCommandNodeBuilder<NMS, API, S> getThis() {
            return this;
        }

        @Override
        public CommandNode<S> build() {
            return new WrappedArgumentCommandNode<>(
                this.name,
                this.pureArgumentType,
                this.nmsArgumentType,
                getCommand(),
                getRequirement(),
                getRedirect(),
                getRedirectModifier(),
                isFork(),
                getThis().suggestionsProvider
            );
        }
    }
}
