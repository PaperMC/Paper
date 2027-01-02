package io.papermc.paper.world.migration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Normal
public class WorldFolderMigrationTest {

    @Test
    public void testMissingDimensionFolder(final @TempDir Path dir) {
        assertFalse(WorldFolderMigration.hasDimensionContent(dir.resolve("the_nether")), "a missing folder has no content");
    }

    @Test
    public void testLeftoverFiles(final @TempDir Path dir) throws IOException {
        assertFalse(WorldFolderMigration.hasDimensionContent(dir), "an empty folder has no content");

        Files.createFile(dir.resolve(WorldMigrationSupport.PAPER_WORLD_CONFIG));
        Files.createFile(dir.resolve(WorldMigrationSupport.LEGACY_UID_FILE_NAME));
        assertFalse(WorldFolderMigration.hasDimensionContent(dir), "leftover files are not world data");
    }

    @ParameterizedTest
    @ValueSource(strings = {"data", "region", "entities", "poi"})
    public void testWorldData(final String directory, final @TempDir Path dir) throws IOException {
        Files.createFile(dir.resolve(WorldMigrationSupport.PAPER_WORLD_CONFIG));
        Files.createDirectory(dir.resolve(directory));
        assertTrue(WorldFolderMigration.hasDimensionContent(dir), () -> directory + " folder is world data");
    }
}
