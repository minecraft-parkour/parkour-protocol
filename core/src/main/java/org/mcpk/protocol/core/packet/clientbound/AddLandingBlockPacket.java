package org.mcpk.protocol.core.packet.clientbound;

import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.mcpk.protocol.core.io.PacketReader;
import org.mcpk.protocol.core.io.PacketWriter;
import org.mcpk.protocol.core.model.BoundingBox;
import org.mcpk.protocol.core.model.DoubleVec3;
import org.mcpk.protocol.core.model.LandingBlockMode;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class AddLandingBlockPacket implements ClientboundPacket {

  /// The unique identifier of the landing block.
  /// Should be persisted by the client, so the server can remove it later on.
  private UUID id;
  private BoundingBox boundingBox;
  private LandingBlockMode mode;

  /// {@inheritDoc}
  @Override
  public void write(PacketWriter writer) {
    writer.writeUUID(this.id);

    writer.writeDouble(this.boundingBox.getMin().getX());
    writer.writeDouble(this.boundingBox.getMin().getY());
    writer.writeDouble(this.boundingBox.getMin().getZ());

    writer.writeDouble(this.boundingBox.getMax().getX());
    writer.writeDouble(this.boundingBox.getMax().getY());
    writer.writeDouble(this.boundingBox.getMax().getZ());

    writer.writeVarInt(this.mode.ordinal());
  }

  /// {@inheritDoc}
  @Override
  public void read(PacketReader reader) {
    this.id = reader.readUUID();

    this.boundingBox = new BoundingBox(
      new DoubleVec3(reader.readDouble(), reader.readDouble(), reader.readDouble()),
      new DoubleVec3(reader.readDouble(), reader.readDouble(), reader.readDouble())
    );

    int mode = reader.readVarInt();
    LandingBlockMode[] modes = LandingBlockMode.values();
    if (mode < 0 || mode >= modes.length) {
      throw new MalformedPacketException("Unknown landing block mode: " + mode);
    }
    this.mode = modes[mode];
  }
}
