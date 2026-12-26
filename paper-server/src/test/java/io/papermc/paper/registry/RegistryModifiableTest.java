package io.papermc.paper.registry;

import io.papermc.paper.registry.entry.RegistryEntry;
import io.papermc.paper.registry.entry.RegistryEntryMeta;
import java.util.stream.Stream;
import org.bukkit.support.environment.AllFeatures;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ensures that the {@link RegistryElement.Modifiable} marker on API types (which gates the
 * registry modification API at compile time) matches the server's actual support.
 */
@AllFeatures
class RegistryModifiableTest {

    static Stream<RegistryEntryMeta.ServerSide<?, ?>> registries() {
        return PaperRegistries.REGISTRY_ENTRIES.stream()
            .map(RegistryEntry::meta)
            .filter(RegistryEntryMeta.ServerSide.class::isInstance)
            .map(meta -> (RegistryEntryMeta.ServerSide<?, ?>) meta);
    }

    @ParameterizedTest
    @MethodSource("registries")
    void testModifiableMarker(final RegistryEntryMeta.ServerSide<?, ?> meta) {
        final boolean supportsModification = meta.modificationApiSupport() != RegistryEntryMeta.RegistryModificationApiSupport.NONE;
        final boolean hasMarker = RegistryElement.Modifiable.class.isAssignableFrom(meta.classToPreload());
        assertEquals(supportsModification, hasMarker, () -> meta.classToPreload().getName() + " (" + meta.apiKey() + ") "
            + (supportsModification ? "supports the registry modification API but does not implement " : "does not support the registry modification API but implements ")
            + RegistryElement.Modifiable.class.getName());
    }
}
