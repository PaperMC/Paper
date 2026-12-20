package io.papermc.paper.command.brigadier;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.util.List;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlags;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.support.RegistryHelper;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

@Normal
class CommandTreeSnapshotTest {

    private static final List<String> ALIASES = List.of("message", "msg", "tell", "w", "m",
        "test:message", "test:msg", "test:tell", "test:w", "test:m", "minecraft:msg", "minecraft:tell", "minecraft:w");

    @Test
    void apiAliasOverrideRemovalAndReregistrationPreserveVanillaNamespacedCommands() {
        Commands commands = new Commands(dispatcher -> {
            for (String alias : List.of("msg", "tell", "w")) {
                CommandNode<net.minecraft.commands.CommandSourceStack> vanilla = dispatcher.register(
                    Commands.literal(alias).then(Commands.literal("vanilla")));
                dispatcher.register(Commands.literal("minecraft:" + alias).redirect(vanilla));
            }
        });
        PaperCommands registrar = new PaperCommands();
        registrar.setDispatcher(commands.upstreamDispatcher, Mockito.mock(net.minecraft.commands.CommandBuildContext.class));
        List<String> aliases = List.of("msg", "tell", "w", "m");
        Set<String> labels = registrar.registerWithFlagsInternal(null, "test", null,
            com.mojang.brigadier.builder.LiteralArgumentBuilder.<CommandSourceStack>literal("message")
                .then(com.mojang.brigadier.builder.LiteralArgumentBuilder.<CommandSourceStack>literal("plugin")).build(),
            null, aliases, Set.of());
        ServerPlayer player = player(server(), new LinkedBlockingQueue<>());
        RootCommandNode<SuggestionContext> initial = SuggestionBox.fromPacket(commands.suggestionBox().toPacket(player)).dispatcher.getRoot();
        assertEquals(10, labels.size());
        for (String label : labels) {
            assertNotNull(initial.getChild(label).getChild("plugin"), label);
            assertNull(initial.getChild(label).getChild("vanilla"), label);
        }
        for (String alias : List.of("msg", "tell", "w")) {
            assertNotNull(initial.getChild("minecraft:" + alias).getChild("vanilla"), alias);
        }
        for (String label : labels) {
            registrar.getDispatcher().getRoot().removeCommand(label);
        }
        RootCommandNode<SuggestionContext> removed = commands.suggestionBox().buildUsableCommandRoot(player);
        for (String label : labels) {
            assertNull(removed.getChild(label), label);
        }
        registrar.registerWithFlagsInternal(null, "test", null,
            com.mojang.brigadier.builder.LiteralArgumentBuilder.<CommandSourceStack>literal("message")
                .then(com.mojang.brigadier.builder.LiteralArgumentBuilder.<CommandSourceStack>literal("enabled")).build(),
            null, aliases, Set.of());
        RootCommandNode<SuggestionContext> enabled = SuggestionBox.fromPacket(commands.suggestionBox().toPacket(player)).dispatcher.getRoot();
        for (String label : labels) {
            assertNotNull(enabled.getChild(label).getChild("enabled"), label);
            assertNull(enabled.getChild(label).getChild("plugin"), label);
        }
        for (String alias : List.of("msg", "tell", "w")) {
            assertNotNull(removed.getChild("minecraft:" + alias).getChild("vanilla"), alias);
            assertNotNull(enabled.getChild("minecraft:" + alias).getChild("vanilla"), alias);
        }
    }

    @Test
    void runningReaderDoesNotIntersectOwnerMutation() throws Exception {
        Thread owner = Thread.currentThread();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Commands commands = new Commands(dispatcher -> {});
        commands.suggestionBox().dispatcher.getRoot().addChild(new com.mojang.brigadier.tree.LiteralCommandNode<>(
            "sentinel", null, com.mojang.brigadier.builder.LiteralArgumentBuilder.<SuggestionContext>literal("sentinel").getRequirement(), null, null, false
        ) {
            @Override
            public int hashCode() {
                int hash = super.hashCode();
                if (Thread.currentThread() != owner) {
                    awaitMutation();
                }
                return hash;
            }

            private void awaitMutation() {
                started.countDown();
                try {
                    if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError("owner did not release hash reader");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(exception);
                }
            }
        });
        commands.upstreamDispatcher.register(Commands.literal("ordinary"));
        MinecraftServer server = server();
        BlockingQueue<Runnable> completions = new LinkedBlockingQueue<>();
        Mockito.doAnswer(invocation -> {
            completions.add(invocation.getArgument(0));
            return null;
        }).when(server).execute(Mockito.any(Runnable.class));
        BlockingQueue<ClientboundCommandsPacket> packets = new LinkedBlockingQueue<>();
        ServerPlayer player = player(server, packets);
        Plugin plugin = Mockito.mock(Plugin.class);
        Mockito.when(plugin.isEnabled()).thenReturn(true);
        RegisteredListener reader = new RegisteredListener(new Listener() {}, (listener, event) -> {
            if (!((AsyncPlayerSendCommandsEvent<?>) event).hasFiredAsync()) {
                started.countDown();
                try {
                    if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError("owner did not release event reader");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(exception);
                }
            }
        }, EventPriority.NORMAL, plugin, false);
        AsyncPlayerSendCommandsEvent.getHandlerList().register(reader);
        try (MockedStatic<MinecraftServer> mocked = Mockito.mockStatic(MinecraftServer.class)) {
            mocked.when(MinecraftServer::getServer).thenReturn(server);
            commands.sendCommands(player);
            assertTrue(started.await(10, TimeUnit.SECONDS));
            commands.upstreamDispatcher.getRoot().removeCommand("ordinary");
            commands.upstreamDispatcher.register(Commands.literal("replacement"));
            release.countDown();
            Runnable completion = completions.poll(10, TimeUnit.SECONDS);
            assertNotNull(completion, "running reader must survive owner registry mutation");
            completion.run();
            ClientboundCommandsPacket packet = packets.poll(10, TimeUnit.SECONDS);
            assertNotNull(packet);
            RootCommandNode<SuggestionContext> root = SuggestionBox.fromPacket(packet).dispatcher.getRoot();
            assertNotNull(root.getChild("ordinary"));
            assertNull(root.getChild("replacement"));
        } finally {
            release.countDown();
            AsyncPlayerSendCommandsEvent.getHandlerList().unregister(reader);
        }
    }

    @Test
    void snapshotsAreBuiltOnOwnerBeforeQueuedSendsAndRegistryChurn() throws Exception {
        Thread owner = Thread.currentThread();
        AtomicInteger requirements = new AtomicInteger();
        Commands commands = new Commands(dispatcher -> {
            for (String alias : ALIASES) {
                dispatcher.register(Commands.literal(alias).requires(source -> {
                    assertSame(owner, Thread.currentThread(), "requirements must not run on the command sending pool");
                    requirements.incrementAndGet();
                    return true;
                }).then(Commands.literal("old")));
            }
        });
        MinecraftServer server = server();
        Mockito.when(server.isSameThread()).thenAnswer(invocation -> Thread.currentThread() == owner);
        BlockingQueue<Runnable> completions = new LinkedBlockingQueue<>();
        Mockito.doAnswer(invocation -> {
            completions.add(invocation.getArgument(0));
            return null;
        }).when(server).execute(Mockito.any(Runnable.class));
        BlockingQueue<ClientboundCommandsPacket> packets = new LinkedBlockingQueue<>();
        ServerPlayer first = player(server, packets);
        ServerPlayer second = player(server, packets);
        CountDownLatch occupied = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch reading = new CountDownLatch(2);
        CountDownLatch finishReading = new CountDownLatch(1);
        Plugin plugin = Mockito.mock(Plugin.class);
        Mockito.when(plugin.isEnabled()).thenReturn(true);
        RegisteredListener reader = new RegisteredListener(new Listener() {}, (listener, event) -> {
            if (!((AsyncPlayerSendCommandsEvent<?>) event).hasFiredAsync()) {
                reading.countDown();
                try {
                    if (!finishReading.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError("owner did not release command readers");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(exception);
                }
            }
        }, EventPriority.NORMAL, plugin, false);
        AsyncPlayerSendCommandsEvent.getHandlerList().register(reader);
        for (int i = 0; i < 2; i++) {
            Commands.COMMAND_SENDING_POOL.execute(() -> {
                occupied.countDown();
                try {
                    release.await();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        try (MockedStatic<MinecraftServer> mocked = Mockito.mockStatic(MinecraftServer.class)) {
            mocked.when(MinecraftServer::getServer).thenReturn(server);
            assertTrue(occupied.await(10, TimeUnit.SECONDS));
            commands.sendCommands(first);
            int beforeMarshal = requirements.get();
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try (MockedStatic<MinecraftServer> offThreadServer = Mockito.mockStatic(MinecraftServer.class)) {
                    offThreadServer.when(MinecraftServer::getServer).thenReturn(server);
                    commands.sendCommands(second);
                }
            }).get(10, TimeUnit.SECONDS);
            assertEquals(beforeMarshal, requirements.get(), "off-thread entry must only enqueue owner work");
            Runnable marshalled = completions.poll(10, TimeUnit.SECONDS);
            assertNotNull(marshalled, "off-thread send must marshal to the owner");
            marshalled.run();
            assertTrue(requirements.get() >= ALIASES.size() * 2, "both snapshots must be filtered before enqueue");
            for (String alias : ALIASES) {
                commands.upstreamDispatcher.getRoot().removeCommand(alias);
            }
            for (int i = 0; i < 128; i++) {
                commands.upstreamDispatcher.register(Commands.literal("bulk" + i));
            }
            for (String alias : ALIASES) {
                commands.upstreamDispatcher.register(Commands.literal(alias).then(Commands.literal("replacement")));
            }
            release.countDown();
            assertTrue(reading.await(10, TimeUnit.SECONDS), "both actual async event workers must be reading snapshots");
            // These readers are now in real send tasks, not merely queued behind the pool gate.
            for (String alias : ALIASES) {
                commands.upstreamDispatcher.getRoot().removeCommand(alias);
                commands.upstreamDispatcher.register(Commands.literal(alias).then(Commands.literal("latest")));
            }
            finishReading.countDown();
            for (int i = 0; i < 2; i++) {
                Runnable completion = completions.poll(10, TimeUnit.SECONDS);
                assertNotNull(completion, "async command build must schedule its owner completion");
                completion.run();
            }
            for (int i = 0; i < 2; i++) {
                ClientboundCommandsPacket packet = packets.poll(10, TimeUnit.SECONDS);
                assertNotNull(packet);
                RootCommandNode<SuggestionContext> root = SuggestionBox.fromPacket(packet).dispatcher.getRoot();
                for (String alias : ALIASES) {
                    assertNotNull(root.getChild(alias).getChild("old"), alias);
                    assertNull(root.getChild(alias).getChild("replacement"), alias);
                }
                assertNull(root.getChild("bulk0"));
            }
            commands.sendCommands(first);
            Runnable refreshed = completions.poll(10, TimeUnit.SECONDS);
            assertNotNull(refreshed);
            refreshed.run();
            ClientboundCommandsPacket packet = packets.poll(10, TimeUnit.SECONDS);
            assertNotNull(packet);
            RootCommandNode<SuggestionContext> current = SuggestionBox.fromPacket(packet).dispatcher.getRoot();
            assertNotNull(current.getChild("bulk127"));
            for (String alias : ALIASES) {
                assertNotNull(current.getChild(alias).getChild("latest"), alias);
                assertNull(current.getChild(alias).getChild("old"), alias);
            }
        } finally {
            release.countDown();
            finishReading.countDown();
            AsyncPlayerSendCommandsEvent.getHandlerList().unregister(reader);
        }
    }

    @Test
    void deadRedirectChildrenAreDetachedAndShared() {
        Commands commands = new Commands(dispatcher -> {
            CommandNode<net.minecraft.commands.CommandSourceStack> target = Commands.literal("removed")
                .then(Commands.literal("shared").then(Commands.literal("before")))
                .then(Commands.literal("denied").requires(source -> false).executes(context -> 1)).build();
            target.addChild(Commands.literal("loop").redirect(target).build());
            dispatcher.getRoot().addChild(target);
            dispatcher.register(Commands.literal("fallback").redirect(target));
            dispatcher.register(Commands.literal("fallback2").redirect(target));
            dispatcher.register(Commands.literal("normal").redirect(dispatcher.getRoot()));
        });
        commands.upstreamDispatcher.getRoot().removeCommand("removed");
        MinecraftServer server = server();
        ServerPlayer player = player(server, new LinkedBlockingQueue<>());
        RootCommandNode<SuggestionContext> live = commands.suggestionBox().dispatcher.getRoot();
        CommandNode<SuggestionContext> liveChild = live.getChild("fallback").getRedirect().getChild("shared");
        RootCommandNode<SuggestionContext> snapshot = commands.suggestionBox().buildUsableCommandRoot(player);
        CommandNode<SuggestionContext> child = snapshot.getChild("fallback").getChild("shared");
        assertNotNull(child);
        assertNotSame(liveChild, child, "fallback must not retain dispatcher nodes");
        assertSame(child, snapshot.getChild("fallback2").getChild("shared"));
        assertNotNull(snapshot.getChild("fallback").getChild("denied"), "preserve existing fallback visibility");
        assertSame(snapshot, snapshot.getChild("normal").getRedirect());
        liveChild.removeCommand("before");
        liveChild.addChild(com.mojang.brigadier.builder.LiteralArgumentBuilder.<SuggestionContext>literal("after").build());
        assertNotNull(child.getChild("before"));
        assertNull(child.getChild("after"));
        try (MockedStatic<MinecraftServer> mocked = Mockito.mockStatic(MinecraftServer.class)) {
            mocked.when(MinecraftServer::getServer).thenReturn(server);
            ClientboundCommandsPacket packet = new ClientboundCommandsPacket(snapshot, SuggestionBox.COMMAND_NODE_INSPECTOR);
            RootCommandNode<SuggestionContext> decoded = SuggestionBox.fromPacket(packet).dispatcher.getRoot();
            assertNotNull(decoded.getChild("fallback").getChild("shared").getChild("before"));
            assertSame(decoded, decoded.getChild("normal").getRedirect());
            CommandNode<SuggestionContext> loop = decoded.getChild("fallback").getChild("loop");
            CommandNode<SuggestionContext> redirectedTarget = loop.getRedirect();
            assertSame(redirectedTarget, redirectedTarget.getChild("loop").getRedirect(), "mixed child/redirect cycles retain identity");
            assertNotNull(redirectedTarget.getChild("shared").getChild("before"));
            CommandNode<SuggestionContext> denied = decoded.getChild("fallback").getChild("denied");
            assertTrue(SuggestionBox.COMMAND_NODE_INSPECTOR.isExecutable(denied));
            assertTrue(SuggestionBox.COMMAND_NODE_INSPECTOR.isRestricted(denied));
        }
    }

    private static MinecraftServer server() {
        MinecraftServer server = Mockito.mock(MinecraftServer.class, Mockito.RETURNS_DEEP_STUBS);
        Mockito.when(server.isSameThread()).thenReturn(true);
        Mockito.when(server.reloadableRegistries().lookup()).thenReturn(RegistryHelper.context().registries());
        return server;
    }

    private static ServerPlayer player(MinecraftServer server, BlockingQueue<ClientboundCommandsPacket> packets) {
        ServerPlayer player = Mockito.mock(ServerPlayer.class);
        ServerLevel level = Mockito.mock(ServerLevel.class);
        Mockito.when(player.level()).thenReturn(level);
        Mockito.when(level.getServer()).thenReturn(server);
        Mockito.when(level.enabledFeatures()).thenReturn(FeatureFlags.REGISTRY.allFlags());
        Mockito.when(player.permissions()).thenReturn(PermissionSet.ALL_PERMISSIONS);
        Mockito.when(player.createCommandSourceStack()).thenReturn(Mockito.mock(net.minecraft.commands.CommandSourceStack.class));
        CraftPlayer bukkitPlayer = Mockito.mock(CraftPlayer.class);
        Mockito.when(player.getBukkitEntity()).thenReturn(bukkitPlayer);
        Mockito.when(bukkitPlayer.getServer()).thenReturn(Bukkit.getServer());
        player.connection = Mockito.mock(ServerGamePacketListenerImpl.class);
        Mockito.doAnswer(invocation -> {
            if (invocation.getArgument(0) instanceof ClientboundCommandsPacket packet) {
                packets.add(packet);
            }
            return null;
        }).when(player.connection).send(Mockito.any());
        return player;
    }
}
