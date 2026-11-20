package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import lombok.*;

/// Sent by a client to announce support for ParkourProtocol.
///
/// This packet acts as the initial protocol handshake between the client and
/// the server. A client should send it before sending any other protocol-specific
/// packets. Once received and accepted by the server, the sender is registered
/// as a protocol-capable player and the server answers with a [ServerLoginPacket].
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ClientLoginPacket implements Packet {

  /// Describes the version of the packet protocol spoken by the client
  private int protocolVersion;

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeVarInt(this.protocolVersion);
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.protocolVersion = reader.readVarInt();
  }
}
