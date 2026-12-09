package org.bukkit.craftbukkit.command;

import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.conversations.Conversation;
import org.bukkit.conversations.ConversationAbandonedEvent;
import org.bukkit.conversations.ManuallyAbandonedConversationCanceller;
import org.bukkit.craftbukkit.conversations.ConversationTracker;

/**
 * Represents CLI input from a console
 */
public class CraftConsoleCommandSender extends ServerCommandSender implements ConsoleCommandSender {

    protected final ConversationTracker conversationTracker = new ConversationTracker();

    protected CraftConsoleCommandSender() {
        super();
    }

    @Override
    public void sendMessage(String message) {
        this.sendRawMessage(message);
    }

    @Override
    public void sendRawMessage(String message) {
        System.out.println(ChatColor.stripColor(message));
    }

    @Override
    public void sendRawMessage(UUID sender, String message) {
      this.sendRawMessage(message); // Console doesn't know of senders
    }

    @Override
    public void sendMessage(String... messages) {
        for (String message : messages) {
            this.sendMessage(message);
        }
    }

    @Override
    public String getName() {
        return "CONSOLE";
    }

    @Override
    public net.kyori.adventure.text.Component name() {
        return net.kyori.adventure.text.Component.text(this.getName());
    }

    @Override
    public boolean isOp() {
        return true;
    }

    @Override
    public void setOp(boolean value) {
        throw new UnsupportedOperationException("Cannot change operator status of server console");
    }

    @Override
    public boolean beginConversation(Conversation conversation) {
        return this.conversationTracker.beginConversation(conversation);
    }

    @Override
    public void abandonConversation(Conversation conversation) {
        this.conversationTracker.abandonConversation(conversation, new ConversationAbandonedEvent(conversation, new ManuallyAbandonedConversationCanceller()));
    }

    @Override
    public void abandonConversation(Conversation conversation, ConversationAbandonedEvent details) {
        this.conversationTracker.abandonConversation(conversation, details);
    }

    @Override
    public void acceptConversationInput(String input) {
        this.conversationTracker.acceptConversationInput(input);
    }

    @Override
    public boolean isConversing() {
        return this.conversationTracker.isConversing();
    }

    @Override
    public void sendMessage(final net.kyori.adventure.text.Component message) {
        this.sendRawMessage(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(message));
    }

    // Paper start - render the bound chat type for chat messages
    @Override
    public void sendMessage(final net.kyori.adventure.text.Component message, final net.kyori.adventure.chat.ChatType.Bound boundChatType) {
        this.sendChatType(message, boundChatType);
    }

    @Override
    public void sendMessage(final net.kyori.adventure.chat.SignedMessage signedMessage, final net.kyori.adventure.chat.ChatType.Bound boundChatType) {
        this.sendChatType(
            signedMessage.unsignedContent() == null ? net.kyori.adventure.text.Component.text(signedMessage.message()) : signedMessage.unsignedContent(),
            boundChatType
        );
    }

    private void sendChatType(final net.kyori.adventure.text.Component message, final net.kyori.adventure.chat.ChatType.Bound boundChatType) {
        final net.minecraft.server.MinecraftServer server = net.minecraft.server.MinecraftServer.getServer();
        if (server != null) {
            final net.minecraft.core.Registry<net.minecraft.network.chat.ChatType> chatTypes = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.CHAT_TYPE);
            final net.minecraft.network.chat.ChatType chatType = chatTypes.getValue(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.CHAT_TYPE,
                io.papermc.paper.adventure.PaperAdventure.asVanilla(boundChatType.type().key())
            ));
            if (chatType != null) {
                this.sendMessage(decorate(chatTypes.wrapAsHolder(chatType), boundChatType.name(), boundChatType.target(), message));
                return;
            }
        }

        this.sendMessage(message);
    }

    static net.kyori.adventure.text.Component decorate(final net.minecraft.core.Holder<net.minecraft.network.chat.ChatType> chatType, final net.kyori.adventure.text.Component name, final net.kyori.adventure.text.Component target, final net.kyori.adventure.text.Component message) {
        final net.minecraft.network.chat.ChatType.Bound bound = new net.minecraft.network.chat.ChatType.Bound(
            chatType,
            io.papermc.paper.adventure.PaperAdventure.asVanilla(name),
            java.util.Optional.ofNullable(target).map(io.papermc.paper.adventure.PaperAdventure::asVanilla)
        );
        return io.papermc.paper.adventure.PaperAdventure.asAdventure(bound.decorate(io.papermc.paper.adventure.PaperAdventure.asVanilla(message)));
    }
    // Paper end - render the bound chat type for chat messages

    @Override
    public boolean hasPermission(String name) {
        return io.papermc.paper.configuration.GlobalConfiguration.get().console.hasAllPermissions || super.hasPermission(name);
    }

    @Override
    public boolean hasPermission(org.bukkit.permissions.Permission perm) {
        return io.papermc.paper.configuration.GlobalConfiguration.get().console.hasAllPermissions || super.hasPermission(perm);
    }
}
