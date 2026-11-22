package org.mcpk.protocol.client.common;

import org.mcpk.protocol.core.packet.ClientboundPacket;

@FunctionalInterface
public interface PacketHandler<P extends ClientboundPacket> {

  /// Handles a packet received from the server.
  /// @param packet the received packet
  void handle(P packet);
}
