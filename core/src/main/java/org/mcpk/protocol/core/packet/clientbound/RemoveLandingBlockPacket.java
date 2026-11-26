package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.NoArgsConstructor;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class RemoveLandingBlockPacket implements ClientboundPacket {

  @NonNull
  private UUID id;

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeUUID(this.id);
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.id = reader.readUUID();
  }
}
