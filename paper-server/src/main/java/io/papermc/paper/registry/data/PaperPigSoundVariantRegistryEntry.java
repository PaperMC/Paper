package io.papermc.paper.registry.data;

import io.papermc.paper.registry.PaperRegistryBuilder;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.util.Conversions;
import io.papermc.paper.registry.holder.PaperRegistryHolders;
import io.papermc.paper.registry.holder.RegistryHolder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.pig.PigSoundVariant;
import org.bukkit.Sound;
import org.bukkit.entity.Pig;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.util.Checks.asArgument;
import static io.papermc.paper.registry.data.util.Checks.asConfigured;

public class PaperPigSoundVariantRegistryEntry implements PigSoundVariantRegistryEntry {

    protected final Conversions conversions;
    protected PigSoundVariant.@Nullable PigSoundSet adultSounds;
    protected PigSoundVariant.@Nullable PigSoundSet babySounds;

    public PaperPigSoundVariantRegistryEntry(final Conversions conversions, final @Nullable PigSoundVariant internal) {
        this.conversions = conversions;
        if (internal == null) {
            return;
        }

        this.adultSounds = internal.adultSounds();
        this.babySounds = internal.babySounds();
    }

    @Override
    public SoundSet adultSounds() {
        return this.toApi(asConfigured(this.adultSounds, "adultSounds"));
    }

    @Override
    public SoundSet babySounds() {
        return this.toApi(asConfigured(this.babySounds, "babySounds"));
    }

    private SoundSet toApi(final PigSoundVariant.PigSoundSet soundSet) {
        return SoundSet.of(
            this.toApi(soundSet.ambientSound()),
            this.toApi(soundSet.hurtSound()),
            this.toApi(soundSet.deathSound()),
            this.toApi(soundSet.stepSound()),
            this.toApi(soundSet.eatSound())
        );
    }

    private @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> toApi(final Optional<Holder<SoundEvent>> sound) {
        return sound.<RegistryHolder<Sound, SoundEventRegistryEntry>>map(s -> PaperRegistryHolders.create(RegistryKey.SOUND_EVENT, s, this.conversions)).orElse(null);
    }

    public static final class PaperBuilder extends PaperPigSoundVariantRegistryEntry implements PigSoundVariantRegistryEntry.Builder, PaperRegistryBuilder<PigSoundVariant, Pig.SoundVariant> {

        public PaperBuilder(final Conversions conversions, final @Nullable PigSoundVariant internal) {
            super(conversions, internal);
        }

        @Override
        public Builder adultSounds(final SoundSet adultSounds) {
            this.adultSounds = this.toVanilla(asArgument(adultSounds, "adultSounds"));
            return this;
        }

        @Override
        public Builder babySounds(final SoundSet babySounds) {
            this.babySounds = this.toVanilla(asArgument(babySounds, "babySounds"));
            return this;
        }

        private PigSoundVariant.PigSoundSet toVanilla(final SoundSet soundSet) {
            return new PigSoundVariant.PigSoundSet(
                this.toVanilla(soundSet.ambientSound()),
                this.toVanilla(soundSet.hurtSound()),
                this.toVanilla(soundSet.deathSound()),
                this.toVanilla(soundSet.stepSound()),
                this.toVanilla(soundSet.eatSound())
            );
        }

        private Optional<Holder<SoundEvent>> toVanilla(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> sound) {
            return Optional.ofNullable(sound).<Holder<SoundEvent>>map(s -> PaperRegistryHolders.convert(s, this.conversions));
        }

        @Override
        public PigSoundVariant build() {
            return new PigSoundVariant(
                asConfigured(this.adultSounds, "adultSounds"),
                asConfigured(this.babySounds, "babySounds")
            );
        }
    }
}
