package com.destroystokyo.paper.network;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.entity.Player;
import org.bukkit.util.CachedServerIcon;

import javax.annotation.Nullable;

class PaperServerListPingEventImpl extends PaperServerListPingEvent {

    private final MinecraftServer server;

    PaperServerListPingEventImpl(
        final MinecraftServer server,
        final StatusClient client,
        final int protocolVersion,
        final @Nullable CachedServerIcon icon,
        final String contact
    ) {
        super(client, server.motd(), server.getPlayerCount(), server.getMaxPlayers(),
                server.getServerModName() + ' ' + server.getServerVersion(), protocolVersion, icon, contact);
        this.server = server;
    }

    @Override
    protected final Object[] getOnlinePlayers() {
        return this.server.getPlayerList().getPlayers().toArray();
    }

    @Override
    protected final Player getBukkitPlayer(Object player) {
        return ((ServerPlayer) player).getBukkitEntity();
    }

}
