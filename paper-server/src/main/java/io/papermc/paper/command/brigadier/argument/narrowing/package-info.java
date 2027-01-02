/**
 * Vanilla wrapped arguments no longer accept {@link net.minecraft.commands.CommandSourceStack} for their parse and suggestion methods since 26.4.
 * However, vanilla did not actually represent this change in the brigadier framework. Instead, this restriction was implemented purely via runtime
 * type assertions in vanillas command nodes for unknown reasons.
 * <p>
 * This means that the API arguments we expose via {@link ArgumentTypes} still claim to accept {@link io.papermc.paper.command.brigadier.CommandSourceStack} for
 * their parsing and suggestion logic, similar to brigadier.
 * Plugins trying to invoke these methods with a {@link net.minecraft.commands.CommandSourceStack} on a wrapped vanilla node promptly run into the aforementioned
 * runtime type assertion.
 * <p>
 * The argument type in this package wrap an existing {@link io.papermc.paper.command.brigadier.argument.VanillaArgumentProviderImpl.NativeWrapperArgumentType} and narrows incoming
 * {@link net.minecraft.commands.CommandSourceStack} contexts to {@link net.minecraft.commands.ParseContext} and
 * {@link net.minecraft.commands.suggestions.SuggestionContext} respectively.
 */
@NullMarked
package io.papermc.paper.command.brigadier.argument.narrowing;

import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.jspecify.annotations.NullMarked;
