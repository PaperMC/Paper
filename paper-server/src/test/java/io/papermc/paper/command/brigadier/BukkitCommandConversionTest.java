package io.papermc.paper.command.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.bukkit.BukkitBrigForwardingMap;
import io.papermc.paper.plugin.configuration.PluginMeta;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.support.RegistryHelper;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@Normal
public class BukkitCommandConversionTest {

    private CommandSender getSender() {
        return Mockito.mock(CommandSender.class);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    public void test() throws CommandSyntaxException {
        CommandSender sender = this.getSender();
        CommandSourceStack object = Mockito.mock(CommandSourceStack.class);
        Mockito.when(object.getLocation()).thenReturn(new Location(null, 0, 0, 0));

        CommandDispatcher dispatcher = RegistryHelper.context().datapack().getCommands().upstreamDispatcher;
        dispatcher.setConsumer((context, success, result) -> {});
        CommandMap commandMap = new SimpleCommandMap(Bukkit.getServer(), new BukkitBrigForwardingMap());
        Map<String, Command> stringCommandMap = commandMap.getKnownCommands();
        // All commands should be mirrored -- or equal
        int commandMapSize = stringCommandMap.size();
        ExampleCommand exampleCommand = new ExampleCommand();

        Assertions.assertEquals(commandMapSize, dispatcher.getRoot().getChildren().size());

        // Register a new command
        commandMap.register("test", exampleCommand);
        Assertions.assertEquals(commandMapSize + (3 * 2), stringCommandMap.size()); // Make sure commands are accounted for, including those with namespaced keys

        // Test Registration
        for (String alias : exampleCommand.getAliases()) {
            Assertions.assertEquals(exampleCommand, stringCommandMap.get(alias));
            Assertions.assertEquals(exampleCommand, stringCommandMap.get("test:" + alias));
        }
        // Test command instance equality
        Assertions.assertEquals(exampleCommand, stringCommandMap.get(exampleCommand.getName()));
        Assertions.assertEquals(exampleCommand, stringCommandMap.get("test:" + exampleCommand.getName()));

        // Test command map execution
        commandMap.dispatch(sender, "main-example example");
        Assertions.assertEquals(1, exampleCommand.invocations);
        Assertions.assertEquals(List.of("complete"), commandMap.tabComplete(sender, "main-example 1 2"));

        // Test dispatcher execution
        dispatcher.execute("main-example example", object);
        Assertions.assertEquals(2, exampleCommand.invocations);

        dispatcher.execute("test:example2 example", object);
        Assertions.assertEquals(3, exampleCommand.invocations);

        Suggestions suggestions = (Suggestions) dispatcher.getCompletionSuggestions(dispatcher.parse("main-example 1 2", object)).join();
        Assertions.assertEquals("complete", suggestions.getList().getFirst().getText());


        // Test command map removal
        commandMap.getKnownCommands().remove("test");
        Assertions.assertNull(commandMap.getCommand("test"));
        Assertions.assertNull(dispatcher.getRoot().getChild("test"));
    }

    @Test
    public void testWrapNodeForDisabledPlugin() {
        PluginMeta pluginMeta = Mockito.mock(PluginMeta.class);
        Mockito.when(pluginMeta.getName()).thenReturn("NotLoadedPlugin");

        APICommandMeta meta = new APICommandMeta(pluginMeta, "An example command.", List.of("disabled-example-alias"), null);
        Assertions.assertNull(meta.plugin());

        LiteralCommandNode<CommandSourceStack> node = LiteralArgumentBuilder.<CommandSourceStack>literal("disabled-example").build();
        node.apiCommandMeta = meta;

        Command command = Assertions.assertDoesNotThrow(() -> PaperBrigadier.wrapNode(node));
        Assertions.assertEquals("disabled-example", command.getName());
        Assertions.assertEquals(List.of("disabled-example-alias"), command.getAliases());
    }

    private static class ExampleCommand extends Command {

        int invocations;

        protected ExampleCommand() {
            super("main-example", "This is an example.", "", List.of("example", "example2"));
        }

        @Override
        public boolean execute(final CommandSender sender, final String commandLabel, final String[] args) {
            Assertions.assertEquals("example", args[0]);
            this.invocations++;
            return true;
        }

        @Override
        public List<String> tabComplete(final CommandSender sender, final String alias, final String[] args) throws IllegalArgumentException {
            Assertions.assertEquals(2, args.length);
            return List.of("complete");
        }
    }
}
