package io.papermc.paper.configuration.mapping;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method of a {@link io.papermc.paper.configuration.ConfigurationPart} that applies its loaded values
 * to the running server or process. It runs when configurations are loaded for the running server, after the
 * {@link PostLoad} methods.<
 *
 * <p>It takes either no parameters, or a single {@link net.minecraft.server.MinecraftServer}.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SideEffect {
}
