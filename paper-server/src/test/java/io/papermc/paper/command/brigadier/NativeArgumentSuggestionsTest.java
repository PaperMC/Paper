package io.papermc.paper.command.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.RootCommandNode;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

@Normal
public class NativeArgumentSuggestionsTest {

    private static CommandSourceStack createSourceStack() {
        return new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, PermissionSet.ALL_PERMISSIONS, CommonComponents.EMPTY, null);
    }

    private static <S> List<String> suggest(final ArgumentType<?> type, final S source, final String input) {
        final CommandContext<S> context = new CommandContextBuilder<S>(new CommandDispatcher<>(), source, new RootCommandNode<>(), 0).build(input);
        return type.listSuggestions(context, new SuggestionsBuilder(input, 0)).join().getList().stream().map(Suggestion::getText).toList();
    }

    // API suggestion providers and custom argument types receive a context using the legacy command source stack
    @Test
    public void testLegacyCommandSourceStack() {
        final CommandSourceStack stack = createSourceStack();

        Assertions.assertTrue(suggest(ArgumentTypes.gameMode(), stack, "").contains("survival"), "game modes were not suggested");
        // selectors are only suggested if the permissions of the source stack are used
        Assertions.assertTrue(suggest(ArgumentTypes.player(), stack, "@").contains("@a"), "selectors were not suggested");
    }

    @Test
    public void testSuggestionContext() {
        final CommandSourceStack stack = createSourceStack();
        final SuggestionContext context = CommandSourceStackSuggestionContext.from(stack.getBukkitSender(), stack);

        Assertions.assertTrue(suggest(ArgumentTypes.gameMode(), context, "").contains("survival"), "game modes were not suggested");
        Assertions.assertTrue(suggest(ArgumentTypes.player(), context, "@").contains("@a"), "selectors were not suggested");
    }
}
