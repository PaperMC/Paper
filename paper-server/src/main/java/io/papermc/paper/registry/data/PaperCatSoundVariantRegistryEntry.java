package io.papermc.paper.registry.data;

import io.papermc.paper.registry.PaperRegistryBuilder;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.util.Conversions;
import io.papermc.paper.registry.holder.PaperRegistryHolders;
import io.papermc.paper.registry.holder.RegistryHolder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.feline.CatSoundVariant;
import org.bukkit.Sound;
import org.bukkit.entity.Cat;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.util.Checks.asArgument;
import static io.papermc.paper.registry.data.util.Checks.asConfigured;

public class PaperCatSoundVariantRegistryEntry implements CatSoundVariantRegistryEntry {

    protected final Conversions conversions;
    protected CatSoundVariant.@Nullable CatSoundSet adultSounds;
    protected CatSoundVariant.@Nullable CatSoundSet babySounds;

    public PaperCatSoundVariantRegistryEntry(final Conversions conversions, final @Nullable CatSoundVariant internal) {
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

    private SoundSet toApi(final CatSoundVariant.CatSoundSet soundSet) {
        return SoundSet.of(
            this.toApi(soundSet.ambientSound()),
            this.toApi(soundSet.strayAmbientSound()),
            this.toApi(soundSet.hissSound()),
            this.toApi(soundSet.hurtSound()),
            this.toApi(soundSet.deathSound()),
            this.toApi(soundSet.eatSound()),
            this.toApi(soundSet.begForFoodSound()),
            this.toApi(soundSet.purrSound()),
            this.toApi(soundSet.purreowSound())
        );
    }

    private @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> toApi(final Optional<Holder<SoundEvent>> sound) {
        return sound.<RegistryHolder<Sound, SoundEventRegistryEntry>>map(s -> PaperRegistryHolders.create(RegistryKey.SOUND_EVENT, s, this.conversions)).orElse(null);
    }

    public static final class PaperBuilder extends PaperCatSoundVariantRegistryEntry implements CatSoundVariantRegistryEntry.Builder, PaperRegistryBuilder<CatSoundVariant, Cat.SoundVariant> {

        public PaperBuilder(final Conversions conversions, final @Nullable CatSoundVariant internal) {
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

        private CatSoundVariant.CatSoundSet toVanilla(final SoundSet soundSet) {
            return new CatSoundVariant.CatSoundSet(
                this.toVanilla(soundSet.ambientSound()),
                this.toVanilla(soundSet.strayAmbientSound()),
                this.toVanilla(soundSet.hissSound()),
                this.toVanilla(soundSet.hurtSound()),
                this.toVanilla(soundSet.deathSound()),
                this.toVanilla(soundSet.eatSound()),
                this.toVanilla(soundSet.begForFoodSound()),
                this.toVanilla(soundSet.purrSound()),
                this.toVanilla(soundSet.purreowSound())
            );
        }

        private Optional<Holder<SoundEvent>> toVanilla(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> sound) {
            return Optional.ofNullable(sound).<Holder<SoundEvent>>map(s -> PaperRegistryHolders.convert(s, this.conversions));
        }

        @Override
        public CatSoundVariant build() {
            return new CatSoundVariant(
                asConfigured(this.adultSounds, "adultSounds"),
                asConfigured(this.babySounds, "babySounds")
            );
        }
    }
}
