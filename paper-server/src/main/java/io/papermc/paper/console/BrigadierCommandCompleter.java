package io.papermc.paper.console;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.logging.LogUtils;
import io.papermc.paper.adventure.PaperAdventure;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.network.chat.ComponentUtils;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jline.reader.Candidate;
import org.jline.reader.LineReader;
import org.jline.reader.ParsedLine;
import org.slf4j.Logger;

import static com.destroystokyo.paper.event.server.AsyncTabCompleteEvent.Completion.completion;

public final class BrigadierCommandCompleter {
    public static final long COMPLETION_TIMEOUT_SECONDS = 5;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Suggestions EMPTY_SUGGESTIONS = new Suggestions(StringRange.at(0), List.of());
    private final ConsoleCommandView view;

    public BrigadierCommandCompleter(final @NonNull ConsoleCommandView view) {
        this.view = view;
    }

    public void complete(final @NonNull LineReader reader, final @NonNull ParsedLine line, final @NonNull List<Candidate> candidates, final @NonNull List<Completion> existing) {
        if (!io.papermc.paper.configuration.GlobalConfiguration.get().console.enableBrigadierCompletions) {
            this.addCandidates(candidates, Collections.emptyList(), existing, new ParseContext(line.line(), 0));
            return;
        }
        final SuggestionBox.Result results = this.view.parse(new StringReader(line.line()));
        if (results == null) { // worlds haven't been loaded yet
            return;
        }
        this.addCandidates(
            candidates,
            awaitSuggestions(results.computeSuggestions(line.cursor())).getList(),
            existing,
            new ParseContext(line.line(), results.parseResults().getContext().findSuggestionContext(line.cursor()).startPos)
        );
    }

    /**
     * Most suggestions complete immediately from the console's snapshot; only those needing the server (server-only
     * suggestion providers, objectives) wait on the server thread, so a stalled server can't block the console forever.
     */
    private static Suggestions awaitSuggestions(final CompletableFuture<Suggestions> future) {
        try {
            return future.get(COMPLETION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (final TimeoutException e) {
            future.cancel(false);
            LOGGER.warn("Timed out computing command completions after {} seconds", COMPLETION_TIMEOUT_SECONDS);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (final ExecutionException e) {
            LOGGER.warn("Failed to compute command completions", e.getCause());
        }
        return EMPTY_SUGGESTIONS;
    }

    private void addCandidates(
        final @NonNull List<Candidate> candidates,
        final @NonNull List<Suggestion> brigSuggestions,
        final @NonNull List<Completion> existing,
        final @NonNull ParseContext context
    ) {
        brigSuggestions.forEach(it -> {
            if (it.getText().isEmpty()) return;
            candidates.add(toCandidate(it, context));
        });
        for (final AsyncTabCompleteEvent.Completion completion : existing) {
            if (completion.suggestion().isEmpty() || brigSuggestions.stream().anyMatch(it -> it.getText().equals(completion.suggestion()))) {
                continue;
            }
            candidates.add(toCandidate(completion));
        }
    }

    private static Candidate toCandidate(final Suggestion suggestion, final @NonNull ParseContext context) {
        Component tooltip = null;
        if (suggestion.getTooltip() != null) {
            tooltip = PaperAdventure.asAdventure(ComponentUtils.fromMessage(suggestion.getTooltip()));
        }
        return toCandidate(context.line.substring(context.suggestionStart, suggestion.getRange().getStart()) + suggestion.getText(), tooltip);
    }

    private static @NonNull Candidate toCandidate(final @NonNull Completion completion) {
        return toCandidate(completion.suggestion(), completion.tooltip());
    }

    private static @NonNull Candidate toCandidate(final @NonNull String suggestionText, final @Nullable Component tooltip) {
        final String suggestionTooltip = PaperAdventure.ANSI_SERIALIZER.serializeOr(tooltip, null);
        //noinspection SpellCheckingInspection
        return new PaperCandidate(
            suggestionText,
            suggestionText,
            null,
            suggestionTooltip,
            null,
            null,
            /*
            in an ideal world, this would sometimes be true if the suggestion represented the final possible value for a word.
            Like for `/execute alig`, pressing enter on align would add a trailing space if this value was true. But not all
            suggestions should add spaces after, like `/execute as @`, accepting any suggestion here would be valid, but its also
            valid to have a `[` following the selector
             */
            false
        );
    }

    private static @NonNull Completion toCompletion(final @NonNull Suggestion suggestion) {
        if (suggestion.getTooltip() == null) {
            return completion(suggestion.getText());
        }
        return completion(suggestion.getText(), PaperAdventure.asAdventure(ComponentUtils.fromMessage(suggestion.getTooltip())));
    }

    private record ParseContext(String line, int suggestionStart) {
    }

    public static final class PaperCandidate extends Candidate {
        public PaperCandidate(final String value, final String display, final String group, final String descr, final String suffix, final String key, final boolean complete) {
            super(value, display, group, descr, suffix, key, complete);
        }
    }
}
