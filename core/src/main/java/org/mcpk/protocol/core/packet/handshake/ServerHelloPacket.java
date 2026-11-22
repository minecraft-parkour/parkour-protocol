package org.mcpk.protocol.core.packet.handshake;

import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;

/// Sent by the server to start the handshake, once the client registered the protocol's
/// plugin channel via `minecraft:register`.
///
/// Registering the channel is how a client announces that it speaks the protocol. Only then
/// does every server platform deliver messages on the channel, so the server waits for it
/// instead of the client logging in on its own. The client answers with a [ClientLoginPacket].
public final class ServerHelloPacket implements WirePacket {

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
  }
}
