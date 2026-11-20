package com.mcpk.protocol.core.packet;

/// A packet that mods and plugins can send and handle.
///
/// Every packet except the handshake is one, and each implements either [ClientboundPacket] or
/// [ServerboundPacket] to declare its direction. The handshake is performed by the libraries
/// themselves and its packets are plain [WirePacket]s.
public interface Packet extends WirePacket {
}
