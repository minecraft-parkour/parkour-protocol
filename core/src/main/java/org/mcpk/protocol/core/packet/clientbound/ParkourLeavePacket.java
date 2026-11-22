package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.ClientboundPacket;

/// Sent when a player leaves the parkour announced by the last [ParkourJoinPacket].
/// The client should stop tracking the run.
public final class ParkourLeavePacket implements ClientboundPacket {

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
  }

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
  }
}
