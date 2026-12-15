package io.papermc.paper.world.format;

import com.mojang.datafixers.DataFixer;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StreamTagVisitor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class PaperWorldFormatSession {
    private static final Logger LOGGER = LogUtils.getClassLogger();
    private static final Map<ResourceKey<Level>, PaperWorldFormatSession> ACTIVE_INSTANCES = new ConcurrentHashMap<>();
    private static final String MOONRISE_ADAPTER = "io.papermc.paper.world.format.PaperWorldFormatMoonriseAdapter";

    private final WorldFormat<?> format;
    private final WorldFormatInstance instance;
    private final @Nullable Object options;
    private final ResourceKey<Level> dimension;
    private final LevelStorageSource.LevelStorageAccess storageAccess;
    private final Map<Long, ChunkState> chunkCache = new ConcurrentHashMap<>();
    private final Map<Long, Object> chunkLocks = new ConcurrentHashMap<>();
    private volatile @Nullable ServerLevel level;
    private volatile boolean closed;
    private boolean cleanedUp;

    private PaperWorldFormatSession(
        final WorldFormat<?> format,
        final WorldFormatInstance instance,
        final @Nullable Object options,
        final ResourceKey<Level> dimension,
        final LevelStorageSource.LevelStorageAccess storageAccess
    ) {
        this.format = format;
        this.instance = instance;
        this.options = options;
        this.dimension = dimension;
        this.storageAccess = storageAccess;
    }

    @SuppressWarnings("unchecked")
    public static PaperWorldFormatSession open(
        final WorldFormat<?> format,
        final WorldCreator creator,
        final ResourceKey<Level> dimension,
        final LevelStorageSource.LevelStorageAccess storageAccess,
        final int minHeight,
        final int maxHeight
    ) throws IOException {
        final Object options = creator.formatOptions();
        final WorldFormatInstanceContext<Object> context = new WorldFormatInstanceContextImpl<>(
            format.key(),
            creator.key(),
            creator.name(),
            creator.environment(),
            minHeight,
            maxHeight,
            creator.seed(),
            creator.generateStructures(),
            creator.bonusChest(),
            creator.hardcore(),
            options
        );

        final WorldFormatInstance instance;
        try {
            instance = ((WorldFormat<Object>) format).openInstance(context);
            //noinspection ConstantValue
            if (instance == null) {
                throw new IllegalStateException("World format '" + format.key() + "' returned a null instance");
            }
        } catch (final IOException | RuntimeException | Error ex) {
            try {
                storageAccess.close();
            } catch (final IOException closeEx) {
                ex.addSuppressed(closeEx);
            }
            throw ex;
        }

        final PaperWorldFormatSession formatInstance = new PaperWorldFormatSession(
            format,
            instance,
            options,
            dimension,
            storageAccess
        );
        final PaperWorldFormatSession previous = ACTIVE_INSTANCES.putIfAbsent(dimension, formatInstance);
        if (previous != null) {
            formatInstance.close();
            throw new IllegalStateException("A world format session is already active for dimension " + dimension.identifier());
        }
        return formatInstance;
    }

    public WorldFormat<?> format() {
        return this.format;
    }

    public @Nullable Object options() {
        return this.options;
    }

    public LevelStorageSource.LevelStorageAccess storageAccess() {
        return this.storageAccess;
    }

    public SavedDataStorage createDataStorage(final RegistryAccess registryAccess, final ResourceKey<Level> dimension) {
        return new NoSaveDataStorage(
            this.storageAccess.getDimensionPath(dimension).resolve(LevelResource.DATA.id()),
            DataFixers.getDataFixer(),
            registryAccess
        );
    }

    public static boolean isActive(final ResourceKey<Level> dimension) {
        return ACTIVE_INSTANCES.containsKey(dimension);
    }

    public static @Nullable ChunkStorage getChunkStorage(final RegionStorageInfo info) {
        final StorageType type = switch (info.type()) {
            case "chunk" -> StorageType.CHUNK;
            case "entities" -> StorageType.ENTITY;
            case "poi" -> StorageType.POI;
            default -> null;
        };
        if (type == null) {
            return null;
        }
        final PaperWorldFormatSession instance = ACTIVE_INSTANCES.get(info.dimension());
        return instance == null ? null : new ChunkStorage(instance, type);
    }

    public @Nullable CompoundTag readChunk(final StorageType type, final int chunkX, final int chunkZ) throws IOException {
        if (this.closed) {
            return null;
        }
        final long key = ChunkPos.pack(chunkX, chunkZ);
        synchronized (this.chunkLock(key)) {
            if (this.closed) {
                return null;
            }
            final ChunkState state = this.getOrLoadChunkState(key, chunkX, chunkZ);
            return state.exists ? state.data.getNms(type) : null;
        }
    }

    public void writeChunk(final StorageType type, final int chunkX, final int chunkZ, final @Nullable CompoundTag data) throws IOException {
        if (this.closed) {
            return;
        }
        final long key = ChunkPos.pack(chunkX, chunkZ);
        synchronized (this.chunkLock(key)) {
            if (this.closed) {
                return;
            }
            final ChunkState state = this.getOrLoadChunkState(key, chunkX, chunkZ);
            try {
                state.data.applyNms(type, data);
            } catch (final RuntimeException ex) {
                throw new IOException("Failed to process " + type + " data for chunk (" + chunkX + ", " + chunkZ + ")", ex);
            }
            try {
                this.instance.writeChunk(chunkX, chunkZ, state.data);
            } catch (final IOException ex) {
                throw ex;
            } catch (final RuntimeException ex) {
                throw new IOException("World format '" + this.format.key() + "' failed to write chunk (" + chunkX + ", " + chunkZ + ")", ex);
            }
            state.exists = true;
        }
    }

    private ChunkState getOrLoadChunkState(final long key, final int chunkX, final int chunkZ) throws IOException {
        ChunkState state = this.chunkCache.get(key);
        if (state != null) {
            return state;
        }
        final ServerLevel level = this.level;
        if (level == null) {
            throw new IllegalStateException("World format session for dimension " + this.dimension.identifier() + " is not attached to a level");
        }
        PaperWorldFormatChunkData data = new PaperWorldFormatChunkData(level, chunkX, chunkZ);
        final boolean exists;
        try {
            exists = this.instance.readChunk(chunkX, chunkZ, data);
        } catch (final IOException ex) {
            throw ex;
        } catch (final RuntimeException ex) {
            throw new IOException("World format '" + this.format.key() + "' failed to read chunk (" + chunkX + ", " + chunkZ + ")", ex);
        }
        if (!exists) {
            data = new PaperWorldFormatChunkData(level, chunkX, chunkZ);
        }
        state = new ChunkState(data, exists);
        this.chunkCache.put(key, state);
        return state;
    }

    private Object chunkLock(final long key) {
        return this.chunkLocks.computeIfAbsent(key, ignored -> new Object());
    }

    public void onWorldLoaded(final World world) {
        try {
            this.instance.onWorldLoaded(world);
        } catch (final IOException | RuntimeException ex) {
            throw new RuntimeException("World format '" + this.format().key() + "' failed to initialize world '" + world.getName() + "'", ex);
        }
    }

    public static void attach(final ServerLevel level, final PaperWorldFormatSession session) {
        session.level = level;
        try {
            Class.forName(MOONRISE_ADAPTER).getMethod("attach", ServerLevel.class, PaperWorldFormatSession.class).invoke(null, level, session);
        } catch (ClassNotFoundException _) {
            // Moonrise is not applied; vanilla SimpleRegionStorage hooks handle chunk I/O.
        } catch (final ReflectiveOperationException ex) {
            throw new RuntimeException("Failed to attach custom world format storage", unwrap(ex));
        }
    }

    public static void flush(final ServerLevel level) {
        try {
            Class.forName(MOONRISE_ADAPTER).getMethod("flush", ServerLevel.class).invoke(null, level);
        } catch (ClassNotFoundException _) {
            // Moonrise is not applied; vanilla storage writes are synchronous.
        } catch (final ReflectiveOperationException ex) {
            throw new RuntimeException("Failed to flush custom world format storage", unwrap(ex));
        }
    }

    private static Throwable unwrap(final ReflectiveOperationException ex) {
        return ex instanceof InvocationTargetException invocation && invocation.getCause() != null ? invocation.getCause() : ex;
    }

    public void save(final ServerLevel level) {
        if (this.closed) {
            return;
        }
        flush(level);
        this.chunkCache.clear();
        try {
            this.instance.save(level.getWorld());
        } catch (final Throwable thr) {
            LOGGER.error("Failed to save world '{}' in format '{}'", level.getWorld().getName(), this.format().key(), thr);
        }
    }

    // Stops forwarding chunk I/O and closes the plugin-owned format instance without detaching
    // this session from active storage routing. Called before plugins are disabled on shutdown.
    public void shutdown() {
        synchronized (this) {
            if (this.closed) {
                return;
            }
            this.closed = true;
        }
        try {
            this.instance.close();
        } catch (final Throwable thr) {
            LOGGER.error("Failed to close world format instance for format '{}'", this.format().key(), thr);
        }
    }

    public void close() {
        this.shutdown();
        ACTIVE_INSTANCES.remove(this.dimension, this);
        synchronized (this) {
            if (this.cleanedUp) {
                return;
            }
            this.cleanedUp = true;
        }
        this.chunkCache.clear();
        this.chunkLocks.clear();
        try {
            this.storageAccess.close();
        } catch (final IOException ex) {
            LOGGER.error("Failed to close world format storage access for format '{}'", this.format().key(), ex);
        }
    }

    public enum StorageType {
        CHUNK,
        ENTITY,
        POI
    }

    private static final class ChunkState {
        private final PaperWorldFormatChunkData data;
        private boolean exists;

        private ChunkState(final PaperWorldFormatChunkData data, final boolean exists) {
            this.data = data;
            this.exists = exists;
        }
    }

    public static final class ChunkStorage implements ChunkScanAccess {
        private final PaperWorldFormatSession instance;
        private final StorageType type;

        private ChunkStorage(final PaperWorldFormatSession instance, final StorageType type) {
            this.instance = instance;
            this.type = type;
        }

        public @Nullable CompoundTag read(final int chunkX, final int chunkZ) throws IOException {
            return this.instance.readChunk(this.type, chunkX, chunkZ);
        }

        public void write(final int chunkX, final int chunkZ, final @Nullable CompoundTag data) throws IOException {
            this.instance.writeChunk(this.type, chunkX, chunkZ, data);
        }

        @Override
        public CompletableFuture<Void> scanChunk(final ChunkPos pos, final StreamTagVisitor visitor) {
            return CompletableFuture.runAsync(() -> {
                try {
                    final CompoundTag tag = this.read(pos.x(), pos.z());
                    if (tag != null) {
                        tag.acceptAsRoot(visitor);
                    }
                } catch (final IOException ex) {
                    throw new CompletionException(ex);
                }
            }, Util.backgroundExecutor());
        }
    }

    private record WorldFormatInstanceContextImpl<O>(
        NamespacedKey formatKey,
        NamespacedKey worldKey,
        String worldName,
        World.Environment environment,
        int minHeight,
        int maxHeight,
        long seed,
        boolean generateStructures,
        boolean bonusChest,
        boolean hardcore,
        @Nullable O options
    ) implements WorldFormatInstanceContext<O> {

        @Override
        public CompoundBinaryTag upgradeEntityNbt(final CompoundBinaryTag tag) {
            return this.upgradeEntityNbt(tag, currentDataVersionOrTag(tag));
        }

        @Override
        public CompoundBinaryTag upgradeEntityNbt(final CompoundBinaryTag tag, final int dataVersion) {
            return PaperWorldFormatNbt.upgradeEntity(tag, dataVersion);
        }

        @Override
        public CompoundBinaryTag upgradeBlockEntityNbt(final CompoundBinaryTag tag) {
            return this.upgradeBlockEntityNbt(tag, currentDataVersionOrTag(tag));
        }

        @Override
        public CompoundBinaryTag upgradeBlockEntityNbt(final CompoundBinaryTag tag, final int dataVersion) {
            return PaperWorldFormatNbt.upgradeBlockEntity(tag, dataVersion);
        }

        private static int currentDataVersionOrTag(final CompoundBinaryTag tag) {
            return tag.getInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
        }
    }

    private static final class NoSaveDataStorage extends SavedDataStorage {
        private NoSaveDataStorage(final Path dataFolder, final DataFixer fixerUpper, final HolderGetter.Provider registries) {
            super(dataFolder, fixerUpper, registries);
        }

        @Override
        public CompletableFuture<?> scheduleSave() {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void close() {
        }
    }
}
