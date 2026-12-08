package org.bukkit.util;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BlockVectorTest {

    @Test
    public void equalsUsesFloor() {
        BlockVector negative = new BlockVector(-0.5, -0.5, -0.5);
        BlockVector positive = new BlockVector(0.5, 0.5, 0.5);

        // sanity check: the block coordinates floor the components
        assertEquals(-1, negative.getBlockX());
        assertEquals(0, positive.getBlockX());

        assertEquals(new BlockVector(-1, -1, -1), negative, "fractional components must be floored");
        assertNotEquals(negative, positive, "vectors in different blocks must not be equal");
    }

    @Test
    public void hashCodeUsesFloor() {
        // the hash function is documented to floor the components
        assertEquals(new BlockVector(-1, 0, 0).hashCode(), new BlockVector(-0.5, 0, 0).hashCode());
        assertEquals(new BlockVector(0, -1, 0).hashCode(), new BlockVector(0, -0.5, 0).hashCode());
        assertEquals(new BlockVector(0, 0, -1).hashCode(), new BlockVector(0, 0, -0.5).hashCode());
    }

    @Test
    public void hashSetUsesBlockIdentity() {
        Set<BlockVector> set = new HashSet<>();
        set.add(new BlockVector(-0.5, 0, 0));

        assertTrue(set.contains(new BlockVector(-1.0, 0, 0)), "same block must be found");
        assertFalse(set.contains(new BlockVector(0.5, 0, 0)), "different block must not be found");
    }
}
