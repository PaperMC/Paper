package io.papermc.paper.datacomponent.item;

import io.papermc.paper.datacomponent.BuildableDataComponent;
import io.papermc.paper.datacomponent.DataComponentBuilder;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.registry.set.RegistryKeySet;
import java.util.Set;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

@ApiStatus.NonExtendable
public interface TooltipDisplay extends BuildableDataComponent<TooltipDisplay, TooltipDisplay.Builder> {

    /**
     * Returns a new builder for creating a TooltipDisplay.
     *
     * @return a builder
     */
    @Contract(value = "-> new", pure = true)
    static Builder tooltipDisplay() {
        return ItemComponentTypesBridge.bridge().tooltipDisplay();
    }

    boolean splitLines();

    boolean hideTooltip();

    Set<DataComponentType> hiddenComponents();

    /**
     * Builder for {@link TooltipDisplay}.
     */
    @ApiStatus.NonExtendable
    interface Builder extends DataComponentBuilder<TooltipDisplay> {

        @Contract(value = "_ -> this", mutates = "this")
        Builder splitLines(boolean splitLines);

        @Contract(value = "_ -> this", mutates = "this")
        Builder hideTooltip(boolean hide);

        @Contract(value = "_ -> this", mutates = "this")
        Builder addHiddenComponents(DataComponentType... components);

        @Contract(value = "_ -> this", mutates = "this")
        Builder addHiddenComponents(Set<DataComponentType> components);

        @Contract(value = "_ -> this", mutates = "this")
        Builder hiddenComponents(Set<DataComponentType> components);

        @Contract(value = "_ -> this", mutates = "this")
        Builder hiddenComponents(RegistryKeySet<DataComponentType> components);
    }
}
