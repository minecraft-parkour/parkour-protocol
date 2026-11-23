package org.mcpk.protocol.core.packet.handshake;

import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import lombok.*;

/// The client's answer to a [ServerHelloPacket], announcing the protocol version it speaks.
/// The client sends it before any other protocol-specific packet. If the server supports the
/// version, the sender is registered as a protocol-capable player and the server answers with
/// a [ServerLoginResultPacket].
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ClientLoginPacket implements WirePacket {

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
