package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.model.BoundingBox;
import org.mcpk.protocol.core.model.DoubleVec3;
import org.mcpk.protocol.core.model.IntersectionType;
import org.mcpk.protocol.core.model.Split;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/// Sent when a player joins a parkour, describing the run the client should track.
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class ParkourJoinPacket implements ClientboundPacket {

  private String name;
  /// The parkour's difficulty in the server's own scale, e.g. `Hard` or `7/10`,
  /// or `null` if the server does not rate it.
  private @Nullable String difficulty;
  private DoubleVec3 startPosition;
  /// The splits between the start and the [#finish], in the order the client should display them.
  /// The player usually reaches them in this order, but clients should not rely on it.
  /// Empty if the parkour has none.
  private List<Split> splits;
  /// The split that finishes the parkour. Its personal best is the player's personal best on the whole parkour.
  private Split finish;

  @Override
  public void read(PacketReader reader) {
    this.name = reader.readString();
    this.difficulty = reader.readNullable(reader::readString);

    this.startPosition = readVec3(reader);
    this.splits = reader.readList(() -> readSplit(reader));
    this.finish = readSplit(reader);
  }

  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.name);
    writer.writeNullable(this.difficulty, writer::writeString);

    writeVec3(writer, this.startPosition);
    writer.writeCollection(this.splits, split -> writeSplit(writer, split));
    writeSplit(writer, this.finish);
  }

  private static Split readSplit(PacketReader reader) {
    return new Split(
      readBox(reader),
      readIntersectionType(reader),
      reader.readNullable(reader::readString),
      reader.readNullable(reader::readLong)
    );
  }

  private static void writeSplit(PacketWriter writer, Split split) {
    writeBox(writer, split.getBox());
    writer.writeVarInt(split.getIntersectionType().ordinal());
    writer.writeNullable(split.getName(), writer::writeString);
    writer.writeNullable(split.getPersonalBest(), writer::writeLong);
  }

  private static IntersectionType readIntersectionType(PacketReader reader) {
    int intersectionType = reader.readVarInt();
    IntersectionType[] types = IntersectionType.values();
    if (intersectionType < 0 || intersectionType >= types.length) {
      throw new MalformedPacketException("Unknown intersection type: " + intersectionType);
    }
    return types[intersectionType];
  }

  private static BoundingBox readBox(PacketReader reader) {
    return new BoundingBox(readVec3(reader), readVec3(reader));
  }

  private static void writeBox(PacketWriter writer, BoundingBox box) {
    writeVec3(writer, box.getMin());
    writeVec3(writer, box.getMax());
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
