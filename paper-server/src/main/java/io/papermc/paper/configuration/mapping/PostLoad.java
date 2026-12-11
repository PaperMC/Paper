package io.papermc.paper.configuration.mapping;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method of a {@link io.papermc.paper.configuration.ConfigurationPart} that computes state from its
 * loaded values. It runs after every load, including when configurations are only generated or exported,
 * so it must not affect anything outside the configuration.
 *
 * <p>It takes either no parameters, or a single {@link net.minecraft.core.RegistryAccess}.
 * Use {@link SideEffect} to apply values to the running server.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PostLoad {
}
