package org.bukkit.craftbukkit.util;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import org.bukkit.RegionAccessor;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.generator.CraftLimitedRegion;
import org.bukkit.support.environment.VanillaFeature;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.util.EntityTransformer;
import org.junit.jupiter.api.Test;

@VanillaFeature
public class CraftStructureTransformerTest {

    private static final ChunkPos CENTER = new ChunkPos(0, 0);

    private static Entity mockEntity() {
        return mock(Entity.class);
    }

    private static EntityTransformer recordingTransformer(final AtomicReference<RegionAccessor> transformedRegion) {
        return (region, x, y, z, entity, allowedToSpawn) -> {
            transformedRegion.set(region);
            return allowedToSpawn;
        };
    }

    @Test
    public void serverLevelUsesWorld() {
        final WorldGenLevel level = mock(WorldGenLevel.class);
        final ServerLevel serverLevel = mock(ServerLevel.class);
        final CraftWorld world = mock(CraftWorld.class);
        when(level.getLevel()).thenReturn(serverLevel);
        when(serverLevel.getWorld()).thenReturn(world);

        final AtomicReference<RegionAccessor> transformedRegion = new AtomicReference<>();
        final CraftStructureTransformer structureTransformer = new CraftStructureTransformer(level, CENTER, List.of(), List.of(recordingTransformer(transformedRegion)));
        structureTransformer.transformEntity(mockEntity());

        assertSame(world, transformedRegion.get());
        structureTransformer.discard();
    }

    @Test
    public void worldGenRegionUsesLimitedRegion() {
        final WorldGenRegion level = mock(WorldGenRegion.class);
        final ServerLevel serverLevel = mock(ServerLevel.class);
        final CraftWorld world = mock(CraftWorld.class);
        when(level.getMinecraftWorld()).thenReturn(serverLevel);
        when(serverLevel.getWorld()).thenReturn(world);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);

        final AtomicReference<RegionAccessor> transformedRegion = new AtomicReference<>();
        final CraftStructureTransformer structureTransformer = new CraftStructureTransformer(level, CENTER, List.of(), List.of(recordingTransformer(transformedRegion)));
        structureTransformer.transformEntity(mockEntity());

        assertInstanceOf(LimitedRegion.class, transformedRegion.get());
        assertInstanceOf(CraftLimitedRegion.class, transformedRegion.get());
        structureTransformer.discard();
    }
}
