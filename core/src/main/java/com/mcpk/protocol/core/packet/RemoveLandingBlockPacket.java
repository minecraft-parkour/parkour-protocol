package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class RemoveLandingBlockPacket implements Packet {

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
