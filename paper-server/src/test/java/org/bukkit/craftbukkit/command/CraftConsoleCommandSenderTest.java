package org.bukkit.craftbukkit.command;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ChatTypeDecoration;
import net.minecraft.network.chat.Style;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@VanillaFeature
class CraftConsoleCommandSenderTest {

    private static ChatType chatType(final String translationKey, final ChatTypeDecoration.Parameter... parameters) {
        final ChatTypeDecoration decoration = new ChatTypeDecoration(translationKey, List.of(parameters), Style.EMPTY);
        return new ChatType(decoration, decoration);
    }

    private static String plain(final Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void decoratesBoundChatType() {
        final Component decorated = CraftConsoleCommandSender.decorate(
            Holder.direct(chatType("%s %s", ChatTypeDecoration.Parameter.SENDER, ChatTypeDecoration.Parameter.CONTENT)),
            Component.text("Sender"),
            null,
            Component.text("hello")
        );

        assertEquals("Sender hello", plain(decorated));
    }

    @Test
    void decoratesBoundChatTypeWithTarget() {
        final Component decorated = CraftConsoleCommandSender.decorate(
            Holder.direct(chatType("%s -> %s: %s", ChatTypeDecoration.Parameter.SENDER, ChatTypeDecoration.Parameter.TARGET, ChatTypeDecoration.Parameter.CONTENT)),
            Component.text("Sender"),
            Component.text("Target"),
            Component.text("hello")
        );

        assertEquals("Sender -> Target: hello", plain(decorated));
    }

    @Test
    void printsMessageWithUnknownChatType() {
        final PrintStream originalOut = System.out;
        final ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            new CraftConsoleCommandSender().sendMessage(
                Component.text("hello"),
                net.kyori.adventure.chat.ChatType.chatType(Key.key("subq:missing")).bind(Component.text("Sender"))
            );
        } finally {
            System.setOut(originalOut);
        }

        assertTrue(captured.toString(StandardCharsets.UTF_8).contains("hello"), "the message should still be printed when the chat type is unknown");
    }
}
