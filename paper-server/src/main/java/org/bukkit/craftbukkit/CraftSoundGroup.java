package org.bukkit.craftbukkit;

import net.minecraft.world.level.block.sounds.BlockSoundSet;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record CraftSoundGroup(BlockSoundSet set) implements SoundGroup {

    @Override
    public float getVolume() {
        return this.set().volume();
    }

    @Override
    public float getPitch() {
        return this.set().pitch();
    }

    @Override
    public @Nullable Sound getBreakSound() {
        return this.set().breakSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getStepSound() {
        return this.set().stepSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getPlaceSound() {
        return this.set().placeSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getHitSound() {
        return this.set().hitSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    @Override
    public @Nullable Sound getFallSound() {
        return this.set().fallSound().map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }
}
