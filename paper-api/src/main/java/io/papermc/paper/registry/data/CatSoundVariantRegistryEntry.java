package io.papermc.paper.registry.data;

import io.papermc.paper.registry.RegistryBuilder;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.holder.RegistryHolder;
import org.bukkit.Sound;
import org.bukkit.entity.Cat;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.RegistryBuilderProvider.transientHolder;

/**
 * A data-centric version-specific registry entry for the {@link Cat.SoundVariant} type.
 */
@ApiStatus.NonExtendable
public interface CatSoundVariantRegistryEntry {

    /**
     * {@return the sounds played by adult cats of this variant}
     */
    SoundSet adultSounds();

    /**
     * {@return the sounds played by baby cats of this variant}
     */
    SoundSet babySounds();

    /**
     * The set of sounds played by a cat of a specific age.
     */
    @ApiStatus.NonExtendable
    interface SoundSet {

        /**
         * Creates a new sound set based on the passed values.
         *
         * @param ambientSound      the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param strayAmbientSound the stray ambient sound, as returned by {@link #strayAmbientSound()}, or {@code null} for none
         * @param hissSound         the hiss sound, as returned by {@link #hissSound()}, or {@code null} for none
         * @param hurtSound         the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param deathSound        the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param eatSound          the eat sound, as returned by {@link #eatSound()}, or {@code null} for none
         * @param begForFoodSound   the beg for food sound, as returned by {@link #begForFoodSound()}, or {@code null} for none
         * @param purrSound         the purr sound, as returned by {@link #purrSound()}, or {@code null} for none
         * @param purreowSound      the purreow sound, as returned by {@link #purreowSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable TypedKey<Sound> ambientSound,
            final @Nullable TypedKey<Sound> strayAmbientSound,
            final @Nullable TypedKey<Sound> hissSound,
            final @Nullable TypedKey<Sound> hurtSound,
            final @Nullable TypedKey<Sound> deathSound,
            final @Nullable TypedKey<Sound> eatSound,
            final @Nullable TypedKey<Sound> begForFoodSound,
            final @Nullable TypedKey<Sound> purrSound,
            final @Nullable TypedKey<Sound> purreowSound
        ) {
            return of(
                ambientSound == null ? null : transientHolder(ambientSound),
                strayAmbientSound == null ? null : transientHolder(strayAmbientSound),
                hissSound == null ? null : transientHolder(hissSound),
                hurtSound == null ? null : transientHolder(hurtSound),
                deathSound == null ? null : transientHolder(deathSound),
                eatSound == null ? null : transientHolder(eatSound),
                begForFoodSound == null ? null : transientHolder(begForFoodSound),
                purrSound == null ? null : transientHolder(purrSound),
                purreowSound == null ? null : transientHolder(purreowSound)
            );
        }

        /**
         * Creates a new sound set based on the passed values.
         * <p>
         * {@link RegistryHolder} instances can be created with {@link io.papermc.paper.registry.event.RegistryFactory}.
         *
         * @param ambientSound      the ambient sound, as returned by {@link #ambientSound()}, or {@code null} for none
         * @param strayAmbientSound the stray ambient sound, as returned by {@link #strayAmbientSound()}, or {@code null} for none
         * @param hissSound         the hiss sound, as returned by {@link #hissSound()}, or {@code null} for none
         * @param hurtSound         the hurt sound, as returned by {@link #hurtSound()}, or {@code null} for none
         * @param deathSound        the death sound, as returned by {@link #deathSound()}, or {@code null} for none
         * @param eatSound          the eat sound, as returned by {@link #eatSound()}, or {@code null} for none
         * @param begForFoodSound   the beg for food sound, as returned by {@link #begForFoodSound()}, or {@code null} for none
         * @param purrSound         the purr sound, as returned by {@link #purrSound()}, or {@code null} for none
         * @param purreowSound      the purreow sound, as returned by {@link #purreowSound()}, or {@code null} for none
         * @return the created instance
         */
        @Contract(value = "_, _, _, _, _, _, _, _, _ -> new", pure = true)
        static SoundSet of(
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> strayAmbientSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hissSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> begForFoodSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purrSound,
            final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purreowSound
        ) {
            record Impl(
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> strayAmbientSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hissSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> begForFoodSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purrSound,
                @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purreowSound
            ) implements SoundSet {
            }

            return new Impl(ambientSound, strayAmbientSound, hissSound, hurtSound, deathSound, eatSound, begForFoodSound, purrSound, purreowSound);
        }

        /**
         * {@return the sound played randomly while the cat is tamed and idle, unless the purreow sound is played instead, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound();

        /**
         * {@return the sound played randomly while the cat is untamed and idle, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> strayAmbientSound();

        /**
         * {@return the sound played when the cat hisses, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hissSound();

        /**
         * {@return the sound played when the cat is hurt, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound();

        /**
         * {@return the sound played when the cat dies, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound();

        /**
         * {@return the sound played when the cat eats, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> eatSound();

        /**
         * {@return the sound played while the cat is untamed and tempted by food, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> begForFoodSound();

        /**
         * {@return the sound played while the cat is lying down, or instead of the ambient sound while it's tamed and in love, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purrSound();

        /**
         * {@return the sound sometimes played instead of the ambient sound while the cat is tamed and idle, or {@code null} if none}
         */
        @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> purreowSound();
    }

    /**
     * A mutable builder for the {@link CatSoundVariantRegistryEntry} plugins may change in applicable registry events.
     * <p>
     * The following values are required for each builder:
     * <ul>
     *     <li>{@link #adultSounds(SoundSet)}</li>
     *     <li>{@link #babySounds(SoundSet)}</li>
     * </ul>
     */
    @ApiStatus.NonExtendable
    interface Builder extends CatSoundVariantRegistryEntry, RegistryBuilder<Cat.SoundVariant> {

        /**
         * Sets the sounds played by adult cats of this variant.
         *
         * @param adultSounds the sound set
         * @return this builder instance
         * @see CatSoundVariantRegistryEntry#adultSounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder adultSounds(SoundSet adultSounds);

        /**
         * Sets the sounds played by baby cats of this variant.
         *
         * @param babySounds the sound set
         * @return this builder instance
         * @see CatSoundVariantRegistryEntry#babySounds()
         */
        @Contract(value = "_ -> this", mutates = "this")
        Builder babySounds(SoundSet babySounds);
    }
}
