package com.mcpk.protocol.server.common;

import com.mcpk.protocol.core.packet.ServerboundPacket;

import java.util.UUID;

@FunctionalInterface
public interface PacketHandler<P extends ServerboundPacket> {

  /// Handles a packet received from a client.
  /// @param packet the received packet
  /// @param sender the UUID of the player who sent the packet
  void handle(P packet, UUID sender);
}
