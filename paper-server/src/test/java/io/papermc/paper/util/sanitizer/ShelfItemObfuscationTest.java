package io.papermc.paper.util.sanitizer;

import io.papermc.paper.configuration.GlobalConfiguration;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.SulfurCubeContent;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import org.bukkit.support.RegistryHelper;
import org.bukkit.support.environment.AllFeatures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@AllFeatures
public class ShelfItemObfuscationTest {

    private static final String CUSTOM_DATA = key(DataComponents.CUSTOM_DATA);
    private static final String CUSTOM_NAME = key(DataComponents.CUSTOM_NAME);
    private static final String ENCHANTMENTS = key(DataComponents.ENCHANTMENTS);
    private static final String DAMAGE = key(DataComponents.DAMAGE);
    private static final String ATTRIBUTE_MODIFIERS = key(DataComponents.ATTRIBUTE_MODIFIERS);
    private static final String BUNDLE_CONTENTS = key(DataComponents.BUNDLE_CONTENTS);
    private static final String SULFUR_CUBE_CONTENT = key(DataComponents.SULFUR_CUBE_CONTENT);
    private static final String POT_DECORATIONS = key(DataComponents.POT_DECORATIONS);

    private GlobalConfiguration.Anticheat.Obfuscation.Items config;
    private boolean previousEnableItemObfuscation;
    private ItemObfuscationBinding previousBinding;

    @BeforeEach
    public void enableItemObfuscation() {
        this.config = GlobalConfiguration.get().anticheat.obfuscation.items;
        this.previousEnableItemObfuscation = this.config.enableItemObfuscation;
        this.previousBinding = this.config.binding;
        this.setItemObfuscation(true);
    }

    @AfterEach
    public void restoreItemObfuscation() {
        this.config.enableItemObfuscation = this.previousEnableItemObfuscation;
        this.config.binding = this.previousBinding;
    }

    private void setItemObfuscation(final boolean enabled) {
        this.config.enableItemObfuscation = enabled;
        this.config.binding = new ItemObfuscationBinding(this.config, RegistryHelper.registryAccess());
    }

    @Test
    public void testComponentsAreSanitized() {
        final ItemStack sword = secretItem(new ItemStack(Items.DIAMOND_SWORD));
        final ItemStack original = sword.copy();
        final ShelfBlockEntity shelf = shelfWith(sword);

        final CompoundTag sent = sentItem(shelf).getCompoundOrEmpty("components");
        assertFalse(sent.contains(CUSTOM_DATA), "custom data was sent to the client");
        assertFalse(sent.contains(CUSTOM_NAME), "custom name was sent to the client");
        assertTrue(sent.contains(ENCHANTMENTS), "enchantments have to stay present to keep the glint");

        final CompoundTag saved = firstItem(shelf.saveWithoutMetadata(RegistryHelper.registryAccess())).getCompoundOrEmpty("components");
        assertTrue(saved.contains(CUSTOM_DATA), "custom data was not saved");
        assertTrue(saved.contains(CUSTOM_NAME), "custom name was not saved");
        assertNotEquals(saved.get(ENCHANTMENTS), sent.get(ENCHANTMENTS), "enchantments were sent to the client");

        assertTrue(ItemStack.matches(original, shelf.getItems().get(0)), "item on the shelf was modified");
        assertTrue(ItemStack.matches(original, savedItem(shelf)), "saved item does not match the item on the shelf");
    }

    @Test
    public void testCountIsSanitized() {
        final ItemStack diamonds = secretItem(new ItemStack(Items.DIAMOND, 16));
        final ItemStack original = diamonds.copy();
        final ShelfBlockEntity shelf = shelfWith(diamonds);

        assertEquals(1, sentItem(shelf).getIntOr("count", -1), "count was sent to the client");
        assertEquals(16, shelf.getItems().get(0).getCount(), "item on the shelf was modified");
        assertTrue(ItemStack.matches(original, savedItem(shelf)), "saved item does not match the item on the shelf");
    }

    @Test
    public void testModelOverridesAreRespected() {
        final ItemStack elytra = new ItemStack(Items.ELYTRA);
        elytra.set(DataComponents.DAMAGE, 100);
        final ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.DAMAGE, 100);

        assertTrue(sentItem(shelfWith(elytra)).getCompoundOrEmpty("components").contains(DAMAGE), "damage of an elytra is not obfuscated by default");
        assertFalse(sentItem(shelfWith(sword)).getCompoundOrEmpty("components").contains(DAMAGE), "damage was sent to the client");
    }

    @Test
    public void testOversizedComponentsAreSanitized() {
        final ItemStack bundle = new ItemStack(Items.BUNDLE);
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(Items.STICK, 7))));
        final ItemStack original = bundle.copy();
        final ShelfBlockEntity shelf = shelfWith(bundle);

        // Encode for the client first, the sanitized contents must not end up in the saved data.
        final String sent = String.valueOf(sentItem(shelf).getCompoundOrEmpty("components").get(BUNDLE_CONTENTS));
        assertFalse(sent.contains("minecraft:stick"), "bundle contents were sent to the client");
        assertTrue(sent.contains("minecraft:paper"), "bundle contents were not replaced");
        assertTrue(ItemStack.matches(original, savedItem(shelf)), "saved item does not match the item on the shelf");
    }

    @Test
    public void testRemovedComponentsAreKept() {
        final ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.remove(DataComponents.ATTRIBUTE_MODIFIERS);

        final CompoundTag sent = sentItem(shelfWith(sword)).getCompoundOrEmpty("components");
        assertTrue(sent.contains("!" + ATTRIBUTE_MODIFIERS), "removal of a default component was not sent to the client");
    }

    @Test
    public void testNestedItemsAreSanitized() {
        final ItemStack nested = secretItem(new ItemStack(Items.STONE));
        final ItemStack sulfurCube = new ItemStack(Items.SULFUR_CUBE_BUCKET);
        sulfurCube.set(DataComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(nested));
        final ItemStack original = sulfurCube.copy();
        final ShelfBlockEntity shelf = shelfWith(sulfurCube);

        final CompoundTag sent = sentItem(shelf).getCompoundOrEmpty("components").getCompoundOrEmpty(SULFUR_CUBE_CONTENT);
        assertEquals("minecraft:stone", sent.getStringOr("id", ""), "sulfur cube content was not sent to the client");
        assertFalse(sent.getCompoundOrEmpty("components").contains(CUSTOM_DATA), "custom data of a nested item was sent to the client");
        assertFalse(sent.getCompoundOrEmpty("components").contains(CUSTOM_NAME), "custom name of a nested item was sent to the client");

        assertTrue(ItemStack.matches(original, shelf.getItems().get(0)), "item on the shelf was modified");
        assertTrue(ItemStack.matches(original, savedItem(shelf)), "saved item does not match the item on the shelf");
    }

    @Test
    public void testPotDecorationsAreSanitized() {
        final ItemStackTemplate sherd = ItemStackTemplate.fromNonEmptyStack(secretItem(new ItemStack(Items.ARCHER_POTTERY_SHERD)));
        final ItemStack pot = new ItemStack(Items.DECORATED_POT);
        pot.set(DataComponents.POT_DECORATIONS, new PotDecorations(Optional.of(sherd), Optional.empty(), Optional.empty(), Optional.of(sherd)));
        final ItemStack original = pot.copy();
        final ShelfBlockEntity shelf = shelfWith(pot);

        final CompoundTag sent = sentItem(shelf).getCompoundOrEmpty("components").getCompoundOrEmpty(POT_DECORATIONS);
        for (final String side : List.of("back", "front")) {
            final CompoundTag decoration = sent.getCompoundOrEmpty(side);
            assertEquals("minecraft:archer_pottery_sherd", decoration.getStringOr("id", ""), "pot decoration was not sent to the client");
            assertFalse(decoration.getCompoundOrEmpty("components").contains(CUSTOM_DATA), "custom data of a pot decoration was sent to the client");
            assertFalse(decoration.getCompoundOrEmpty("components").contains(CUSTOM_NAME), "custom name of a pot decoration was sent to the client");
        }
        assertFalse(sent.contains("left"), "missing pot decoration was sent to the client");

        assertTrue(ItemStack.matches(original, savedItem(shelf)), "saved item does not match the item on the shelf");
    }

    @Test
    public void testDisabledObfuscation() {
        this.setItemObfuscation(false);
        final ShelfBlockEntity shelf = shelfWith(secretItem(new ItemStack(Items.DIAMOND, 16)));

        final CompoundTag sent = sentItem(shelf);
        assertEquals(16, sent.getIntOr("count", -1));
        assertTrue(sent.getCompoundOrEmpty("components").contains(CUSTOM_DATA));
        assertTrue(sent.getCompoundOrEmpty("components").contains(CUSTOM_NAME));
    }

    private static String key(final DataComponentType<?> type) {
        return String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type));
    }

    private static ItemStack secretItem(final ItemStack itemStack) {
        final CompoundTag customData = new CompoundTag();
        customData.putString("test_secret", "example");
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));
        itemStack.set(DataComponents.CUSTOM_NAME, Component.literal("Secret"));

        final ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(RegistryHelper.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 5);
        itemStack.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
        return itemStack;
    }

    private static ShelfBlockEntity shelfWith(final ItemStack itemStack) {
        final ShelfBlockEntity shelf = new ShelfBlockEntity(BlockPos.ZERO, Blocks.OAK_SHELF.defaultBlockState());
        shelf.getItems().set(0, itemStack);
        return shelf;
    }

    private static CompoundTag sentItem(final ShelfBlockEntity shelf) {
        return firstItem(shelf.getUpdateTag(RegistryHelper.registryAccess()));
    }

    private static ItemStack savedItem(final ShelfBlockEntity shelf) {
        final CompoundTag saved = shelf.saveWithoutMetadata(RegistryHelper.registryAccess());
        final ShelfBlockEntity loaded = shelfWith(ItemStack.EMPTY);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, RegistryHelper.registryAccess(), saved));
        return loaded.getItems().get(0);
    }

    private static CompoundTag firstItem(final CompoundTag blockEntityTag) {
        final ListTag items = blockEntityTag.getListOrEmpty("Items");
        assertEquals(1, items.size());
        return items.getCompoundOrEmpty(0);
    }
}
