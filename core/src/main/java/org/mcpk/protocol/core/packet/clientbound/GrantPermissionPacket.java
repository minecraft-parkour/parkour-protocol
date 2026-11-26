package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.NoArgsConstructor;

/// Grants a permission for the rest of the current session.
/// A permission is an arbitrary string, namespaced under the mod's or server's own namespace, e.g. `mymod:fly`.
/// The `parkour` namespace is reserved for the commonly used permissions the protocol provides in [CommonPermissions].
///
/// Permissions describe what the server allows. The server cannot enforce them,
/// so they only bind clients that respect them.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class GrantPermissionPacket implements ClientboundPacket {

  @NonNull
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
