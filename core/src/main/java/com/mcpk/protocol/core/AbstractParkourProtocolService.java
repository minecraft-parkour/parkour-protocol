package com.mcpk.protocol.core;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// Note: No abstraction layer to share handlers between server and client implementations to keep strong type safety.
//       on the registerHandler functions.
/// Entry point for interacting with the Parkour Protocol on a given [Side].
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractParkourProtocolService {

  protected final ParkourProtocol protocol = new ParkourProtocol();

  /// Represents the network side where the protocol service operates.
  private final Side side;

  /// Whether the protocol service has been initialized.
  @Getter
  protected boolean initialized;

  protected void ensurePacketFlow(Packet packet) {
    PacketFlow expected = this.side == Side.Server ? PacketFlow.S2C : PacketFlow.C2S;
    if (this.protocol.getExpectedFlow(packet.getClass()) != expected) {
      throw new IllegalArgumentException(
        "Packet " + packet.getClass().getSimpleName() + " is not expected to be sent from " + this.side);
    }
  }

  protected void ensureInitialized() {
    if (!this.initialized) {
      throw new IllegalStateException("ParkourProtocolService is not initialized");
    }
  }

  protected void ensureNotInitialized() {
    if (this.initialized) {
      throw new IllegalStateException("ParkourProtocolService is already initialized");
    }
  }

  protected enum Side {
    Server, Client
  }
}
