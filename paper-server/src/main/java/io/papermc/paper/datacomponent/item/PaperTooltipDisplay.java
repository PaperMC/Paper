package io.papermc.paper.datacomponent.item;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.PaperDataComponentType;
import io.papermc.paper.registry.set.RegistryKeySet;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Registry;
import org.bukkit.craftbukkit.util.Handleable;

public record PaperTooltipDisplay(
    net.minecraft.world.item.component.TooltipDisplay impl
) implements TooltipDisplay, Handleable<net.minecraft.world.item.component.TooltipDisplay> {

    @Override
    public net.minecraft.world.item.component.TooltipDisplay getHandle() {
        return this.impl;
    }

    @Override
    public boolean splitLines() {
        return this.impl.splitLines();
    }

    @Override
    public boolean hideTooltip() {
        return this.impl.hideTooltip();
    }

    @Override
    public Set<DataComponentType> hiddenComponents() {
        return this.impl.hiddenComponents().stream()
            .map(PaperDataComponentType::minecraftToBukkit)
            .collect(Collectors.toCollection(ReferenceLinkedOpenHashSet::new));
    }

    @Override
    public Builder toBuilder() {
        return new BuilderImpl()
            .hideTooltip(this.hideTooltip())
            .hiddenComponents(this.hiddenComponents());
    }

    static final class BuilderImpl implements Builder {

        private final Set<DataComponentType> hiddenComponents = new ReferenceLinkedOpenHashSet<>();
        private boolean hideTooltip = false;
        private boolean splitLines = true;

        @Override
        public Builder splitLines(final boolean splitLines) {
            this.splitLines = splitLines;
            return this;
        }

        @Override
        public Builder hideTooltip(final boolean hide) {
            this.hideTooltip = hide;
            return this;
        }

        @Override
        public Builder addHiddenComponents(final DataComponentType... components) {
            this.hiddenComponents.addAll(Arrays.asList(components));
            return this;
        }

        @Override
        public Builder addHiddenComponents(final Set<DataComponentType> components) {
            this.hiddenComponents.addAll(components);
            return this;
        }

        @Override
        public Builder hiddenComponents(final Set<DataComponentType> components) {
            this.hiddenComponents.clear();
            this.hiddenComponents.addAll(components);
            return this;
        }

        @Override
        public Builder hiddenComponents(final RegistryKeySet<DataComponentType> components) {
            return this.hiddenComponents(components.values().stream().map(Registry.DATA_COMPONENT_TYPE::getOrThrow).collect(Collectors.toSet()));
        }

        @Override
        public TooltipDisplay build() {
            return new PaperTooltipDisplay(new net.minecraft.world.item.component.TooltipDisplay(
                this.splitLines,
                this.hideTooltip,
                this.hiddenComponents.stream().map(PaperDataComponentType::bukkitToMinecraft).collect(Collectors.toCollection(ReferenceLinkedOpenHashSet::new))
            ));
        }
    }
}
