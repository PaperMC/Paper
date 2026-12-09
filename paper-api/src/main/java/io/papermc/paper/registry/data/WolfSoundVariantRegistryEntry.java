package io.papermc.paper.registry.data;

import io.papermc.paper.registry.RegistryBuilder;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.holder.RegistryHolder;
import org.bukkit.Sound;
import org.bukkit.entity.Wolf;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.RegistryBuilderProvider.transientHolder;

/**
 * A data-centric version-specific registry entry for the {@link Wolf.SoundVariant} type.
 */
@ApiStatus.NonExtendable
public interface WolfSoundVariantRegistryEntry {

    /**
     * {@return the sounds played by adult wolves of this variant}
     */
    SoundSet adultSounds();

    /**
     * {@return the sounds played by baby wolves of this variant}
     */
    SoundSet babySounds();

    /**
     * The set of sounds played by a wolf of a specific age.
     */
    @ApiStatus.NonExtendable
    interface SoundSet {

        /**
         * Creates a new sound set based on the passed values.
         *
         * @param ambientSound the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param deathSound   the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param growlSound   the growl sound, as returned by {@link #growlSound()}, or {@code null} for none
         * @param hurtSound    the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param pantSound    the pant sound, as returned by {@link #pantSound()}, or {@code null} for none
         * @param whineSound   the whine sound, as returned by {@link #whineSound()}, or {@code null} for none
         * @param stepSound    the step sound, as returned by {@link #stepSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable TypedKey<Sound> ambientSound,
            final @Nullable TypedKey<Sound> deathSound,
            final @Nullable TypedKey<Sound> growlSound,
            final @Nullable TypedKey<Sound> hurtSound,
            final @Nullable TypedKey<Sound> pantSound,
            final @Nullable TypedKey<Sound> whineSound,
            final @Nullable TypedKey<Sound> stepSound
        ) {
            return of(
                ambientSound == null ? null : transientHolder(ambientSound),
                deathSound == null ? null : transientHolder(deathSound),
                growlSound == null ? null : transientHolder(growlSound),
                hurtSound == null ? null : transientHolder(hurtSound),
                pantSound == null ? null : transientHolder(pantSound),
                whineSound == null ? null : transientHolder(whineSound),
                stepSound == null ? null : transientHolder(stepSound)
            );
        }

        /**
         * Creates a new sound set based on the passed values.
         * <p>
         * {@link RegistryHolder} instances can be created with {@link io.papermc.paper.registry.event.RegistryFactory}.
         *
         * @param ambientSound the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param deathSound   the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param growlSound   the growl sound, as returned by {@link #growlSound()}, or {@code null} for none
         * @param hurtSound    the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param pantSound    the pant sound, as returned by {@link #pantSound()}, or {@code null} for none
         * @param whineSound   the whine sound, as returned by {@link #whineSound()}, or {@code null} for none
         * @param stepSound    the step sound, as returned by {@link #stepSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> growlSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> pantSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> whineSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound
        ) {
            record Impl(
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> growlSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> pantSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> whineSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound
            ) implements SoundSet {
            }

            return new Impl(ambientSound, deathSound, growlSound, hurtSound, pantSound, whineSound, stepSound);
        }

        /**
         * {@return the sound played randomly while the wolf is idle, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound();

        /**
         * {@return the sound played when the wolf dies, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound();

        /**
         * {@return the sound played instead of the ambient sound while the wolf is angry, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> growlSound();

        /**
         * {@return the sound played when the wolf is hurt, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound();

        /**
         * {@return the sound played randomly while the wolf is idle, unless the whine sound is played instead, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> pantSound();

        /**
         * {@return the sound played randomly while the wolf is idle, tamed and not at full health, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> whineSound();

        /**
         * {@return the sound played when the wolf walks, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound();
    }

    /**
     * A mutable builder for the {@link WolfSoundVariantRegistryEntry} plugins may change in applicable registry events.
     * <p>
     * The following values are required for each builder:
     * <ul>
     *     <li>{@link #adultSounds(SoundSet)}</li>
     *     <li>{@link #babySounds(SoundSet)}</li>
     * </ul>
     */
    @ApiStatus.NonExtendable
    interface Builder extends WolfSoundVariantRegistryEntry, RegistryBuilder<Wolf.SoundVariant> {

        /**
         * Sets the sounds played by adult wolves of this variant.
         *
         * @param adultSounds the sound set
         * @return this builder instance
         * @see WolfSoundVariantRegistryEntry#adultSounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder adultSounds(SoundSet adultSounds);

        /**
         * Sets the sounds played by baby wolves of this variant.
         *
         * @param babySounds the sound set
         * @return this builder instance
         * @see WolfSoundVariantRegistryEntry#babySounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder babySounds(SoundSet babySounds);
    }
}
