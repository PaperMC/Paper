package org.bukkit.entity;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryElement;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.CowSoundVariantRegistryEntry;
import io.papermc.paper.registry.data.CowVariantRegistryEntry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.KeyPattern;
import org.bukkit.Keyed;
import org.jspecify.annotations.NullMarked;

/**
 * Represents a Cow.
 */
@NullMarked
public interface Cow extends AbstractCow {

    /**
     * Gets the variant of this cow.
     *
     * @return the cow variant
     */
    Variant getVariant();

    /**
     * Sets the variant of this cow.
     *
     * @param variant the cow variant
     */
    void setVariant(Variant variant);

    /**
     * Get the sound variant of this cow.
     *
     * @return cow sound variant
     */
    SoundVariant getSoundVariant();

    /**
     * Set the sound variant of this cow.
     *
     * @param variant cow sound variant
     */
    void setSoundVariant(SoundVariant variant);

    /**
     * Represents the variant of a cow.
     */
    interface Variant extends RegistryElement.Modifiable<Variant, CowVariantRegistryEntry, CowVariantRegistryEntry.Builder>, Keyed {

        // Start generate - CowVariant
        Variant COLD = getVariant("cold");

        Variant TEMPERATE = getVariant("temperate");

        Variant WARM = getVariant("warm");
        // End generate - CowVariant

        private static Variant getVariant(@KeyPattern.Value final String key) {
            return RegistryAccess.registryAccess().getRegistry(RegistryKey.COW_VARIANT).getOrThrow(Key.key(Key.MINECRAFT_NAMESPACE, key));
        }
    }

    /**
     * Represents the sound variant of a cow.
     */
    interface SoundVariant extends RegistryElement.Modifiable<SoundVariant, CowSoundVariantRegistryEntry, CowSoundVariantRegistryEntry.Builder>, Keyed {

        // Start generate - CowSoundVariant
        SoundVariant CLASSIC = getSoundVariant("classic");

        SoundVariant MOODY = getSoundVariant("moody");
        // End generate - CowSoundVariant

        private static SoundVariant getSoundVariant(@KeyPattern.Value final String key) {
            return RegistryAccess.registryAccess().getRegistry(RegistryKey.COW_SOUND_VARIANT).getOrThrow(Key.key(Key.MINECRAFT_NAMESPACE, key));
        }
    }
}
