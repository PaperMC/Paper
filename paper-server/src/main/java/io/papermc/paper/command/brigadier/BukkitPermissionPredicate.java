package io.papermc.paper.command.brigadier;

import java.util.function.Predicate;
import net.minecraft.server.permissions.PermissionSetSupplier;

public record BukkitPermissionPredicate<PermissionSupplier extends PermissionSetSupplier>(
    String permission
) implements Predicate<PermissionSupplier> {

    @Override
    public boolean test(final PermissionSupplier permissionSupplier) {
        return permissionSupplier.hasBukkitPermission(permission);
    }

    public <NewPermissionSupplier extends PermissionSetSupplier> BukkitPermissionPredicate<NewPermissionSupplier> cast() {
        return (BukkitPermissionPredicate<NewPermissionSupplier>) this;
    }
}
