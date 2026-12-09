package io.papermc.paper.util;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.util.FutureChain;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

@Normal
class FutureChainTest {

    @Test
    void chainedTaskCanAppendFromSaturatedSingleThreadExecutor() {
        // Mirrors the chat executor when misc.chat-threads.chat-executor-max-size is 1:
        // a cached-style pool with no queue, so a nested submission is rejected while its only thread is busy.
        final ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 60L, TimeUnit.SECONDS, new SynchronousQueue<>());
        try {
            final FutureChain chain = new FutureChain(executor);
            final List<Integer> ran = new CopyOnWriteArrayList<>();
            final CompletableFuture<Void> done = new CompletableFuture<>();
            chain.append(CompletableFuture.completedFuture(1), value -> {
                ran.add(value);
                chain.append(CompletableFuture.completedFuture(2), inner -> {
                    ran.add(inner);
                    done.complete(null);
                });
            });
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> done.get());
            assertEquals(List.of(1, 2), ran);
        } finally {
            executor.shutdownNow();
        }
    }
}
