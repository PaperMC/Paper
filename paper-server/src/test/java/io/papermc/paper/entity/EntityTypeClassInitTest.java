package io.papermc.paper.entity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.bukkit.entity.EntityType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code PaperBootstrap} initializes {@link EntityType} on a separate thread while the main thread bootstraps the game.
 * That is only safe as long as it doesn't initialize server classes or registries, which could deadlock with the main
 * thread or access registries too early. Class initialization happens once per JVM, so this is checked in a fresh one.
 */
@Tag("Normal") // Not @Normal, its environment setup itself fails if EntityType accesses registries, hiding the cause
public class EntityTypeClassInitTest {

    private static final String CLASS_INIT_LOG = "[class,init]";
    private static final String INITIALIZING = "Initializing '";
    private static final String WHAT_TO_DO = """


        EntityType can no longer be safely initialized early.
        Remove the "EntityType init thread" from io.papermc.paper.PaperBootstrap and delete this test (io.papermc.paper.entity.EntityTypeClassInitTest).
        """;

    @TempDir
    Path dir;

    @Test
    public void initDoesNotTouchServerOrRegistries() throws Exception {
        final Path outputFile = this.dir.resolve("output.txt");
        final Process process = new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Xlog:class+init=info",
            "-cp", System.getProperty("java.class.path"),
            InitEntityType.class.getName()
        )
            .directory(this.dir.toFile())
            .redirectErrorStream(true)
            .redirectOutput(outputFile.toFile())
            .start();
        try {
            assertTrue(process.waitFor(1, TimeUnit.MINUTES), "EntityType init did not finish" + WHAT_TO_DO);
        } finally {
            process.destroyForcibly();
        }

        final List<String> output = Files.readAllLines(outputFile);
        final List<String> initialized = output.stream()
            .map(EntityTypeClassInitTest::initializedClass)
            .filter(Objects::nonNull)
            .toList();
        final List<String> forbidden = initialized.stream().filter(EntityTypeClassInitTest::isForbidden).toList();
        assertTrue(forbidden.isEmpty(), () -> "Initializing EntityType must not initialize server or registry classes, but it initialized "
            + forbidden.size() + ", starting with:\n" + forbidden.stream().limit(10).collect(Collectors.joining("\n")) + WHAT_TO_DO);

        assertEquals(0, process.exitValue(), () -> "EntityType init failed:\n" + output.stream()
            .filter(line -> !line.contains(CLASS_INIT_LOG))
            .collect(Collectors.joining("\n")) + WHAT_TO_DO);

        assertTrue(initialized.contains(EntityType.class.getName()), "EntityType init was not logged" + WHAT_TO_DO);
    }

    private static boolean isForbidden(final String className) {
        return className.startsWith("net.minecraft.")
            || className.startsWith("org.bukkit.craftbukkit.")
            || className.startsWith("io.papermc.paper.registry.")
            || className.equals("org.bukkit.Registry")
            || className.startsWith("org.bukkit.Registry$");
    }

    private static @Nullable String initializedClass(final String line) {
        final int start = line.indexOf(INITIALIZING);
        if (!line.contains(CLASS_INIT_LOG) || start == -1) {
            return null;
        }
        final int nameStart = start + INITIALIZING.length();
        return line.substring(nameStart, line.indexOf('\'', nameStart)).replace('/', '.');
    }

    public static final class InitEntityType {

        public static void main(final String[] args) {
            EntityType.values();
        }
    }
}
