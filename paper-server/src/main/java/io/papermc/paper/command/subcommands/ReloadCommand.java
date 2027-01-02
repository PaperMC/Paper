package io.papermc.paper.command.subcommands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.PaperCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.CraftServer;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;
import static org.bukkit.command.Command.broadcastCommandMessage;

public final class ReloadCommand {

    private ReloadCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("reload")
            .requires(PaperCommand.hasPermission("reload"))
            .executes(context -> {
                doReload(context.getSource().getSender());
                return Command.SINGLE_SUCCESS;
            });
    }

    private static void doReload(final CommandSender sender) {
        broadcastCommandMessage(sender, text("Please note that this command is not supported and may cause issues.", RED));
        broadcastCommandMessage(sender, text("If you encounter any issues please use the /stop command to restart your server.", RED));

        final CraftServer server = (CraftServer) sender.getServer();
        server.reloadPaperConfiguration();
        server.reloadCount++;

        broadcastCommandMessage(sender, text("Paper config reload complete.", GREEN));
    }
}
