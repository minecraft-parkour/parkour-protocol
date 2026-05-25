package com.mcpk.protocol.core.packet;

import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// TODO: This is just an example as of right now. Further fields and documentation are expected.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Data
public class ParkourJoinPacket implements Packet {

  private String name;

  @Override
  public void read(PacketReader reader) {
    this.name = reader.readString();
  }

  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.name);
  }
}
