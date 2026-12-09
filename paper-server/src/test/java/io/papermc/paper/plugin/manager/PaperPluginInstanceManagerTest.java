package io.papermc.paper.plugin.manager;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.papermc.paper.plugin.entrypoint.classloader.group.PaperPluginClassLoaderStorage;
import io.papermc.paper.plugin.provider.classloader.ConfiguredPluginClassLoader;
import io.papermc.paper.plugin.provider.classloader.PluginClassLoaderGroup;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

@Normal
class PaperPluginInstanceManagerTest {

    @Test
    void unregistersClassLoaderBeforeClosingIt() throws Exception {
        PaperPluginClassLoaderStorage storage = new PaperPluginClassLoaderStorage();
        ConfiguredPluginClassLoader classLoader = mock(ConfiguredPluginClassLoader.class);
        PluginClassLoaderGroup group = storage.registerOpenGroup(classLoader);
        when(classLoader.getGroup()).thenReturn(group);

        AtomicBoolean registeredWhenClosed = new AtomicBoolean(true);
        doAnswer(invocation -> {
            registeredWhenClosed.set(storage.getGlobalGroup().getClassLoaders().contains(classLoader));
            return null;
        }).when(classLoader).close();

        PaperPluginInstanceManager.unregisterAndCloseClassLoader(storage, classLoader);

        assertFalse(registeredWhenClosed.get(), "The classloader must be unregistered before it is closed");
    }
}
