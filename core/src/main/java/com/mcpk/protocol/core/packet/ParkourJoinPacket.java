package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import com.mcpk.protocol.core.model.DoubleVec3;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// TODO: This is just an example as of right now. Further fields and documentation are expected.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Data
public final class ParkourJoinPacket implements Packet {

  private String name;
  private DoubleVec3 startPosition;

  @Override
  public void read(PacketReader reader) {
    this.name = reader.readString();

    this.startPosition = new DoubleVec3(
      reader.readDouble(),
      reader.readDouble(),
      reader.readDouble()
    );
  }

  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.name);

    writer.writeDouble(this.startPosition.getX());
    writer.writeDouble(this.startPosition.getY());
    writer.writeDouble(this.startPosition.getZ());
  }
}
