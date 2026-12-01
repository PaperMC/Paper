package org.bukkit.craftbukkit;

import java.util.HashMap;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public class CraftSoundGroup implements SoundGroup {

    private final net.minecraft.world.level.block.sounds.BlockSoundSet handle;
    private static final HashMap<net.minecraft.world.level.block.sounds.BlockSoundSet, CraftSoundGroup> SOUND_GROUPS = new HashMap<>();

    public static SoundGroup getSoundGroup(net.minecraft.world.level.block.sounds.BlockSoundSet soundEffectType) {
        return CraftSoundGroup.SOUND_GROUPS.computeIfAbsent(soundEffectType, CraftSoundGroup::new);
    }

    private CraftSoundGroup(net.minecraft.world.level.block.sounds.BlockSoundSet soundEffectType) {
        this.handle = soundEffectType;
    }

    public net.minecraft.world.level.block.sounds.BlockSoundSet getHandle() {
        return this.handle;
    }

    @Override
    public float getVolume() {
        return this.getHandle().volume();
    }

    @Override
    public float getPitch() {
        return this.getHandle().pitch();
    }

    @Override
    public @Nullable Sound getBreakSound() {
        return this.getHandle().breakSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getStepSound() {
        return this.getHandle().stepSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getPlaceSound() {
        return this.getHandle().placeSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getHitSound() {
        return this.getHandle().hitSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getFallSound() {
        return this.getHandle().fallSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }
}
