package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.ClientboundPacket;

/// Sent when a player leaves the current parkour.
/// If the player just switches courses, a [ParkourJoinPacket] should be sent instead.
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
