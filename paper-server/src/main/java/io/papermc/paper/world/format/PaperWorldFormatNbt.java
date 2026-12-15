package io.papermc.paper.world.format;

import ca.spottedleaf.moonrise.common.PlatformHooks;
import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.serialization.Dynamic;
import java.util.Map;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.ByteArrayBinaryTag;
import net.kyori.adventure.nbt.ByteBinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.DoubleBinaryTag;
import net.kyori.adventure.nbt.EndBinaryTag;
import net.kyori.adventure.nbt.FloatBinaryTag;
import net.kyori.adventure.nbt.IntArrayBinaryTag;
import net.kyori.adventure.nbt.IntBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.LongArrayBinaryTag;
import net.kyori.adventure.nbt.LongBinaryTag;
import net.kyori.adventure.nbt.ShortBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.fixes.References;
import org.jspecify.annotations.Nullable;

final class PaperWorldFormatNbt {
    private PaperWorldFormatNbt() {
    }

    static CompoundBinaryTag upgradeEntity(final CompoundBinaryTag tag, final int dataVersion) {
        return upgrade(tag, dataVersion, References.ENTITY);
    }

    static CompoundBinaryTag upgradeBlockEntity(final CompoundBinaryTag tag, final int dataVersion) {
        return upgrade(tag, dataVersion, References.BLOCK_ENTITY);
    }

    private static CompoundBinaryTag upgrade(final CompoundBinaryTag tag, final int dataVersion, final TypeReference type) {
        final int currentVersion = SharedConstants.getCurrentVersion().dataVersion().version();
        if (dataVersion > currentVersion) {
            throw new IllegalArgumentException("Cannot upgrade NBT from newer data version " + dataVersion + " (current version is " + currentVersion + ")");
        }
        if (dataVersion == currentVersion) {
            return tag;
        }
        final CompoundTag input = toVanilla(tag);
        if (input == null) {
            throw new IllegalStateException("Failed to convert NBT compound");
        }
        final CompoundTag upgraded;
        if (type == References.ENTITY) {
            upgraded = PlatformHooks.get().convertNBT(
                type, MinecraftServer.getServer().getFixerUpper(), input, dataVersion, currentVersion
            );
        } else {
            upgraded = (CompoundTag) MinecraftServer.getServer().getFixerUpper()
                .update(type, new Dynamic<>(NbtOps.INSTANCE, input), dataVersion, currentVersion)
                .getValue();
        }
        final CompoundBinaryTag result = fromVanilla(upgraded);
        if (result == null) {
            throw new IllegalStateException("Failed to convert upgraded NBT compound");
        }
        return result;
    }

    static @Nullable CompoundTag toVanilla(final @Nullable CompoundBinaryTag tag) {
        if (tag == null) {
            return null;
        }
        final CompoundTag result = new CompoundTag();
        for (final Map.Entry<String, ? extends BinaryTag> entry : tag) {
            result.put(entry.getKey(), toVanilla(entry.getValue()));
        }
        return result;
    }

    private static Tag toVanilla(final BinaryTag tag) {
        switch (tag) {
            case ByteBinaryTag byteTag -> {
                return ByteTag.valueOf(byteTag.value());
            }
            case ShortBinaryTag shortTag -> {
                return ShortTag.valueOf(shortTag.value());
            }
            case IntBinaryTag intTag -> {
                return IntTag.valueOf(intTag.value());
            }
            case LongBinaryTag longTag -> {
                return LongTag.valueOf(longTag.value());
            }
            case FloatBinaryTag floatTag -> {
                return FloatTag.valueOf(floatTag.value());
            }
            case DoubleBinaryTag doubleTag -> {
                return DoubleTag.valueOf(doubleTag.value());
            }
            case ByteArrayBinaryTag byteArrayTag -> {
                return new ByteArrayTag(byteArrayTag.value());
            }
            case StringBinaryTag stringTag -> {
                return StringTag.valueOf(stringTag.value());
            }
            case ListBinaryTag listTag -> {
                final ListTag result = new ListTag();
                for (final BinaryTag element : listTag.unwrapHeterogeneity()) {
                    result.add(toVanilla(element));
                }
                return result;
            }
            case CompoundBinaryTag compoundTag -> {
                return toVanilla(compoundTag);
            }
            case IntArrayBinaryTag intArrayTag -> {
                return new IntArrayTag(intArrayTag.value());
            }
            case LongArrayBinaryTag longArrayTag -> {
                return new LongArrayTag(longArrayTag.value());
            }
            case EndBinaryTag _ -> {
                return EndTag.INSTANCE;
            }
            default -> {
            }
        }
        throw new IllegalArgumentException("Unsupported NBT tag type: " + tag.getClass().getName());
    }

    static @Nullable CompoundBinaryTag fromVanilla(final @Nullable CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        final CompoundBinaryTag.Builder result = CompoundBinaryTag.builder();
        for (final Map.Entry<String, Tag> entry : tag.entrySet()) {
            result.put(entry.getKey(), fromVanilla(entry.getValue()));
        }
        return result.build();
    }

    private static BinaryTag fromVanilla(final Tag tag) {
        switch (tag) {
            case ByteTag byteTag -> {
                return ByteBinaryTag.byteBinaryTag(byteTag.value());
            }
            case ShortTag shortTag -> {
                return ShortBinaryTag.shortBinaryTag(shortTag.value());
            }
            case IntTag intTag -> {
                return IntBinaryTag.intBinaryTag(intTag.value());
            }
            case LongTag longTag -> {
                return LongBinaryTag.longBinaryTag(longTag.value());
            }
            case FloatTag floatTag -> {
                return FloatBinaryTag.floatBinaryTag(floatTag.value());
            }
            case DoubleTag doubleTag -> {
                return DoubleBinaryTag.doubleBinaryTag(doubleTag.value());
            }
            case ByteArrayTag byteArrayTag -> {
                return ByteArrayBinaryTag.byteArrayBinaryTag(byteArrayTag.getAsByteArray());
            }
            case StringTag stringTag -> {
                return StringBinaryTag.stringBinaryTag(stringTag.value());
            }
            case ListTag listTag -> {
                final ListBinaryTag.Builder<BinaryTag> result = ListBinaryTag.heterogeneousListBinaryTag(listTag.size());
                for (final Tag element : listTag) {
                    result.add(fromVanilla(element));
                }
                return result.build();
            }
            case CompoundTag compoundTag -> {
                return fromVanilla(compoundTag);
            }
            case IntArrayTag intArrayTag -> {
                return IntArrayBinaryTag.intArrayBinaryTag(intArrayTag.getAsIntArray());
            }
            case LongArrayTag longArrayTag -> {
                return LongArrayBinaryTag.longArrayBinaryTag(longArrayTag.getAsLongArray());
            }
            case EndTag _ -> {
                return EndBinaryTag.endBinaryTag();
            }
            default -> {
            }
        }
        throw new IllegalArgumentException("Unsupported NBT tag type: " + tag.getClass().getName());
    }
}
