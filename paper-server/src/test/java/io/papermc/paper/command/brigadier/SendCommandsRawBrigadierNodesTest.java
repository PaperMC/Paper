package io.papermc.paper.command.brigadier;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import io.papermc.paper.command.brigadier.argument.SerializableArgumentMapper;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Normal
public class SendCommandsRawBrigadierNodesTest {

    @Test
    public void testRawBrigadierNodesInCommandsPacket() {
        final RootCommandNode<SuggestionContext> root = new RootCommandNode<>();
        final CommandNode<SuggestionContext> openNode = LiteralArgumentBuilder.<SuggestionContext>literal("lp")
            .then(RequiredArgumentBuilder.<SuggestionContext, String>argument("sub", StringArgumentType.string())
                .then(RequiredArgumentBuilder.<SuggestionContext, Integer>argument("count", IntegerArgumentType.integer(1, 10))
                    .then(RequiredArgumentBuilder.<SuggestionContext, Boolean>argument("flag", BoolArgumentType.bool()))))
            .build();
        final CommandNode<SuggestionContext> restrictedNode = LiteralArgumentBuilder.<SuggestionContext>literal("lprestricted")
            .requires(s -> false)
            .build();
        final CommandNode<Object> rawRestrictedNode = LiteralArgumentBuilder.literal("lprawrestricted")
            .requires(s -> false)
            .build();

        root.addChild(openNode);
        root.addChild(restrictedNode);
        root.addChild((CommandNode) rawRestrictedNode);

        SerializableArgumentMapper.ensureSerializableArguments(root);

        assertFalse(SuggestionBox.COMMAND_NODE_INSPECTOR.isRestricted(openNode));
        assertFalse(SuggestionBox.COMMAND_NODE_INSPECTOR.isRestricted(restrictedNode));
        assertTrue(SuggestionBox.COMMAND_NODE_INSPECTOR.isRestricted((CommandNode) rawRestrictedNode));
        assertDoesNotThrow(() -> new ClientboundCommandsPacket(root, SuggestionBox.COMMAND_NODE_INSPECTOR));
    }
}
