package org.spigotmc;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.configuration.GlobalConfiguration;
import java.io.File;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RestartCommand {

    public static final String DESCRIPTION = "Restarts the server";

    public static LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("restart")
            .requires(Commands.restricted(Commands.hasPermission("bukkit.command.restart")))
            .executes(RestartCommand::execute)
            .build();
    }

    private static int execute(final CommandContext<CommandSourceStack> context) {
        MinecraftServer.getServer().processQueue.add(RestartCommand::restart);
        return Command.SINGLE_SUCCESS;
    }

    public static void restart() {
        RestartCommand.restart(GlobalConfiguration.get().watchdog.restartScript);
    }

    private static void restart(final String restartScript) {
        try {
            final boolean isRestarting = addShutdownHook(restartScript);
            if (isRestarting) {
                System.out.println("Attempting to restart with " + GlobalConfiguration.get().watchdog.restartScript);
            } else {
                System.out.println("Startup script '" + GlobalConfiguration.get().watchdog.restartScript + "' does not exist! Stopping server.");
            }

            WatchdogThread.doStop();

            shutdownServer(isRestarting);
        } catch (final Exception ex) {
            ex.printStackTrace();
        }
    }

    private static void shutdownServer(final boolean isRestarting) {
        if (MinecraftServer.getServer().isSameThread()) {
            // Kick all players
            for (final ServerPlayer p : com.google.common.collect.ImmutableList.copyOf(MinecraftServer.getServer().getPlayerList().getPlayers())) {
                p.connection.disconnect(io.papermc.paper.configuration.GlobalConfiguration.get().messages.kick.restart, org.bukkit.event.player.PlayerKickEvent.Cause.RESTART_COMMAND);
            }
            // Give the socket a chance to send the packets
            try {
                Thread.sleep(100);
            } catch (final InterruptedException _) {
            }

            closeSocket();

            // Actually shutdown
            try {
                MinecraftServer.getServer().close(); // calls stop()
            } catch (final Throwable _) {
            }

            // Actually stop the JVM
            System.exit(0);
        } else {
            // Mark the server to shutdown at the end of the tick
            MinecraftServer.getServer().halt(false, isRestarting);

            // wait 10 seconds to see if we're actually going to try shutdown
            try {
                Thread.sleep(10000);
            } catch (InterruptedException ignored) {}

            // Check if we've actually hit a state where the server is going to safely shutdown
            // if we have, let the server stop as usual
            if (MinecraftServer.getServer().isStopped()) {
                return;
            }

            // If the server hasn't stopped by now, assume worse case and kill
            closeSocket();
            System.exit(0);
        }
    }

    private static void closeSocket() {
        // Close the socket so we can rebind with the new process
        MinecraftServer.getServer().getConnection().stop();

        // Give time for it to kick in
        try {
            Thread.sleep(100);
        } catch (final InterruptedException ignored) {}
    }

    public static boolean addShutdownHook(final String restartScript) {
        final String[] split = restartScript.split(" ");
        if (split.length > 0 && new File(split[0]).isFile()) {
            final Thread shutdownHook = new Thread(() -> {
                try {
                    final String os = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
                    String[] commands;
                    if (os.contains("win")) {
                        commands = new String[]{"cmd", "/c", "start", restartScript};
                    } else {
                        commands = new String[]{"sh", "-c", restartScript};
                    }
                    new ProcessBuilder(commands).start();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

            shutdownHook.setDaemon(true);
            Runtime.getRuntime().addShutdownHook(shutdownHook);
            return true;
        } else {
            return false;
        }
    }
}
