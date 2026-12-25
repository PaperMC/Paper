package io.papermc.paper.console;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.ParseResults;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.jline.reader.CompletingParsedLine;
import org.jline.reader.ParsedLine;
import org.jline.reader.Parser;
import org.jline.reader.SyntaxError;
import org.jline.reader.impl.DefaultParser;

public class BrigadierConsoleParser implements Parser {

    private static final Parser FALLBACK_PARSER = new DefaultParser();
    private final ConsoleCommandView view;

    public BrigadierConsoleParser(final ConsoleCommandView view) {
        this.view = view;
    }

    @Override
    public ParsedLine parse(final String line, final int cursor, final ParseContext context) throws SyntaxError {
        final SuggestionBox.Result result = this.view.parse(new StringReader(line));
        if (result == null) { // worlds haven't been loaded yet
            return FALLBACK_PARSER.parse(line, cursor, context);
        }
        final ParseResults<SuggestionContext> results = result.parseResults();
        final ImmutableStringReader reader = results.getReader();
        final List<String> words = new ArrayList<>();
        CommandContextBuilder<SuggestionContext> currentContext = results.getContext();
        int currentWordIdx = -1;
        int wordIdx = -1;
        int inWordCursor = -1;
        if (currentContext.getRange().getLength() > 0) {
            do {
                for (final ParsedCommandNode<SuggestionContext> node : currentContext.getNodes()) {
                    final StringRange nodeRange = node.getRange();
                    String current = nodeRange.get(reader);
                    words.add(current);
                    currentWordIdx++;
                    if (wordIdx == -1 && nodeRange.getStart() <= cursor && nodeRange.getEnd() >= cursor) {
                        // if cursor is in the middle of a parsed word/node
                        wordIdx = currentWordIdx;
                        inWordCursor = cursor - nodeRange.getStart();
                    }
                }
                currentContext = currentContext.getChild();
            } while (currentContext != null);
        }
        final String leftovers = reader.getRemaining();
        if (!leftovers.isEmpty() && leftovers.isBlank()) {
            // if brig didn't consume the whole line, and everything else is blank, add a new empty word
            currentWordIdx++;
            words.add("");
            if (wordIdx == -1) {
                wordIdx = currentWordIdx;
                inWordCursor = 0;
            }
        } else if (!leftovers.isEmpty()) {
            // if there are unparsed leftovers, add a new word with the remaining input
            currentWordIdx++;
            words.add(leftovers);
            if (wordIdx == -1) {
                wordIdx = currentWordIdx;
                inWordCursor = cursor - reader.getCursor();
            }
        }
        if (wordIdx == -1) {
            currentWordIdx++;
            words.add("");
            wordIdx = currentWordIdx;
            inWordCursor = 0;
        }
        return new BrigadierParsedLine(words.get(wordIdx), inWordCursor, wordIdx, words, line, cursor);
    }

    // Brigadier reads quotes and escapes itself, so completions are inserted as is, and the typed word is the parsed word.
    record BrigadierParsedLine(String word, int wordCursor, int wordIndex, List<String> words, String line, int cursor) implements CompletingParsedLine {
        @Override
        public CharSequence escape(final CharSequence candidate, final boolean complete) {
            return candidate;
        }

        @Override
        public int rawWordCursor() {
            return this.wordCursor;
        }

        @Override
        public int rawWordLength() {
            return this.word.length();
        }
    }
}
