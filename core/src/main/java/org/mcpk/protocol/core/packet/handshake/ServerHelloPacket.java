package org.mcpk.protocol.core.packet.handshake;

import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import lombok.*;

/// Sent by the server to start the handshake, once the client registered the protocol's
/// plugin channel via `minecraft:register`.
///
/// Registering the channel is how a client announces that it speaks the protocol. Only then
/// does every server platform deliver messages on the channel, so the server waits for it
/// instead of the client logging in on its own. The client answers with a [ClientLoginPacket].
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ServerHelloPacket implements WirePacket {

  /// The newest version of the protocol spoken by the server.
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
