package io.papermc.paper.registry.data;

import io.papermc.paper.registry.RegistryBuilder;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.holder.RegistryHolder;
import org.bukkit.Sound;
import org.bukkit.entity.Chicken;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.RegistryBuilderProvider.transientHolder;

/**
 * A data-centric version-specific registry entry for the {@link Chicken.SoundVariant} type.
 */
@ApiStatus.NonExtendable
public interface ChickenSoundVariantRegistryEntry {

    /**
     * {@return the sounds played by adult chickens of this variant}
     */
    SoundSet adultSounds();

    /**
     * {@return the sounds played by baby chickens of this variant}
     */
    SoundSet babySounds();

    /**
     * The set of sounds played by a chicken of a specific age.
     */
    @ApiStatus.NonExtendable
    interface SoundSet {

        /**
         * Creates a new sound set based on the passed values.
         *
         * @param ambientSound the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param hurtSound    the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param deathSound   the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param stepSound    the step sound, as returned by {@link #stepSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable TypedKey<Sound> ambientSound,
            final @Nullable TypedKey<Sound> hurtSound,
            final @Nullable TypedKey<Sound> deathSound,
            final @Nullable TypedKey<Sound> stepSound
        ) {
            return of(
                ambientSound == null ? null : transientHolder(ambientSound),
                hurtSound == null ? null : transientHolder(hurtSound),
                deathSound == null ? null : transientHolder(deathSound),
                stepSound == null ? null : transientHolder(stepSound)
            );
        }

        /**
         * Creates a new sound set based on the passed values.
         * <p>
         * {@link RegistryHolder} instances can be created with {@link io.papermc.paper.registry.event.RegistryFactory}.
         *
         * @param ambientSound the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param hurtSound    the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param deathSound   the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param stepSound    the step sound, as returned by {@link #stepSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound
        ) {
            record Impl(
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound
            ) implements SoundSet {
            }

            return new Impl(ambientSound, hurtSound, deathSound, stepSound);
        }

        /**
         * {@return the sound played randomly while the chicken is idle, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound();

        /**
         * {@return the sound played when the chicken is hurt, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound();

        /**
         * {@return the sound played when the chicken dies, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound();

        /**
         * {@return the sound played when the chicken walks, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound();
    }

    /**
     * A mutable builder for the {@link ChickenSoundVariantRegistryEntry} plugins may change in applicable registry events.
     * <p>
     * The following values are required for each builder:
     * <ul>
     *     <li>{@link #adultSounds(SoundSet)}</li>
     *     <li>{@link #babySounds(SoundSet)}</li>
     * </ul>
     */
    @ApiStatus.NonExtendable
    interface Builder extends ChickenSoundVariantRegistryEntry, RegistryBuilder<Chicken.SoundVariant> {

        /**
         * Sets the sounds played by adult chickens of this variant.
         *
         * @param adultSounds the sound set
         * @return this builder instance
         * @see ChickenSoundVariantRegistryEntry#adultSounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder adultSounds(SoundSet adultSounds);

        /**
         * Sets the sounds played by baby chickens of this variant.
         *
         * @param babySounds the sound set
         * @return this builder instance
         * @see ChickenSoundVariantRegistryEntry#babySounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder babySounds(SoundSet babySounds);
    }
}
