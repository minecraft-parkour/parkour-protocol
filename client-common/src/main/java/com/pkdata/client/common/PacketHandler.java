package com.pkdata.client.common;

import com.pkdata.core.Packet;

@FunctionalInterface
public interface PacketHandler<P extends Packet> {

  /// Handles a packet received from the server.
  /// @param packet the received packet
  void handle(P packet);
}
