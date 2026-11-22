package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/// Revokes a permission for the rest of the current session.
/// Only valid within a session started by a [ServerLoginPacket].
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class RevokePermissionPacket implements ClientboundPacket {

  private String permission;

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.permission = reader.readString();
  }

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeString(permission);
  }
}
