package com.mcpk.protocol.core;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

// Note: No abstraction layer to share handlers between server and client implementations to keep strong type safety
//       on the registerHandler functions.
/// Entry point for interacting with the Parkour Protocol on a given [Side].
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractParkourProtocolService {

  protected final ParkourProtocol protocol = new ParkourProtocol();

  /// Represents the network side where the protocol service operates.
  private final Side side;

  /// @return the logger backed by the platform's logging system
  protected abstract ProtocolLogger logger();

  protected void ensurePacketFlow(WirePacket packet) {
    PacketFlow expected = this.side == Side.Server ? PacketFlow.S2C : PacketFlow.C2S;
    if (this.protocol.getExpectedFlow(packet.getClass()) != expected) {
      throw new IllegalArgumentException(
        "Packet " + packet.getClass().getSimpleName() + " is not expected to be sent from " + this.side);
    }
  }

  protected enum Side {
    Server, Client
  }
}
