package org.bukkit.event.server;

import com.google.common.base.Preconditions;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Iterator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.UndefinedNullability;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.util.CachedServerIcon;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Called when a server list ping is coming in. Displayed players can be
 * checked and removed by {@link #iterator() iterating} over this event.
 * <br>
 * <b>Note:</b> The players in {@link #iterator()} will not be shown in the
 * server info if {@link Bukkit#getHideOnlinePlayers()} is {@code true}.
 */
@NullMarked
public class ServerListPingEvent extends ServerEvent implements Iterable<Player> {

    private static final int MAGIC_PLAYER_COUNT = Integer.MIN_VALUE;

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final String hostname;
    private final SocketAddress address;
    private final int numPlayers;
    private Component motd;
    private int maxPlayers;
    private @Nullable String contact;

    @ApiStatus.Internal
    @Deprecated(forRemoval = true)
    public ServerListPingEvent(final String hostname, final SocketAddress address, final String motd, final int numPlayers, final int maxPlayers) {
        super(true);
        Preconditions.checkArgument(numPlayers >= 0, "Cannot have negative number of players online", numPlayers);
        this.hostname = hostname;
        this.address = address;
        this.motd = LegacyComponentSerializer.legacySection().deserialize(motd);
        this.numPlayers = numPlayers;
        this.maxPlayers = maxPlayers;
    }

    @ApiStatus.Internal
    @Deprecated(forRemoval = true)
    protected ServerListPingEvent(final String hostname, final SocketAddress address, final String motd, final int maxPlayers) {
        super(true);
        this.numPlayers = MAGIC_PLAYER_COUNT;
        this.hostname = hostname;
        this.address = address;
        this.motd = LegacyComponentSerializer.legacySection().deserialize(motd);
        this.maxPlayers = maxPlayers;
    }

    @ApiStatus.Internal
    @Deprecated(forRemoval = true)
    public ServerListPingEvent(final InetAddress address, final Component motd, final int numPlayers, final int maxPlayers) {
        this("", new InetSocketAddress(address, 0), motd, numPlayers, maxPlayers, null);
    }

    @ApiStatus.Internal
    public ServerListPingEvent(final String hostname, final SocketAddress address, final Component motd, final int numPlayers, final int maxPlayers, final @Nullable String contact) {
        super(true);
        this.hostname = hostname;
        this.address = address;
        this.motd = motd;
        this.numPlayers = numPlayers;
        this.maxPlayers = maxPlayers;
        this.contact = contact;
    }

    @ApiStatus.Internal
    @Deprecated(forRemoval = true)
    protected ServerListPingEvent(final InetAddress address, final Component motd, final int maxPlayers) {
        this("", new InetSocketAddress(address, 0), motd, maxPlayers, null);
    }

    /*
     * This constructor is intended for implementations that provide the
     * {@link #iterator()} method, thus provided the {@link #getNumPlayers()}
     * count.
     */
    @ApiStatus.Internal
    protected ServerListPingEvent(final String hostname, final SocketAddress address, final Component motd, final int maxPlayers, final @Nullable String contact) {
        this.numPlayers = MAGIC_PLAYER_COUNT;
        this.hostname = hostname;
        this.address = address;
        this.motd = motd;
        this.maxPlayers = maxPlayers;
        this.contact = contact;
    }

    /**
     * Gets the hostname that the player used to connect to the server, or
     * blank if unknown
     *
     * @return The hostname
     */
    public String getHostname() {
        return this.hostname;
    }

    /**
     * Gets the socket address the ping is coming from.
     *
     * @return the socket address
     */
    @NotNull
    public SocketAddress getSocketAddress() {
        return this.address;
    }

    /**
     * Get the address the ping is coming from.
     *
     * @return the socket address, or the loopback address if the ping is
     * coming from a Unix domain socket
     */
    @NotNull
    public InetAddress getAddress() {
        if (this.address instanceof InetSocketAddress inet) return inet.getAddress();
        return InetAddress.getLoopbackAddress();
    }

    /**
     * Get the message of the day message.
     *
     * @return the message of the day
     */
    public @NotNull Component motd() {
        return this.motd;
    }

    /**
     * Change the message of the day message.
     *
     * @param motd the message of the day
     */
    public void motd(@NotNull Component motd) {
        this.motd = motd;
    }

    /**
     * Get the message of the day message.
     *
     * @return the message of the day
     * @deprecated in favour of {@link #motd()}
     */
    @NotNull
    @Deprecated
    public String getMotd() {
        return LegacyComponentSerializer.legacySection().serialize(this.motd);
    }

    /**
     * Change the message of the day message.
     *
     * @param motd the message of the day
     * @deprecated in favour of {@link #motd(Component)}
     */
    @Deprecated
    public void setMotd(@NotNull String motd) {
        this.motd = LegacyComponentSerializer.legacySection().deserialize(motd);
    }

    /**
     * Get the number of players sent.
     *
     * @return the number of players
     */
    public int getNumPlayers() {
        int numPlayers = this.numPlayers;
        if (numPlayers == MAGIC_PLAYER_COUNT) {
            numPlayers = 0;
            for (@SuppressWarnings("unused") final Player player : this) {
                numPlayers++;
            }
        }
        return numPlayers;
    }

    /**
     * Get the maximum number of players sent.
     *
     * @return the maximum number of players
     */
    public int getMaxPlayers() {
        return this.maxPlayers;
    }

    /**
     * Set the maximum number of players sent.
     *
     * @param maxPlayers the maximum number of player
     */
    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    /**
     * Gets whether the server needs to send a preview of the chat to the
     * client.
     *
     * @return {@code true} if chat preview is enabled, {@code false} otherwise
     * @deprecated chat previews have been removed
     */
    @Contract("-> false")
    @Deprecated(since = "1.19.3", forRemoval = true)
    public boolean shouldSendChatPreviews() {
        return false;
    }

    /**
     * Sets the server-icon sent to the client.
     *
     * @param icon the icon to send to the client
     * @throws IllegalArgumentException if the {@link CachedServerIcon} is not
     *     created by the caller of this event; {@code null} may be accepted for some
     *     implementations
     * @throws UnsupportedOperationException if the caller of this event does
     *     not support setting the server icon
     */
    public void setServerIcon(@UndefinedNullability("implementation dependent") CachedServerIcon icon) throws IllegalArgumentException, UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }

    /**
     * Gets the contact information for the server.
     *
     * @return the contact information, or {@code null} if not set
     */
    public @Nullable String getContact() {
        return this.contact;
    }

    /**
     * Sets the contact information for the server.
     *
     * @param contact the contact information, or {@code null} to unset
     */
    public void setContact(@Nullable String contact) {
        this.contact = contact;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Calling the {@link Iterator#remove()} method will force that particular
     * player to not be displayed on the player list, decrease the size
     * returned by {@link #getNumPlayers()}, and will not be returned again by
     * any new iterator.
     * <br>
     * <b>Note:</b> The players here will not be shown in the server info if
     * {@link Bukkit#getHideOnlinePlayers()} is {@code true}.
     *
     * @throws UnsupportedOperationException if the caller of this event does
     *     not support removing players
     * @deprecated the Iterable interface will be removed at some point
     */
    @NotNull
    @Override
    @Deprecated(forRemoval = true, since = "1.20.6")
    public Iterator<Player> iterator() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
