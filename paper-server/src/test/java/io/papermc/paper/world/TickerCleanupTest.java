package io.papermc.paper.world;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

@VanillaFeature
class TickerCleanupTest {

    @Test
    void skipsCleanupUntilATickerIsRemoved() throws ReflectiveOperationException {
        final ServerLevel level = Mockito.mock(ServerLevel.class);
        Mockito.doCallRealMethod().when(level).tickBlockEntities();
        Mockito.when(level.tickRateManager()).thenReturn(new TickRateManager());
        Mockito.when(level.shouldTickBlocksAt(BlockPos.ZERO)).thenReturn(true);
        final List<TickingBlockEntity> tickers = Mockito.spy(new ArrayList<TickingBlockEntity>());
        setList(level, "blockEntityTickers", tickers);
        setList(level, "pendingBlockEntityTickers", new ArrayList<>());

        final TickingBlockEntity first = Mockito.mock(TickingBlockEntity.class);
        final TickingBlockEntity second = Mockito.mock(TickingBlockEntity.class);
        final TickingBlockEntity removed = Mockito.mock(TickingBlockEntity.class);
        Mockito.when(first.getPos()).thenReturn(BlockPos.ZERO);
        Mockito.when(second.getPos()).thenReturn(BlockPos.ZERO);
        Mockito.when(removed.isRemoved()).thenReturn(true);
        tickers.add(first);
        tickers.add(second);

        level.tickBlockEntities();
        Mockito.verify(tickers, Mockito.never()).contains(null);
        Mockito.verify(tickers, Mockito.never()).removeAll(Mockito.anyCollection());
        assertEquals(List.of(first, second), tickers);

        tickers.addAll(List.of(removed, removed));
        level.tickBlockEntities();
        Mockito.verify(tickers).removeAll(Set.of(removed));
        assertEquals(List.of(first, second), tickers);
        Mockito.verify(removed, Mockito.never()).tick();
    }

    private static void setList(final Level level, final String name, final List<TickingBlockEntity> list) throws ReflectiveOperationException {
        final Field field = Level.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(level, list);
    }
}
