package org.bukkit.craftbukkit.command;

import com.mojang.logging.LogUtils;
import io.papermc.paper.console.BrigadierCommandCompleter;
import io.papermc.paper.console.ConsoleCommandView;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import net.minecraft.server.dedicated.DedicatedServer;
import org.bukkit.craftbukkit.CraftServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import org.jline.reader.Candidate;
import org.jline.reader.Completer;
import org.jline.reader.LineReader;
import org.jline.reader.ParsedLine;
import org.bukkit.event.server.TabCompleteEvent;

public class ConsoleCommandCompleter implements Completer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final DedicatedServer server;
    private final BrigadierCommandCompleter brigadierCompleter;

    public ConsoleCommandCompleter(final DedicatedServer server, final ConsoleCommandView view) {
        this.server = server;
        this.brigadierCompleter = new BrigadierCommandCompleter(view);
    }

    // Paper start - Change method signature for JLine update
    @Override
    public void complete(LineReader reader, ParsedLine line, List<Candidate> candidates) {
        final CraftServer server = this.server.server;
        final String buffer = "/" + line.line();
        // Async Tab Complete
        final com.destroystokyo.paper.event.server.AsyncTabCompleteEvent event =
            new com.destroystokyo.paper.event.server.AsyncTabCompleteEvent(server.getConsoleSender(), buffer, true, null);
        event.callEvent();
        final List<com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion> completions = event.isCancelled() ? com.google.common.collect.ImmutableList.of() : event.completions();

        if (event.isCancelled() || event.isHandled()) {
            // Still fire sync event with the provided completions, if someone is listening
            if (!event.isCancelled() && TabCompleteEvent.getHandlerList().getRegisteredListeners().length > 0) {
                List<com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion> finalCompletions = new java.util.ArrayList<>(completions);
                final List<String> legacyCompletions = this.awaitOnMain(() -> {
                    org.bukkit.event.server.TabCompleteEvent syncEvent = new org.bukkit.event.server.TabCompleteEvent(server.getConsoleSender(), buffer,
                        finalCompletions.stream()
                            .map(com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion::suggestion)
                            .collect(java.util.stream.Collectors.toList()));
                    return syncEvent.callEvent() ? syncEvent.getCompletions() : com.google.common.collect.ImmutableList.of();
                });
                if (legacyCompletions != null) {
                    completions.removeIf(it -> !legacyCompletions.contains(it.suggestion())); // remove any suggestions that were removed
                    // add any new suggestions
                    for (final String completion : legacyCompletions) {
                        if (notNewSuggestion(completions, completion)) {
                            continue;
                        }
                        completions.add(com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion.completion(completion));
                    }
                }
            }

            this.addCompletions(reader, line, candidates, completions);
            return;
        }

        // Paper end
        final List<String> offers = this.awaitOnMain(() -> {
            final List<String> commandMapOffers = server.getCommandMap().tabComplete(server.getConsoleSender(), buffer);

            final TabCompleteEvent tabEvent = new TabCompleteEvent(server.getConsoleSender(), buffer, (commandMapOffers == null) ? Collections.emptyList() : commandMapOffers);
            server.getPluginManager().callEvent(tabEvent);

            return tabEvent.isCancelled() ? Collections.emptyList() : tabEvent.getCompletions();
        });
        if (offers == null) {
            this.addCompletions(reader, line, candidates, Collections.emptyList());
            return;
        }

        this.addCompletions(reader, line, candidates, offers.stream().map(com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion::completion).collect(java.util.stream.Collectors.toList()));
    }

    /**
     * Runs a task on the main thread and waits for its result, giving up after a timeout so a stalled server can't
     * block the console forever. A task that hasn't started by then is cancelled and won't run.
     *
     * @return the result, or {@code null} if it failed or timed out
     */
    private <T> @Nullable T awaitOnMain(final Supplier<T> task) {
        final CompletableFuture<T> future = CompletableFuture.supplyAsync(task, this.server::scheduleOnMain);
        try {
            return future.get(BrigadierCommandCompleter.COMPLETION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (final TimeoutException e) {
            future.cancel(false);
            LOGGER.warn("Timed out computing command completions after {} seconds", BrigadierCommandCompleter.COMPLETION_TIMEOUT_SECONDS);
        } catch (final ExecutionException e) {
            LOGGER.warn("Failed to compute command completions", e.getCause());
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private boolean notNewSuggestion(final List<com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion> completions, final String completion) {
        for (final com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion it : completions) {
            if (it.suggestion().equals(completion)) {
                return true;
            }
        }
        return false;
    }

    private void addCompletions(final LineReader reader, final ParsedLine line, final List<Candidate> candidates, final List<com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion> existing) {
        this.brigadierCompleter.complete(reader, line, candidates, existing);
    }
}
