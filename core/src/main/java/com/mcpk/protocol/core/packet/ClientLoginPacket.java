package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import lombok.*;

/// Sent by a client to announce support for the ParkourProtocol.
///
/// This packet acts as the initial protocol handshake between the client and
/// the server. A client should send it before sending any other protocol-specific
/// packets. Once received and accepted by the server, the sender may be registered
/// as a protocol-capable player.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class ClientLoginPacket implements Packet {

  /// Identifies the client implementation, such as a mod name.
  private String clientIdentifier;
  /// Describes the version of the packet protocol spoken by the client
  private int protocolVersion;

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.clientIdentifier);
    writer.writeVarInt(this.protocolVersion);
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.clientIdentifier = reader.readString();
    this.protocolVersion = reader.readVarInt();
  }
}
