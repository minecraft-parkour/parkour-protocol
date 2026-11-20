package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

/// Sent by the server in response to an accepted [ClientLoginPacket].
///
/// This packet starts a protocol session. On receipt, the client discards all state
/// from any previous session and adopts the state carried by this packet. Every other
/// server-to-client packet is only valid within a session, so the server sends this
/// packet before any other.
///
/// Because the server decides when a session begins, a client moved between backend
/// servers behind a proxy is reset as soon as the new backend completes the handshake.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ServerLoginPacket implements Packet {

  /// The permissions granted to the client at the start of the session.
  private Set<String> permissions;

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeCollection(this.permissions, writer::writeString);
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.permissions = reader.readSet(reader::readString);
  }
}
