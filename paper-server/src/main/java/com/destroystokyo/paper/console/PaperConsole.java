package com.destroystokyo.paper.console;

import io.papermc.paper.configuration.GlobalConfiguration;
import io.papermc.paper.console.BrigadierCommandHighlighter;
import io.papermc.paper.console.BrigadierCompletionMatcher;
import io.papermc.paper.console.BrigadierConsoleParser;
import io.papermc.paper.console.ConsoleCommandView;
import io.papermc.paper.util.PaperCacheDir;
import io.papermc.pearl.console.ConsoleKeys;
import io.papermc.pearl.console.ConsoleMode;
import io.papermc.pearl.console.PearlConsole;
import io.papermc.pearl.console.log4j.PearlConsoleAppender;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.util.StringUtil;
import org.bukkit.craftbukkit.Main;
import org.bukkit.craftbukkit.command.ConsoleCommandCompleter;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;

public final class PaperConsole {

    private static final ComponentLogger LOGGER = ComponentLogger.logger(PaperConsole.class);

    private final DedicatedServer server;
    private final PearlConsole console;
    private final ConsoleCommandView commandView;

    public PaperConsole(DedicatedServer server) {
        this.server = server;
        this.commandView = new ConsoleCommandView(server);
        if (Main.useJline) {
            // only kept up to date when it can be used (highlighting/completion)
            server.consoleCommandView = this.commandView;
        }
        final PearlConsole.Builder builder = PearlConsole.builder()
            .logger(LOGGER)
            .commands(this::runCommand)
            .terminal(terminal -> terminal
                .reader(this::buildReader)
                .onInterrupt(line -> {
                    if (line.isEmpty()) {
                        this.server.halt(false);
                    }
                })
                .onEndOfFile(() -> this.server.halt(false)));
        if (!Main.useJline) {
            builder.mode(ConsoleMode.PLAIN);
        }
        this.console = builder.build();
    }

    public void start() {
        PearlConsoleAppender.attach(this.console);
        this.console.run();
    }

    public void stopping() {
        this.console.stopping();
    }

    private LineReader buildReader(LineReaderBuilder builder) {
        builder
                .appName("Paper")
                .variable(LineReader.HISTORY_FILE, PaperCacheDir.moveFromServerRootAndGet(".console_history", "console_history"))
                .completer(new ConsoleCommandCompleter(this.server, this.commandView))
                .option(LineReader.Option.COMPLETE_IN_WORD, true)
                .option(LineReader.Option.DISABLE_EVENT_EXPANSION, true); // pass input to the server exactly as typed
        if (GlobalConfiguration.get().console.enableBrigadierHighlighting) {
            builder.highlighter(new BrigadierCommandHighlighter(this.commandView));
        }
        if (GlobalConfiguration.get().console.enableBrigadierCompletions) {
            builder.parser(new BrigadierConsoleParser(this.commandView));
            builder.completionMatcher(new BrigadierCompletionMatcher());
        }
        final LineReader reader = builder.build();
        ConsoleKeys.bindKeypad(reader);
        return reader;
    }

    private void runCommand(String command) {
        // terminals interpret pressing [enter] and pasting a multi-line string differently,
        // the latter makes the line reader read it as a single line - and we don't want that
        // https://github.com/PaperMC/Paper/issues/13006
        command.trim().lines()
            .filter(line -> !line.isEmpty())
            .forEach(line -> {
                for (char character : line.toCharArray()) {
                    if (!StringUtil.isAllowedChatCharacter(character)) {
                        LOGGER.info(
                            Component.text()
                                .append(Component.text("Illegal console input character: 0x"))
                                .append(Component.text(Integer.toHexString(character)))
                                .color(NamedTextColor.RED)
                                .build()
                        );
                        return;
                    }
                }

                this.server.handleConsoleInput(line);
            });
    }

}
