package io.papermc.paper.configuration.transformation.world;

import com.mojang.logging.LogUtils;
import io.leangen.geantyref.TypeToken;
import io.papermc.paper.configuration.Configurations;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;
import org.spongepowered.configurate.transformation.TransformAction;

import static org.spongepowered.configurate.NodePath.path;

public final class StructureSeedsGeneration implements TransformAction {

    public static final String STRUCTURE_SEEDS_KEY = "structure-seeds";
    public static final String GENERATE_KEY = "generate-random-seeds-for-all";
    public static final String STRUCTURE_SETS_KEY = "structure-sets";

    private static final Logger LOGGER = LogUtils.getClassLogger();
    private static final TypeToken<Reference2LongMap<Holder<StructureSet>>> MAP_TYPE = new TypeToken<>() {};

    private final Identifier worldKey;
    private final RegistryAccess registryAccess;

    private StructureSeedsGeneration(final Identifier worldKey, final RegistryAccess registryAccess) {
        this.worldKey = worldKey;
        this.registryAccess = registryAccess;
    }

    @Override
    public Object @Nullable [] visitPath(final NodePath path, final ConfigurationNode value) throws ConfigurateException {
        final ConfigurationNode setsNode = value.node(STRUCTURE_SEEDS_KEY, STRUCTURE_SETS_KEY);
        final Reference2LongMap<Holder<StructureSet>> seeds = Objects.requireNonNullElseGet(setsNode.get(MAP_TYPE), Reference2LongOpenHashMap::new);
        final Random random = new SecureRandom();
        final int[] generated = {0};
        this.registryAccess.lookupOrThrow(Registries.STRUCTURE_SET).listElements().forEach(holder -> {
            if (seeds.containsKey(holder)) {
                return;
            }

            // Strongholds are seeded with a long, the other placements use an int salt
            if (holder.value().placement() instanceof ConcentricRingsStructurePlacement) {
                seeds.put(holder, random.nextLong());
            } else if (holder.value().placement() instanceof RandomSpreadStructurePlacement) {
                seeds.put(holder, random.nextInt());
            } else {
                return;
            }
            generated[0]++;
        });
        if (generated[0] > 0) {
            LOGGER.info("Generated {} random structure seeds for {}", generated[0], this.worldKey);
            setsNode.raw(null);
            setsNode.set(MAP_TYPE, seeds);
        }
        return null;
    }

    public static void apply(final ConfigurationTransformation.Builder builder, final Configurations.ContextMap contextMap, final ConfigurationNode defaultsNode) {
        if (defaultsNode.node(STRUCTURE_SEEDS_KEY, GENERATE_KEY).getBoolean(false)) {
            builder.addAction(path(), new StructureSeedsGeneration(contextMap.require(Configurations.WORLD_KEY), contextMap.require(Configurations.REGISTRY_ACCESS)));
        }
    }
}
