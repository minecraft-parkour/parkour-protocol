package com.mcpk.protocol.core;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// Note: No abstraction layer to share handlers between server and client implementations to keep strong type safety
//       on the registerHandler functions.
/// Entry point for interacting with the Parkour Protocol on either side.
///
/// Packet directions are part of the type system ([ClientboundPacket] and [ServerboundPacket]),
/// so each side's API only accepts the packets it may send and handle.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractParkourProtocolService {

  protected final ParkourProtocol protocol = new ParkourProtocol();

  /// @return the logger backed by the platform's logging system
  protected abstract ProtocolLogger logger();
}
