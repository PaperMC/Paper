package io.papermc.paper.util.sanitizer;

import com.google.common.collect.ImmutableMap;
import io.papermc.paper.configuration.GlobalConfiguration;
import io.papermc.paper.util.SafeAutoClosable;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.Removed;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.SulfurCubeContent;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.PotDecorations;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ItemComponentSanitizer {

    /**
     * Returns the sanitizers for types that, when configured to be obfuscated, should be replaced by these objects
     * rather than dropped. This is because dropping the patched type may introduce visual changes.
     *
     * @param registries registries to pick the dummy enchantment from
     * @return sanitizers by data component type
     */
    static Map<DataComponentType<?>, UnaryOperator<?>> sanitizationOverrides(final HolderLookup.Provider registries) {
        final ImmutableMap.Builder<DataComponentType<?>, UnaryOperator<?>> map = ImmutableMap.builder();
        put(map, DataComponents.LODESTONE_TRACKER, empty(new LodestoneTracker(Optional.empty(), false))); // We need it to be present to keep the glint
        put(map, DataComponents.POTION_CONTENTS, ItemComponentSanitizer::sanitizePotionContents); // Custom situational serialization

        final HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        if (enchantments.listElements().findAny().isPresent()) {
            put(map, DataComponents.ENCHANTMENTS, empty(dummyEnchantments(enchantments))); // We need to keep it present to keep the glint
            put(map, DataComponents.STORED_ENCHANTMENTS, empty(dummyEnchantments(enchantments))); // We need to keep it present to keep the glint
        }
        return map.build();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static <T> void put(final ImmutableMap.Builder map, final DataComponentType<T> type, final UnaryOperator<T> object) {
        map.put(type, object);
    }

    private static <T> UnaryOperator<T> empty(final T object) {
        return (unused) -> object;
    }

    private static PotionContents sanitizePotionContents(final PotionContents potionContents) {
        // We have a custom color! We can hide everything!
        if (potionContents.customColor().isPresent()) {
            return new PotionContents(Optional.empty(), potionContents.customColor(), List.of(), Optional.empty());
        }

        // WE cannot hide anything really, as the color is a mix of potion/potion contents, which can
        // possibly be reversed.
        return potionContents;
    }

    // We cant use the empty map from enchantments because we want to keep the glow
    private static ItemEnchantments dummyEnchantments(final HolderLookup.RegistryLookup<Enchantment> enchantments) {
        final ItemEnchantments.Mutable obj = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        obj.set(Util.getRandom(enchantments.listElements().toList(), RandomSource.create()), 1);
        return obj.toImmutable();
    }

    public static int sanitizeCount(final ItemObfuscationSession obfuscationSession, final ItemStack itemStack, final int count) {
        if (obfuscationSession.obfuscationLevel() != ItemObfuscationSession.ObfuscationLevel.ALL) return count; // Ignore if we are not obfuscating

        if (GlobalConfiguration.get().anticheat.obfuscation.items.binding.getAssetObfuscation(itemStack).sanitizeCount()) {
            return 1;
        } else {
            return count;
        }
    }

    public static boolean shouldDrop(final ItemObfuscationSession obfuscationSession, final DataComponentType<?> key) {
        if (obfuscationSession.obfuscationLevel() != ItemObfuscationSession.ObfuscationLevel.ALL) return false; // Ignore if we are not obfuscating

        final ItemStack targetItemstack = obfuscationSession.context().itemStack();

        // Only drop if configured to do so.
        return GlobalConfiguration.get().anticheat.obfuscation.items.binding.getAssetObfuscation(targetItemstack).patchStrategy().get(key) == ItemObfuscationBinding.BoundObfuscationConfiguration.MutationType.Drop.INSTANCE;
    }

    public static Object override(final ItemObfuscationSession obfuscationSession, final DataComponentType<?> key, final Object value) {
        if (obfuscationSession.obfuscationLevel() != ItemObfuscationSession.ObfuscationLevel.ALL) return value; // Ignore if we are not obfuscating

        // Ignore removed values
        if (Removed.isRemoved(value)) {
            return value;
        }

        final ItemStack targetItemstack = obfuscationSession.context().itemStack();

        return switch (GlobalConfiguration.get().anticheat.obfuscation.items.binding.getAssetObfuscation(targetItemstack).patchStrategy().get(key)) {
            case final ItemObfuscationBinding.BoundObfuscationConfiguration.MutationType.Drop _ -> Removed.INSTANCE;
            case final ItemObfuscationBinding.BoundObfuscationConfiguration.MutationType.Sanitize sanitize -> sanitize.sanitizer().apply(value);
            case null -> value;
        };
    }

    /**
     * Creates sanitized copies of the passed item stacks.
     *
     * @param obfuscationSession the currently running session to sanitize for
     * @param itemStacks the item stacks to sanitize
     * @return the passed list if the session is not obfuscating everything, a new list holding sanitized copies of the non-empty item stacks otherwise
     * @see #sanitize(ItemObfuscationSession, ItemStack)
     */
    public static NonNullList<ItemStack> sanitize(final ItemObfuscationSession obfuscationSession, final NonNullList<ItemStack> itemStacks) {
        if (obfuscationSession.obfuscationLevel() != ItemObfuscationSession.ObfuscationLevel.ALL) return itemStacks; // Ignore if we are not obfuscating

        final NonNullList<ItemStack> sanitized = NonNullList.withSize(itemStacks.size(), ItemStack.EMPTY);
        for (int i = 0; i < itemStacks.size(); i++) {
            sanitized.set(i, sanitize(obfuscationSession, itemStacks.get(i)));
        }
        return sanitized;
    }

    /**
     * Creates a sanitized copy of the passed item stack, applying the count and data component obfuscation
     * the item stack stream codec applies while encoding.
     * <p>
     * This is meant for item stacks that are sent to clients through the persistent codecs, e.g. as part of
     * a block entity update tag, as these codecs do not sanitize the data components themselves.
     *
     * @param obfuscationSession the currently running session to sanitize for
     * @param itemStack the item stack to sanitize
     * @return the passed item stack if it is empty or the session is not obfuscating everything, a sanitized copy otherwise
     */
    public static ItemStack sanitize(final ItemObfuscationSession obfuscationSession, final ItemStack itemStack) {
        if (obfuscationSession.obfuscationLevel() != ItemObfuscationSession.ObfuscationLevel.ALL) return itemStack; // Ignore if we are not obfuscating
        if (itemStack.isEmpty()) return itemStack;

        final DataComponentPatch patch;
        try (final SafeAutoClosable ignored = ItemObfuscationSession.withContext(c -> c.itemStack(itemStack))) { // pass the itemstack as context to the obfuscation session
            patch = sanitize(obfuscationSession, itemStack.getComponentsPatch());
        }

        return new ItemStack(itemStack.typeHolder(), sanitizeCount(obfuscationSession, itemStack, itemStack.getCount()), patch);
    }

    private static DataComponentPatch sanitize(final ItemObfuscationSession obfuscationSession, final DataComponentPatch components) {
        final DataComponentPatch.Builder patch = DataComponentPatch.builder();
        for (final Reference2ObjectMap.Entry<DataComponentType<?>, Object> entry : Reference2ObjectMaps.fastIterable(components.map)) {
            final DataComponentType<?> type = entry.getKey();
            if (Removed.isRemoved(entry.getValue())) {
                patch.remove(type);
                continue;
            }

            final Object value = override(obfuscationSession, type, entry.getValue());
            if (Removed.isNotRemoved(value)) { // Dropped components are simply left out of the patch
                set(patch, type, sanitizeNested(obfuscationSession, value));
            }
        }
        return patch.build();
    }

    // The stream codec sanitizes the components of nested item stack templates in the context of the outer item stack as well.
    // Oversized components are not handled here, their contents are replaced by the oversized sanitizer while encoding.
    private static Object sanitizeNested(final ItemObfuscationSession obfuscationSession, final Object value) {
        return switch (value) {
            case final UseRemainder useRemainder -> new UseRemainder(sanitize(obfuscationSession, useRemainder.convertInto()));
            case final SulfurCubeContent content -> new SulfurCubeContent(sanitize(obfuscationSession, content.absorbedBlockItemStack()));
            case final PotDecorations decorations -> new PotDecorations(
                decorations.back().map(template -> sanitize(obfuscationSession, template)),
                decorations.left().map(template -> sanitize(obfuscationSession, template)),
                decorations.right().map(template -> sanitize(obfuscationSession, template)),
                decorations.front().map(template -> sanitize(obfuscationSession, template))
            );
            default -> value;
        };
    }

    private static ItemStackTemplate sanitize(final ItemObfuscationSession obfuscationSession, final ItemStackTemplate template) {
        return new ItemStackTemplate(template.item(), template.count(), sanitize(obfuscationSession, template.components()));
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(final DataComponentPatch.Builder patch, final DataComponentType<T> type, final Object value) {
        patch.set(type, (T) value);
    }
}
