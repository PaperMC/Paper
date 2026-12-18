package org.bukkit.craftbukkit;

import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.util.OldEnumHolderable;
import net.kyori.adventure.key.Key;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import org.bukkit.Sound;
import org.jspecify.annotations.Nullable;

public class CraftSound extends OldEnumHolderable<Sound, SoundEvent> implements Sound {

    private static int count = 0;

    public static Sound minecraftToBukkit(SoundEvent minecraft) {
        return CraftRegistry.minecraftToBukkit(minecraft, Registries.SOUND_EVENT);
    }

    public static Sound minecraftHolderToBukkit(Holder<SoundEvent> minecraft) {
        return CraftRegistry.minecraftHolderToBukkit(minecraft, Registries.SOUND_EVENT);
    }

    public static SoundEvent bukkitToMinecraft(Sound bukkit) {
        return CraftRegistry.bukkitToMinecraft(bukkit);
    }

    public static Holder<SoundEvent> bukkitToMinecraftHolder(Sound bukkit) {
        return CraftRegistry.bukkitToMinecraftHolder(bukkit);
    }

    public CraftSound(Holder<SoundEvent> soundEffect) {
        super(soundEffect, count++);
    }

    @Override
    public Key location() {
        return PaperAdventure.asAdventure(this.getHandle().location());
    }

    @Override
    public @Nullable Float getFixedRange() {
        return this.getHandle().fixedRange().orElse(null);
    }
}
