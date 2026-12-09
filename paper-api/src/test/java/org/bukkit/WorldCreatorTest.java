package org.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.papermc.paper.math.Position;
import org.junit.jupiter.api.Test;

public class WorldCreatorTest {

    private static WorldCreator creator(final String key) {
        return WorldCreator.ofKey(NamespacedKey.minecraft(key));
    }

    @Test
    public void copyFromCreatorCopiesForcedSpawn() {
        final Position position = Position.block(12, 64, -3);
        final WorldCreator source = creator("source")
            .forcedSpawnPosition(position, 45.5F, -12.25F);

        final WorldCreator copy = creator("copy").copy(source);

        assertEquals(position, copy.forcedSpawnPosition());
        assertEquals(Float.valueOf(45.5F), copy.forcedSpawnYaw());
        assertEquals(Float.valueOf(-12.25F), copy.forcedSpawnPitch());
    }

    @Test
    public void copyFromCreatorClearsForcedSpawnWhenAbsent() {
        final WorldCreator copy = creator("copy")
            .forcedSpawnPosition(Position.fine(1.5, 2.5, 3.5), 90.0F, 45.0F);

        copy.copy(creator("source"));

        assertNull(copy.forcedSpawnPosition());
        assertNull(copy.forcedSpawnYaw());
        assertNull(copy.forcedSpawnPitch());
    }
}
