package io.papermc.paper.registry.data;

import io.papermc.paper.registry.RegistryBuilder;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.holder.RegistryHolder;
import org.bukkit.Sound;
import org.bukkit.entity.Pig;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.RegistryBuilderProvider.transientHolder;

/**
 * A data-centric version-specific registry entry for the {@link Pig.SoundVariant} type.
 */
@ApiStatus.NonExtendable
public interface PigSoundVariantRegistryEntry {

    /**
     * {@return the sounds played by adult pigs of this variant}
     */
    SoundSet adultSounds();

    /**
     * {@return the sounds played by baby pigs of this variant}
     */
    SoundSet babySounds();

    /**
     * The set of sounds played by a pig of a specific age.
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
         * @param eatSound     the eat sound, as returned by {@link #eatSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable TypedKey<Sound> ambientSound,
            final @Nullable TypedKey<Sound> hurtSound,
            final @Nullable TypedKey<Sound> deathSound,
            final @Nullable TypedKey<Sound> stepSound,
            final @Nullable TypedKey<Sound> eatSound
        ) {
            return of(
                ambientSound == null ? null : transientHolder(ambientSound),
                hurtSound == null ? null : transientHolder(hurtSound),
                deathSound == null ? null : transientHolder(deathSound),
                stepSound == null ? null : transientHolder(stepSound),
                eatSound == null ? null : transientHolder(eatSound)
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
         * @param eatSound     the eat sound, as returned by {@link #eatSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound
        ) {
            record Impl(
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound
            ) implements SoundSet {
            }

            return new Impl(ambientSound, hurtSound, deathSound, stepSound, eatSound);
        }

        /**
         * {@return the sound played randomly while the pig is idle, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound();

        /**
         * {@return the sound played when the pig is hurt, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound();

        /**
         * {@return the sound played when the pig dies, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound();

        /**
         * {@return the sound played when the pig walks, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound();

        /**
         * {@return the sound played when the pig eats, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound();
    }

    /**
     * A mutable builder for the {@link PigSoundVariantRegistryEntry} plugins may change in applicable registry events.
     * <p>
     * The following values are required for each builder:
     * <ul>
     *     <li>{@link #adultSounds(SoundSet)}</li>
     *     <li>{@link #babySounds(SoundSet)}</li>
     * </ul>
     */
    @ApiStatus.NonExtendable
    interface Builder extends PigSoundVariantRegistryEntry, RegistryBuilder<Pig.SoundVariant> {

        /**
         * Sets the sounds played by adult pigs of this variant.
         *
         * @param adultSounds the sound set
         * @return this builder instance
         * @see PigSoundVariantRegistryEntry#adultSounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder adultSounds(SoundSet adultSounds);

        /**
         * Sets the sounds played by baby pigs of this variant.
         *
         * @param babySounds the sound set
         * @return this builder instance
         * @see PigSoundVariantRegistryEntry#babySounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder babySounds(SoundSet babySounds);
    }
}
