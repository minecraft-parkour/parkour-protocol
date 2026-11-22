package org.mcpk.protocol.core.packet;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;

/// Anything that travels over the protocol's plugin channel.
///
/// Mods and plugins work with [Packet], which extends this interface. The handshake packets in
/// [org.mcpk.protocol.core.packet.handshake] implement only this interface, so the type system
/// keeps them out of the public sending and handler APIs, which accept [Packet] only.
public interface WirePacket {

  /// Reads packet data from the provided `reader`.
  void read(PacketReader reader);

  /// Writes packet data excluding the packet id to the provided `writer`.
  void write(PacketWriter writer);
}
