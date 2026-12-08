package org.bukkit.craftbukkit.legacy;

import java.util.Objects;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;
import org.bukkit.craftbukkit.legacy.reroute.NotInBukkit;
import org.bukkit.craftbukkit.legacy.reroute.RequirePluginVersion;
import org.bukkit.event.entity.EntityCombustEvent;

public class MethodRerouting {

    @NotInBukkit
    public static int getDuration(EntityCombustEvent event) {
        return (int) event.getDuration();
    }

    @RequirePluginVersion(maxInclusive = "26.3")
    public static Sound getBreakSound(SoundGroup group) {
        return Objects.requireNonNullElse(group.getBreakSound(), Sound.BLOCK_STONE_BREAK);
    }

    @RequirePluginVersion(maxInclusive = "26.3")
    public static Sound getStepSound(SoundGroup group) {
        return Objects.requireNonNullElse(group.getStepSound(), Sound.BLOCK_STONE_STEP);
    }

    @RequirePluginVersion(maxInclusive = "26.3")
    public static Sound getPlaceSound(SoundGroup group) {
        return Objects.requireNonNullElse(group.getPlaceSound(), Sound.BLOCK_STONE_PLACE);
    }

    @RequirePluginVersion(maxInclusive = "26.3")
    public static Sound getHitSound(SoundGroup group) {
        return Objects.requireNonNullElse(group.getHitSound(), Sound.BLOCK_STONE_HIT);
    }

    @RequirePluginVersion(maxInclusive = "26.3")
    public static Sound getFallSound(SoundGroup group) {
        return Objects.requireNonNullElse(group.getFallSound(), Sound.BLOCK_STONE_FALL);
    }
}
