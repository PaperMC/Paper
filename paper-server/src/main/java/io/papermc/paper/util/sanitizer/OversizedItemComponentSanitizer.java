package io.papermc.paper.util.sanitizer;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.ByteBuf;
import io.papermc.paper.configuration.GlobalConfiguration;
import io.papermc.paper.util.SafeAutoClosable;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Bees;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;

public final class OversizedItemComponentSanitizer {

    /*
    These represent codecs that are meant to help get rid of possibly big items by ALWAYS hiding this data.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, ChargedProjectiles> CHARGED_PROJECTILES_STREAM = codec(ChargedProjectiles.STREAM_CODEC, OversizedItemComponentSanitizer::sanitizeChargedProjectiles);
    public static final Codec<ChargedProjectiles> CHARGED_PROJECTILES = codec(ChargedProjectiles.CODEC, OversizedItemComponentSanitizer::sanitizeChargedProjectiles);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemContainerContents> CONTAINER_STREAM = codec(ItemContainerContents.STREAM_CODEC, OversizedItemComponentSanitizer::sanitizeItemContainerContents);
    public static final Codec<ItemContainerContents> CONTAINER = codec(ItemContainerContents.CODEC, OversizedItemComponentSanitizer::sanitizeItemContainerContents);
    public static final StreamCodec<RegistryFriendlyByteBuf, WrittenBookContent> WRITTEN_BOOK_CONTENT_STREAM = codec(WrittenBookContent.STREAM_CODEC, OversizedItemComponentSanitizer::sanitizeWrittenBookContent);
    public static final Codec<WrittenBookContent> WRITTEN_BOOK_CONTENT = codec(WrittenBookContent.CODEC, OversizedItemComponentSanitizer::sanitizeWrittenBookContent);
    public static final StreamCodec<ByteBuf, WritableBookContent> WRITABLE_BOOK_CONTENT_STREAM = codec(WritableBookContent.STREAM_CODEC, OversizedItemComponentSanitizer::sanitizeWritableBookContent);
    public static final Codec<WritableBookContent> WRITABLE_BOOK_CONTENT = codec(WritableBookContent.CODEC, OversizedItemComponentSanitizer::sanitizeWritableBookContent);
    public static final StreamCodec<RegistryFriendlyByteBuf, Bees> BEES_STREAM = codec(Bees.STREAM_CODEC, OversizedItemComponentSanitizer::sanitizeBees);
    public static final Codec<Bees> BEES = codec(Bees.CODEC, OversizedItemComponentSanitizer::sanitizeBees);
    public static final Codec<BundleContents> BUNDLE_CONTENTS = new BundleContentsCodec();
    static class BundleContentsCodec implements Codec<BundleContents>, ObfuscationDependantCodec {

        @Override
        public <T> DataResult<Pair<BundleContents, T>> decode(final DynamicOps<T> ops, final T input) {
            return BundleContents.CODEC.decode(ops, input);
        }

        @Override
        public <T> DataResult<T> encode(final BundleContents input, final DynamicOps<T> ops, final T prefix) {
            if (!ItemObfuscationSession.currentSession().obfuscationLevel().obfuscateOversized()) {
                return BundleContents.CODEC.encode(input, ops, prefix);
            }

            // Disable further obfuscation to skip e.g. count.
            try (final SafeAutoClosable ignored = ItemObfuscationSession.withContext(c -> c.level(ItemObfuscationSession.ObfuscationLevel.OVERSIZED))) {
                return BundleContents.CODEC.encode(sanitizeBundleContents(input), ops, prefix);
            }
        }
    };
    public static final StreamCodec<RegistryFriendlyByteBuf, BundleContents> BUNDLE_CONTENTS_STREAM = new BundleContentsStreamCodec();
    static class BundleContentsStreamCodec implements StreamCodec<RegistryFriendlyByteBuf, BundleContents>, ObfuscationDependantCodec {
        @Override
        public BundleContents decode(final RegistryFriendlyByteBuf buffer) {
            return BundleContents.STREAM_CODEC.decode(buffer);
        }

        @Override
        public void encode(final RegistryFriendlyByteBuf buffer, final BundleContents value) {
            if (!ItemObfuscationSession.currentSession().obfuscationLevel().obfuscateOversized()) {
                BundleContents.STREAM_CODEC.encode(buffer, value);
                return;
            }

            // Disable further obfuscation to skip e.g. count.
            try (final SafeAutoClosable ignored = ItemObfuscationSession.withContext(c -> c.level(ItemObfuscationSession.ObfuscationLevel.OVERSIZED))) {
                BundleContents.STREAM_CODEC.encode(buffer, sanitizeBundleContents(value));
            }
        }
    };

    private static <B, A> StreamCodec<B, A> codec(final StreamCodec<B, A> delegate, final UnaryOperator<A> sanitizer) {
        return new DataSanitizationStreamCodec<>(delegate, sanitizer);
    }

    private static <A> Codec<A> codec(final Codec<A> delegate, final UnaryOperator<A> sanitizer) {
        return new DataSanitizationCodec<>(delegate, sanitizer);
    }

    private static ChargedProjectiles sanitizeChargedProjectiles(final ChargedProjectiles projectiles) {
        if (projectiles.isEmpty()) {
            return projectiles;
        }

        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.CHARGED_PROJECTILES)) {
            return projectiles;
        }

        return ChargedProjectiles.of(new ItemStackTemplate(projectiles.contains(Items.FIREWORK_ROCKET) ? Items.FIREWORK_ROCKET : Items.ARROW));
    }

    private static ItemContainerContents sanitizeItemContainerContents(final ItemContainerContents contents) {
        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.CONTAINER)) {
            return contents;
        }
        return ItemContainerContents.EMPTY;
    }

    private static WrittenBookContent sanitizeWrittenBookContent(final WrittenBookContent content) {
        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.WRITTEN_BOOK_CONTENT)) {
            return content;
        }
        return content.withReplacedPages(List.of());
    }

    private static WritableBookContent sanitizeWritableBookContent(final WritableBookContent content) {
        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.WRITABLE_BOOK_CONTENT)) {
            return content;
        }
        return content.withReplacedPages(List.of());
    }

    // The client only needs the number of bees, their data contains coordinates
    private static Bees sanitizeBees(final Bees bees) {
        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.BEES)) {
            return bees;
        }
        return new Bees(Collections.nCopies(bees.bees().size(), BeehiveBlockEntity.Occupant.create(0)));
    }

    /**
     * Resends an item that is too large for its owner without its contents.
     *
     * @return false if there is nothing to strip
     */
    public static boolean resendWithoutContents(final Connection connection, final ItemStack itemStack, final Function<ItemStack, Packet<?>> packet) {
        final ItemStack stripped = itemStack.copy();
        if (stripped.remove(DataComponents.CONTAINER) == null & stripped.remove(DataComponents.BUNDLE_CONTENTS) == null) {
            return false;
        }
        connection.send(packet.apply(stripped));
        return true;
    }

    // Although bundles no longer change their size based on fullness, fullness is exposed in item models.
    private static BundleContents sanitizeBundleContents(final BundleContents contents) {
        if (contents.isEmpty()) {
            return contents;
        }

        if (GlobalConfiguration.get().unsupportedSettings.oversizedItemComponentSanitizer.dontSanitize().contains(DataComponents.BUNDLE_CONTENTS)) {
            return contents;
        }

        // A bundles content weight may be anywhere from 0 to, basically, infinity.
        // A weight of 1 is the usual maximum case
        int sizeUsed = Mth.mulAndTruncate(contents.weight().getOrThrow(), 64);
        // Early out, *most* bundles should not be overfilled above a weight of one.
        if (sizeUsed <= 64) {
            return new BundleContents(List.of(new ItemStackTemplate(Items.PAPER, Math.max(1, sizeUsed))));
        }

        final List<ItemStackTemplate> sanitizedRepresentation = new ObjectArrayList<>(sizeUsed / 64 + 1);
        while (sizeUsed > 0) {
            final int stackCount = Math.min(64, sizeUsed);
            sanitizedRepresentation.add(new ItemStackTemplate(Items.PAPER, stackCount));
            sizeUsed -= stackCount;
        }
        // Now we add a single fake item that uses the same amount of slots as all other items.
        // Ensure that potentially overstacked bundles are not represented by empty (count=0) itemstacks.
        return new BundleContents(sanitizedRepresentation);
    }

    // Empty marker interface for encoder cache checks
    public interface ObfuscationDependantCodec {
    }

    // Codec used to override encoding if sanitization is enabled
    private record DataSanitizationStreamCodec<B, A>(StreamCodec<B, A> delegate,
                                                     UnaryOperator<A> sanitizer) implements StreamCodec<B, A>, ObfuscationDependantCodec {

        @Override
        public @NonNull A decode(final @NonNull B buf) {
            return this.delegate.decode(buf);
        }

        @SuppressWarnings("resource")
        @Override
        public void encode(final @NonNull B buf, final @NonNull A value) {
            if (!ItemObfuscationSession.currentSession().obfuscationLevel().obfuscateOversized()) {
                this.delegate.encode(buf, value);
            } else {
                this.delegate.encode(buf, this.sanitizer.apply(value));
            }
        }
    }

    // Codec used to override encoding if sanitization is enabled
    private record DataSanitizationCodec<A>(Codec<A> delegate,
                                            UnaryOperator<A> sanitizer) implements Codec<A>, ObfuscationDependantCodec {

        @Override
        public <T> DataResult<Pair<A, T>> decode(final DynamicOps<T> ops, final T input) {
            return this.delegate.decode(ops, input);
        }

        @Override
        public <T> DataResult<T> encode(final A input, final DynamicOps<T> ops, final T prefix) {
            if (!ItemObfuscationSession.currentSession().obfuscationLevel().obfuscateOversized()) {
                return this.delegate.encode(input, ops, prefix);
            } else {
                return this.delegate.encode(this.sanitizer.apply(input), ops, prefix);
            }
        }
    }

    @ConfigSerializable
    public record AssetOversizedItemComponentSanitizerConfiguration(Set<DataComponentType<?>> dontSanitize) {
    }

}
