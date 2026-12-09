package org.bukkit.entity;

import io.papermc.paper.world.damagesource.CombatEntry;
import io.papermc.paper.world.damagesource.CombatTracker;
import java.util.List;
import org.bukkit.damage.DamageSource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

public class LivingEntityTest {

    @Test
    public void testGetLastDamageSource() {
        final LivingEntity entity = Mockito.mock(LivingEntity.class, Mockito.CALLS_REAL_METHODS);
        final CombatTracker combatTracker = Mockito.mock(CombatTracker.class);
        Mockito.when(entity.getCombatTracker()).thenReturn(combatTracker);

        Mockito.when(combatTracker.getCombatEntries()).thenReturn(List.of());
        Assertions.assertNull(entity.getLastDamageSource(), "Expected no damage source without combat entries");

        final CombatEntry firstEntry = Mockito.mock(CombatEntry.class);
        final DamageSource firstSource = Mockito.mock(DamageSource.class);
        Mockito.when(firstEntry.getDamageSource()).thenReturn(firstSource);

        final CombatEntry lastEntry = Mockito.mock(CombatEntry.class);
        final DamageSource lastSource = Mockito.mock(DamageSource.class);
        Mockito.when(lastEntry.getDamageSource()).thenReturn(lastSource);

        Mockito.when(combatTracker.getCombatEntries()).thenReturn(List.of(firstEntry, lastEntry));
        Assertions.assertSame(lastSource, entity.getLastDamageSource(), "Expected the most recent combat entry damage source");
    }
}
