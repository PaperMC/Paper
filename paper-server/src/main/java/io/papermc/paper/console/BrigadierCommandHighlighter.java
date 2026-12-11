package io.papermc.paper.console;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.regex.Pattern;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jspecify.annotations.Nullable;
import org.jline.reader.Highlighter;
import org.jline.reader.LineReader;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;

public final class BrigadierCommandHighlighter implements Highlighter {
    private static final int[] COLORS = {AttributedStyle.CYAN, AttributedStyle.YELLOW, AttributedStyle.GREEN, AttributedStyle.MAGENTA, /* Client uses GOLD here, not BLUE, however there is no GOLD AttributedStyle. */ AttributedStyle.BLUE};
    private final ConsoleCommandView view;
    /*
     * jline re-highlights the buffer on every redisplay, which includes every time a log line is printed above the
     * prompt. Cache the last result so unchanged input isn't re-parsed each time.
     * Keyed on the console's command tree as well, since it is replaced when the tree changes.
     */
    private volatile @Nullable CachedHighlight cache;

    public BrigadierCommandHighlighter(final @NonNull ConsoleCommandView view) {
        this.view = view;
    }

    @Override
    public AttributedString highlight(final @NonNull LineReader reader, final @NonNull String buffer) {
        if (buffer.isEmpty()) {
            // The prompt is redrawn for every log line; don't let that trigger a lazy tree rebuild when nothing is typed.
            return AttributedString.EMPTY;
        }
        final ConsoleCommandView.Tree tree = this.view.tree();
        if (tree == null) { // worlds haven't been loaded yet
            return new AttributedString(buffer, AttributedStyle.DEFAULT.foreground(AttributedStyle.RED));
        }
        final CachedHighlight cached = this.cache;
        if (cached != null && cached.tree() == tree && cached.buffer().equals(buffer)) {
            return cached.highlighted();
        }
        final AttributedString highlighted = highlight(buffer, tree.parse(new StringReader(buffer)).parseResults());
        this.cache = new CachedHighlight(buffer, tree, highlighted);
        return highlighted;
    }

    private static AttributedString highlight(final String buffer, final ParseResults<SuggestionContext> results) {
        final AttributedStringBuilder builder = new AttributedStringBuilder();
        int pos = 0;
        int component = -1;
        for (final ParsedCommandNode<SuggestionContext> node : results.getContext().getLastChild().getNodes()) {
            if (node.getRange().getStart() >= buffer.length()) {
                break;
            }
            final int start = node.getRange().getStart();
            final int end = Math.min(node.getRange().getEnd(), buffer.length());
            builder.append(buffer.substring(pos, start), AttributedStyle.DEFAULT);
            if (node.getNode() instanceof LiteralCommandNode) {
                builder.append(buffer.substring(start, end), AttributedStyle.DEFAULT);
            } else {
                if (++component >= COLORS.length) {
                    component = 0;
                }
                builder.append(buffer.substring(start, end), AttributedStyle.DEFAULT.foreground(COLORS[component]));
            }
            pos = end;
        }
        if (pos < buffer.length()) {
            builder.append((buffer.substring(pos)), AttributedStyle.DEFAULT.foreground(AttributedStyle.RED));
        }
        return builder.toAttributedString();
    }

    @Override
    public void setErrorPattern(final Pattern errorPattern) {}

    @Override
    public void setErrorIndex(final int errorIndex) {}

    private record CachedHighlight(String buffer, ConsoleCommandView.Tree tree, AttributedString highlighted) {
    }
}
