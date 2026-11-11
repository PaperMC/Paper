package io.papermc.paper.registry.data;

import io.papermc.paper.registry.PaperRegistries;
import io.papermc.paper.registry.PaperRegistryBuilder;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.util.Conversions;
import io.papermc.paper.registry.holder.PaperRegistryHolders;
import io.papermc.paper.registry.holder.RegistryHolder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.cow.CowSoundVariant;
import org.bukkit.Sound;
import org.bukkit.entity.Cow;
import org.jspecify.annotations.Nullable;

public class PaperCowSoundVariantRegistryEntry implements CowSoundVariantRegistryEntry {

    protected final Conversions conversions;
    protected Optional<Holder<SoundEvent>> ambientSound = Optional.empty();
    protected Optional<Holder<SoundEvent>> hurtSound = Optional.empty();
    protected Optional<Holder<SoundEvent>> deathSound = Optional.empty();
    protected Optional<Holder<SoundEvent>> stepSound = Optional.empty();

    public PaperCowSoundVariantRegistryEntry(final Conversions conversions, final @Nullable CowSoundVariant internal) {
        this.conversions = conversions;
        if (internal == null) {
            return;
        }

        this.ambientSound = internal.ambientSound();
        this.hurtSound = internal.hurtSound();
        this.deathSound = internal.deathSound();
        this.stepSound = internal.stepSound();
    }

    private @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> toApi(final Optional<Holder<SoundEvent>> sound) {
        return sound.<RegistryHolder<Sound, SoundEventRegistryEntry>>map(s -> PaperRegistryHolders.create(RegistryKey.SOUND_EVENT, s, this.conversions)).orElse(null);
    }

    @Override
    public @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound() {
        return this.toApi(this.ambientSound);
    }

    @Override
    public @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound() {
        return this.toApi(this.hurtSound);
    }

    @Override
    public @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound() {
        return this.toApi(this.deathSound);
    }

    @Override
    public @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound() {
        return this.toApi(this.stepSound);
    }

    public static final class PaperBuilder extends PaperCowSoundVariantRegistryEntry implements CowSoundVariantRegistryEntry.Builder, PaperRegistryBuilder<CowSoundVariant, Cow.SoundVariant> {

        public PaperBuilder(final Conversions conversions, final @Nullable CowSoundVariant internal) {
            super(conversions, internal);
        }

        @Override
        public Builder ambientSound(final @Nullable TypedKey<Sound> ambientSound) {
            this.ambientSound = Optional.ofNullable(ambientSound).<Holder<SoundEvent>>map(key -> this.conversions.getReferenceHolder(PaperRegistries.toNms(key)));
            return this;
        }

        @Override
        public Builder ambientSound(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> ambientSound) {
            this.ambientSound = Optional.ofNullable(ambientSound).<Holder<SoundEvent>>map(sound -> PaperRegistryHolders.convert(sound, this.conversions));
            return this;
        }

        @Override
        public Builder hurtSound(final @Nullable TypedKey<Sound> hurtSound) {
            this.hurtSound = Optional.ofNullable(hurtSound).<Holder<SoundEvent>>map(key -> this.conversions.getReferenceHolder(PaperRegistries.toNms(key)));
            return this;
        }

        @Override
        public Builder hurtSound(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> hurtSound) {
            this.hurtSound = Optional.ofNullable(hurtSound).<Holder<SoundEvent>>map(sound -> PaperRegistryHolders.convert(sound, this.conversions));
            return this;
        }

        @Override
        public Builder deathSound(final @Nullable TypedKey<Sound> deathSound) {
            this.deathSound = Optional.ofNullable(deathSound).<Holder<SoundEvent>>map(key -> this.conversions.getReferenceHolder(PaperRegistries.toNms(key)));
            return this;
        }

        @Override
        public Builder deathSound(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> deathSound) {
            this.deathSound = Optional.ofNullable(deathSound).<Holder<SoundEvent>>map(sound -> PaperRegistryHolders.convert(sound, this.conversions));
            return this;
        }

        @Override
        public Builder stepSound(final @Nullable TypedKey<Sound> stepSound) {
            this.stepSound = Optional.ofNullable(stepSound).<Holder<SoundEvent>>map(key -> this.conversions.getReferenceHolder(PaperRegistries.toNms(key)));
            return this;
        }

        @Override
        public Builder stepSound(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> stepSound) {
            this.stepSound = Optional.ofNullable(stepSound).<Holder<SoundEvent>>map(sound -> PaperRegistryHolders.convert(sound, this.conversions));
            return this;
        }

        @Override
        public CowSoundVariant build() {
            return new CowSoundVariant(
                this.ambientSound,
                this.hurtSound,
                this.deathSound,
                this.stepSound
            );
        }
    }
}
