package org.bukkit.craftbukkit.entity;

import com.destroystokyo.paper.entity.CraftRangedEntity;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.entity.Frostbite;

public class CraftFrostbite extends CraftZombie implements Frostbite, CraftRangedEntity<net.minecraft.world.entity.monster.zombie.Frostbite> {

    public CraftFrostbite(final CraftServer server, final net.minecraft.world.entity.monster.zombie.Frostbite entity) {
        super(server, entity);
    }

    @Override
    public net.minecraft.world.entity.monster.zombie.Frostbite getHandle() {
        return (net.minecraft.world.entity.monster.zombie.Frostbite) this.entity;
    }
}
