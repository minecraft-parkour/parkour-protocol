package com.mcpk.protocol.core.packet.clientbound;

import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import com.mcpk.protocol.core.model.BoundingBox;
import com.mcpk.protocol.core.model.DoubleVec3;
import com.mcpk.protocol.core.model.IntersectionType;
import com.mcpk.protocol.core.packet.ClientboundPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/// Sent when a player joins a parkour, describing the run the client should track.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ParkourJoinPacket implements ClientboundPacket {

  private String name;
  private DoubleVec3 startPosition;
  /// The box the player has to reach to finish the parkour.
  private BoundingBox finish;
  /// Determines when the player counts as having reached the [#finish] box.
  private IntersectionType intersectionType;
  /// The player's personal best on this parkour in ticks, or `null` if they have not finished it yet.
  private @Nullable Long personalBest;

  @Override
  public void read(PacketReader reader) {
    this.name = reader.readString();

    this.startPosition = readVec3(reader);
    this.finish = new BoundingBox(readVec3(reader), readVec3(reader));

    int intersectionType = reader.readVarInt();
    IntersectionType[] modes = IntersectionType.values();
    if (intersectionType < 0 || intersectionType >= modes.length) {
      throw new MalformedPacketException("Unknown intersection type: " + intersectionType);
    }
    this.intersectionType = modes[intersectionType];

    this.personalBest = reader.readNullable(reader::readLong);
  }

  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.name);

    writeVec3(writer, this.startPosition);
    writeVec3(writer, this.finish.getMin());
    writeVec3(writer, this.finish.getMax());

    writer.writeVarInt(this.intersectionType.ordinal());

    writer.writeNullable(this.personalBest, writer::writeLong);
  }

  private static DoubleVec3 readVec3(PacketReader reader) {
    return new DoubleVec3(reader.readDouble(), reader.readDouble(), reader.readDouble());
  }

  private static void writeVec3(PacketWriter writer, DoubleVec3 vec) {
    writer.writeDouble(vec.getX());
    writer.writeDouble(vec.getY());
    writer.writeDouble(vec.getZ());
  }
}
