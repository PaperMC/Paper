package io.papermc.paper.configuration;

import java.nio.file.Path;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import org.bukkit.support.RegistryHelper;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

@VanillaFeature
public class WorldSeedGenerationTest {

    @TempDir
    Path directory;

    @ParameterizedTest
    @CsvSource({"false, false", "true, false", "false, true", "true, true"})
    public void generatesSeedsIndependently(final boolean features, final boolean structures) throws ConfigurateException {
        final PaperConfigurations configurations = new PaperConfigurations(this.directory);
        final RegistryAccess.Frozen registries = RegistryHelper.registryAccess().freeze();
        final Configurations.ContextMap context = configurations.createDefaultContextMap(registries).build();
        final ConfigurationNode world = BasicConfigurationNode.root(configurations.createWorldConfigLoaderBuilder(context).defaultOptions());
        final ConfigurationNode defaults = BasicConfigurationNode.root();
        defaults.node("feature-seeds", "generate-random-seeds-for-all").set(features);
        defaults.node("structure-seeds", "generate-random-seeds-for-all").set(structures);

        final MinecraftServer server = Mockito.mock(MinecraftServer.class);
        Mockito.when(server.registryAccess()).thenReturn(registries);
        try (final MockedStatic<MinecraftServer> minecraft = Mockito.mockStatic(MinecraftServer.class)) {
            minecraft.when(MinecraftServer::getServer).thenReturn(server);
            configurations.applyDefaultsAwareWorldConfigTransformations(context, world, defaults);
            assertEquals(features, !world.node("feature-seeds", "features").childrenMap().isEmpty());
            assertEquals(structures, !world.node("structure-seeds", "structure-sets").childrenMap().isEmpty());

            final ConfigurationNode generated = world.copy();
            configurations.applyDefaultsAwareWorldConfigTransformations(context, world, defaults);
            assertEquals(generated.raw(), world.raw());
        }
    }
}
