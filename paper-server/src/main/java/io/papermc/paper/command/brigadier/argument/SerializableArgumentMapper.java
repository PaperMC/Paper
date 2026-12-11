package io.papermc.paper.command.brigadier.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Map;
import java.util.function.Function;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import org.jspecify.annotations.NullMarked;

@SuppressWarnings("unchecked")
@NullMarked
public final class SerializableArgumentMapper {

    private interface ArgumentTypeWrapperFunction extends Function<ArgumentType<?>, ArgumentType<?>> {

    }

    private static final Map<Class<?>, ArgumentTypeWrapperFunction> MAPPINGS = Map.ofEntries(
        entry(BoolArgumentType.class, _ -> BooleanArgument.bool()),
        entry(DoubleArgumentType.class, type -> new DoubleArgument(boundsFrom(type.getMinimum(), type.getMaximum(), -Double.MAX_VALUE, Double.MAX_VALUE)).toBrigadier()),
        entry(FloatArgumentType.class, type -> new FloatArgument(boundsFrom(type.getMinimum(), type.getMaximum(), -Float.MAX_VALUE, Float.MAX_VALUE)).toBrigadier()),
        entry(IntegerArgumentType.class, type -> new IntegerArgument(boundsFrom(type.getMinimum(), type.getMaximum(), Integer.MIN_VALUE, Integer.MAX_VALUE)).toBrigadier()),
        entry(LongArgumentType.class, type -> new LongArgument(boundsFrom(type.getMinimum(), type.getMaximum(), Long.MIN_VALUE, Long.MAX_VALUE)).toBrigadier()),
        entry(StringArgumentType.class, type -> switch (type.getType()) {
            case SINGLE_WORD -> StringArgument.word();
            case QUOTABLE_PHRASE -> StringArgument.string();
            case GREEDY_PHRASE -> StringArgument.greedyString();
        })
    );

    private static <T extends ArgumentType<?>> Map.Entry<Class<?>, ArgumentTypeWrapperFunction> entry(
        final Class<T> type,
        final Function<T, ArgumentType<?>> mapper
    ) {
        return Map.entry(type, argumentType -> mapper.apply((T) argumentType));
    }

    private static <T extends Number & Comparable<T>> MinMaxBounds.Bounds<T> boundsFrom(
        final T min,
        final T max,
        final T typeMin,
        final T typeMax
    ) {
        if (min.equals(typeMin)) {
            if (max.equals(typeMax)) return MinMaxBounds.Bounds.any();
            return MinMaxBounds.Bounds.atMost(max);
        } else {
            if (max.equals(typeMax)) return MinMaxBounds.Bounds.atLeast(min);
            return MinMaxBounds.Bounds.between(min, max);
        }
    }

    public static boolean canMapToSerializable(final ArgumentType<?> argumentType) {
        return argumentType instanceof SerializableArgument || argumentType instanceof SerializableArgument.BrigadierWrapper || MAPPINGS.containsKey(argumentType.getClass());
    }

    public static <T> ArgumentType<T> serializableOrThrow(final ArgumentType<T> argumentType) {
        if (argumentType instanceof SerializableArgument<?>) return argumentType;
        if (argumentType instanceof SerializableArgument.BrigadierWrapper<T>) return argumentType;

        final ArgumentTypeWrapperFunction wrapperFunction = MAPPINGS.get(argumentType.getClass());
        if (wrapperFunction == null) {
            throw new IllegalArgumentException("Cannot map argument type " + argumentType.getClass() + " to serializable type!");
        }

        return (ArgumentType<T>) wrapperFunction.apply(argumentType);
    }

    public static <S, T> ArgumentCommandNode<S,T> serializableOrThrow(final ArgumentCommandNode<S,T> incoming) {
        if (incoming.getType() instanceof SerializableArgument<?> || incoming.getType() instanceof SerializableArgument.BrigadierWrapper<?>) {
            return incoming;
        }

        // This will be the case for brigadier native but not nms native
        final RequiredArgumentBuilder<S, T> builder = RequiredArgumentBuilder.argument(incoming.getName(), serializableOrThrow(incoming.getType()));
        builder.requires(incoming.getRequirement());
        builder.forward(incoming.getRedirect(), incoming.getRedirectModifier(), incoming.isFork());
        builder.suggests(incoming.getCustomSuggestions());
        if (incoming.getCommand() != null) {
            builder.executes(incoming.getCommand());
        }
        final ArgumentCommandNode<S, T> node = builder.build();
        incoming.getChildren().forEach(node::addChild);
        return node;
    }

    /**
     * Walks the subtree under {@code parent} and replaces any {@link ArgumentCommandNode}
     * whose {@link ArgumentType} is a mappable plain Brigadier type with its serializable
     * equivalent so it can be sent in {@code ClientboundCommandsPacket}.
     *
     * @param parent the root or parent node to process
     * @param <S> the command source type
     */
    public static <S> void ensureSerializableArguments(final CommandNode<S> parent) {
        for (final CommandNode<S> child : List.copyOf(parent.getChildren())) {
            ensureSerializableArguments(child);
            if (child instanceof final ArgumentCommandNode<S, ?> argNode
                && !(argNode.getType() instanceof SerializableArgument<?>)
                && !(argNode.getType() instanceof SerializableArgument.BrigadierWrapper<?>)
                && canMapToSerializable(argNode.getType())) {
                parent.removeCommand(argNode.getName());
                parent.addChild(serializableOrThrow(argNode));
            }
        }
    }

}
