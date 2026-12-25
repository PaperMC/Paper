package io.papermc.paper.command.brigadier;

import com.mojang.brigadier.AmbiguityConsumer;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.RedirectModifier;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionSetSupplier;

@SuppressWarnings({"rawtypes", "unchecked"})
public class UpstreamRootNode extends RootCommandNode<CommandSourceStack> {

    public record DownstreamRootNode<T extends PermissionSetSupplier>(
        RootCommandNode<T> downstreamNode,
        CommandBox.NodeConverter<CommandSourceStack, T> converter
    ) {

    }

    private final RootCommandNode<CommandSourceStack> sourceOfTruth;
    private final List<DownstreamRootNode> downstreamNodes;

    public UpstreamRootNode(
        final RootCommandNode<CommandSourceStack> sourceOfTruth,
        final List<DownstreamRootNode> downstreamNodes
    ) {
        this.sourceOfTruth = sourceOfTruth;
        this.downstreamNodes = downstreamNodes;
    }

    public RootCommandNode<CommandSourceStack> getSourceOfTruth() {
        return this.sourceOfTruth;
    }

    @Override
    public void addChild(final CommandNode<CommandSourceStack> node) {
        final boolean merged = this.sourceOfTruth.getChild(node.getName()) != null;
        this.sourceOfTruth.addChild(node);

        for (final DownstreamRootNode downstreamNode : this.downstreamNodes) {
            final CommandNode converted = downstreamNode.converter().convertSubtree(node);
            downstreamNode.downstreamNode().addChild(converted);
            if (merged) {
                downstreamNode.converter().removeNodeMapping(node);
            }
        }
        invalidateConsoleCommandTree();
    }

    @Override
    public void removeCommand(final String name) {
        final CommandNode<CommandSourceStack> existing = this.sourceOfTruth.getChild(name);
        this.sourceOfTruth.removeCommand(name);
        for (final DownstreamRootNode<?> downstreamNode : this.downstreamNodes) {
            downstreamNode.downstreamNode().removeCommand(name);
            if (existing != null) {
                downstreamNode.converter().removeSubtreeMapping(existing);
            }
        }
        invalidateConsoleCommandTree();
    }

    @Override
    public void clearAll() {
        this.sourceOfTruth.clearAll();
        for (final DownstreamRootNode downstreamNode : this.downstreamNodes) {
            downstreamNode.downstreamNode().clearAll();
            downstreamNode.converter().clearAndReset(this.sourceOfTruth, downstreamNode.downstreamNode());
        }
        invalidateConsoleCommandTree();
    }

    private static void invalidateConsoleCommandTree() {
        // Commands can be registered before the server exists (plugin bootstrap)
        final MinecraftServer server = MinecraftServer.getServer();
        if (server != null) {
            server.invalidateConsoleCommandTree();
        }
    }

    // Delegate the entire functionality to the source of truth.

    @Override
    public String getName() {
        return sourceOfTruth.getName();
    }

    @Override
    public String getUsageText() {
        return sourceOfTruth.getUsageText();
    }

    @Override
    public void parse(final StringReader reader, final CommandContextBuilder<CommandSourceStack> contextBuilder) throws CommandSyntaxException {
        this.sourceOfTruth.parse(reader, contextBuilder);
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(final CommandContext<CommandSourceStack> context, final SuggestionsBuilder builder) {
        return this.sourceOfTruth.listSuggestions(context, builder);
    }

    @Override
    public boolean isValidInput(final String input) {
        return this.sourceOfTruth.isValidInput(input);
    }

    @Override
    public boolean equals(final Object o) {
        return this.sourceOfTruth.equals(o);
    }

    @Override
    public ArgumentBuilder<CommandSourceStack, ?> createBuilder() {
        return this.sourceOfTruth.createBuilder();
    }

    @Override
    public Collection<String> getExamples() {
        return this.sourceOfTruth.getExamples();
    }

    @Override
    public String toString() {
        return this.sourceOfTruth.toString();
    }

    @Override
    public Command<CommandSourceStack> getCommand() {
        return this.sourceOfTruth.getCommand();
    }

    @Override
    public Collection<CommandNode<CommandSourceStack>> getChildren() {
        return this.sourceOfTruth.getChildren();
    }

    @Override
    public CommandNode<CommandSourceStack> getChild(final String name) {
        return this.sourceOfTruth.getChild(name);
    }

    @Override
    public CommandNode<CommandSourceStack> getRedirect() {
        return this.sourceOfTruth.getRedirect();
    }

    @Override
    public RedirectModifier<CommandSourceStack> getRedirectModifier() {
        return this.sourceOfTruth.getRedirectModifier();
    }

    @Override
    public boolean canUse(final CommandSourceStack source) {
        return this.sourceOfTruth.canUse(source);
    }

    @Override
    public void findAmbiguities(final AmbiguityConsumer<CommandSourceStack> consumer) {
        this.sourceOfTruth.findAmbiguities(consumer);
    }

    @Override
    public int hashCode() {
        return this.sourceOfTruth.hashCode();
    }

    @Override
    public Predicate<CommandSourceStack> getRequirement() {
        return this.sourceOfTruth.getRequirement();
    }

    @Override
    public Collection<? extends CommandNode<CommandSourceStack>> getRelevantNodes(final StringReader input) {
        return this.sourceOfTruth.getRelevantNodes(input);
    }

    @Override
    public Collection<? extends CommandNode<CommandSourceStack>> getRelevantNodes(final StringReader input, final Object source) {
        return this.sourceOfTruth.getRelevantNodes(input, source);
    }

    @Override
    public int compareTo(final CommandNode<CommandSourceStack> o) {
        return this.sourceOfTruth.compareTo(o);
    }

    @Override
    public boolean isFork() {
        return this.sourceOfTruth.isFork();
    }
}
