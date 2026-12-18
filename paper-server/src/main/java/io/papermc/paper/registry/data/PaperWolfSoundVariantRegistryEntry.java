package io.papermc.paper.registry.data;

import io.papermc.paper.registry.PaperRegistryBuilder;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.util.Conversions;
import io.papermc.paper.registry.holder.PaperRegistryHolders;
import io.papermc.paper.registry.holder.RegistryHolder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import org.bukkit.Sound;
import org.bukkit.entity.Wolf;
import org.jspecify.annotations.Nullable;

import static io.papermc.paper.registry.data.util.Checks.asArgument;
import static io.papermc.paper.registry.data.util.Checks.asConfigured;

public class PaperWolfSoundVariantRegistryEntry implements WolfSoundVariantRegistryEntry {

    protected final Conversions conversions;
    protected WolfSoundVariant.@Nullable WolfSoundSet adultSounds;
    protected WolfSoundVariant.@Nullable WolfSoundSet babySounds;

    public PaperWolfSoundVariantRegistryEntry(final Conversions conversions, final @Nullable WolfSoundVariant internal) {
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

    private SoundSet toApi(final WolfSoundVariant.WolfSoundSet soundSet) {
        return SoundSet.of(
            this.toApi(soundSet.ambientSound()),
            this.toApi(soundSet.deathSound()),
            this.toApi(soundSet.growlSound()),
            this.toApi(soundSet.hurtSound()),
            this.toApi(soundSet.pantSound()),
            this.toApi(soundSet.whineSound()),
            this.toApi(soundSet.stepSound())
        );
    }

    private @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> toApi(final Optional<Holder<SoundEvent>> sound) {
        return sound.<RegistryHolder<Sound, SoundEventRegistryEntry>>map(s -> PaperRegistryHolders.create(RegistryKey.SOUND_EVENT, s, this.conversions)).orElse(null);
    }

    public static final class PaperBuilder extends PaperWolfSoundVariantRegistryEntry implements WolfSoundVariantRegistryEntry.Builder, PaperRegistryBuilder<WolfSoundVariant, Wolf.SoundVariant> {

        public PaperBuilder(final Conversions conversions, final @Nullable WolfSoundVariant internal) {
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

        private WolfSoundVariant.WolfSoundSet toVanilla(final SoundSet soundSet) {
            return new WolfSoundVariant.WolfSoundSet(
                this.toVanilla(soundSet.ambientSound()),
                this.toVanilla(soundSet.deathSound()),
                this.toVanilla(soundSet.growlSound()),
                this.toVanilla(soundSet.hurtSound()),
                this.toVanilla(soundSet.pantSound()),
                this.toVanilla(soundSet.whineSound()),
                this.toVanilla(soundSet.stepSound())
            );
        }

        private Optional<Holder<SoundEvent>> toVanilla(final @Nullable RegistryHolder<Sound, SoundEventRegistryEntry> sound) {
            return Optional.ofNullable(sound).<Holder<SoundEvent>>map(s -> PaperRegistryHolders.convert(s, this.conversions));
        }

        @Override
        public WolfSoundVariant build() {
            return new WolfSoundVariant(
                asConfigured(this.adultSounds, "adultSounds"),
                asConfigured(this.babySounds, "babySounds")
            );
        }
    }
}
