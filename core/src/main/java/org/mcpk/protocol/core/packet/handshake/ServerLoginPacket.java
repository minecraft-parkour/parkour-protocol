package org.mcpk.protocol.core.packet.handshake;

import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;

/// Sent by the server in response to an accepted [ClientLoginPacket], completing the handshake.
///
/// This packet starts a protocol session. On receipt, the client discards all state
/// from any previous session. Every other server-to-client packet is only valid within
/// a session, so the server sends this packet before any other.
///
/// Because the server decides when a session begins, a client moved between backend
/// servers behind a proxy is reset as soon as the new backend completes the handshake.
public final class ServerLoginPacket implements WirePacket {

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
  }
}
