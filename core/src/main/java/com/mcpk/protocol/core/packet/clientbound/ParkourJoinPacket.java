package com.mcpk.protocol.core.packet.clientbound;

import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;
import com.mcpk.protocol.core.model.BoundingBox;
import com.mcpk.protocol.core.model.DoubleVec3;
import com.mcpk.protocol.core.model.IntersectionType;
import com.mcpk.protocol.core.model.Split;
import com.mcpk.protocol.core.packet.ClientboundPacket;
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
  /// The box the player has to reach to finish the parkour.
  private BoundingBox finish;
  /// Determines when the player counts as having reached the [#finish] box.
  private IntersectionType intersectionType;
  /// The player's personal best on this parkour in ticks, or `null` if they have not finished it yet.
  private @Nullable Long personalBest;

  @Override
  public void read(PacketReader reader) {
    this.name = reader.readString();
    this.difficulty = reader.readNullable(reader::readString);

    this.startPosition = readVec3(reader);
    this.splits = reader.readList(() -> new Split(
      readBox(reader),
      readIntersectionType(reader),
      reader.readNullable(reader::readString),
      reader.readNullable(reader::readLong)
    ));
    this.finish = readBox(reader);
    this.intersectionType = readIntersectionType(reader);

    this.personalBest = reader.readNullable(reader::readLong);
  }

  @Override
  public void write(PacketWriter writer) {
    writer.writeString(this.name);
    writer.writeNullable(this.difficulty, writer::writeString);

    writeVec3(writer, this.startPosition);
    writer.writeCollection(this.splits, split -> {
      writeBox(writer, split.getBox());
      writer.writeVarInt(split.getIntersectionType().ordinal());
      writer.writeNullable(split.getName(), writer::writeString);
      writer.writeNullable(split.getPersonalBest(), writer::writeLong);
    });
    writeBox(writer, this.finish);
    writer.writeVarInt(this.intersectionType.ordinal());

    writer.writeNullable(this.personalBest, writer::writeLong);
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
