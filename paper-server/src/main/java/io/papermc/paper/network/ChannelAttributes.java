package io.papermc.paper.network;

import io.netty.util.AttributeKey;
import org.jspecify.annotations.NullMarked;

/**
 * Internal API for channel attributes read by the server.
 */
@NullMarked
public final class ChannelAttributes {

    /**
     * The protocol version to use in the login key exchange, if different from the server's.
     * <p>
     * Clients sign the key exchange with their own protocol version, so this has to be set
     * if the version in the handshake packet has been changed.
     */
    public static final AttributeKey<Integer> KEY_EXCHANGE_PROTOCOL_VERSION = AttributeKey.valueOf("paper:key_exchange_protocol_version");

    private ChannelAttributes() {
    }
}
