package com.pkdata.server.common;

import com.pkdata.core.Packet;

import java.util.UUID;

@FunctionalInterface
public interface PacketHandler<P extends Packet> {

  /// Handles a packet received from a client.
  /// @param packet the received packet
  /// @param sender the UUID of the player who sent the packet
  void handle(P packet, UUID sender);
}
