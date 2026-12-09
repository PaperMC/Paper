package io.papermc.paper.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.PositionMoveRotation;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@Normal
public class ServerPlayerDismountTest {

    @Test
    public void dismountDoesNotTeleportAfterDisconnect() {
        final ServerPlayer player = Mockito.mock(ServerPlayer.class, Mockito.CALLS_REAL_METHODS);
        final ServerGamePacketListenerImpl connection = Mockito.mock(ServerGamePacketListenerImpl.class);
        player.connection = connection;
        Mockito.when(player.hasDisconnected()).thenReturn(true);

        player.dismountTo(1.0, 2.0, 3.0);

        Mockito.verify(connection, Mockito.never()).teleport(
            Mockito.any(PositionMoveRotation.class),
            Mockito.anySet(),
            Mockito.any(PlayerTeleportEvent.TeleportCause.class)
        );
    }

    @Test
    public void dismountTeleportsWhenConnected() {
        final ServerPlayer player = Mockito.mock(ServerPlayer.class, Mockito.CALLS_REAL_METHODS);
        final ServerGamePacketListenerImpl connection = Mockito.mock(ServerGamePacketListenerImpl.class);
        player.connection = connection;
        Mockito.when(player.hasDisconnected()).thenReturn(false);

        player.dismountTo(1.0, 2.0, 3.0);

        Mockito.verify(connection).teleport(
            Mockito.any(PositionMoveRotation.class),
            Mockito.anySet(),
            Mockito.eq(PlayerTeleportEvent.TeleportCause.DISMOUNT)
        );
    }
}
