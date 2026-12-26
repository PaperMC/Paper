package io.papermc.paper.configuration;

import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldDataConfiguration;

/**
 * Loads the registries for generating the default configurations without a world,
 * like for {@code --initSettings}.
 *
 * <p>Only the built-in data packs are loaded. The world itself as well as its own datapacks are not loaded.</p>
 */
public final class StandaloneRegistries {

    private StandaloneRegistries() {
    }

    /**
     * Loads the registries from the built-in data packs, with their tags and item components bound.
     * {@link net.minecraft.server.Bootstrap} must have run.
     *
     * @return registry access
     */
    public static RegistryAccess load() {
        final PackRepository packRepository = ServerPacksSource.createVanillaTrustedRepository();
        final WorldDataConfiguration dataConfiguration = MinecraftServer.configurePackRepository(packRepository, WorldDataConfiguration.DEFAULT, true, false);
        try (final MultiPackResourceManager resourceManager = new MultiPackResourceManager(PackType.SERVER_DATA, packRepository.openAllSelected())) {
            LayeredRegistryAccess<RegistryLayer> layers = RegistryLayer.createRegistryAccess();
            final List<Registry.PendingTags<?>> pendingTags = TagLoader.loadTagsForExistingRegistries(resourceManager, layers.getLayer(RegistryLayer.STATIC));

            final List<HolderLookup.RegistryLookup<?>> staticLookups = TagLoader.buildUpdatedLookups(layers.getAccessForLoading(RegistryLayer.WORLD), pendingTags);
            final RegistryAccess.Frozen worldRegistries = RegistryDataLoader.load(resourceManager, staticLookups, RegistryDataLoader.WORLD_REGISTRIES, Util.backgroundExecutor(), ReloadableRegistrarEvent.Cause.INITIAL).join();
            layers = layers.replaceFrom(RegistryLayer.WORLD, worldRegistries);

            final List<HolderLookup.RegistryLookup<?>> worldLookups = Stream.concat(staticLookups.stream(), worldRegistries.listRegistries()).toList();
            final RegistryAccess.Frozen dimensionRegistries = RegistryDataLoader.load(resourceManager, worldLookups, RegistryDataLoader.DIMENSION_REGISTRIES, Util.backgroundExecutor(), ReloadableRegistrarEvent.Cause.INITIAL).join();
            layers = layers.replaceFrom(RegistryLayer.DIMENSIONS, dimensionRegistries);

            ReloadableServerResources.loadResources(
                resourceManager, layers, pendingTags, dataConfiguration.enabledFeatures(), Commands.CommandSelection.DEDICATED,
                LevelBasedPermissionSet.ALL_PERMISSIONS, Util.backgroundExecutor(), Runnable::run, ReloadableRegistrarEvent.Cause.INITIAL
            ).join().updateComponentsAndStaticRegistryTags();
            return layers.compositeAccess();
        }
    }
}
