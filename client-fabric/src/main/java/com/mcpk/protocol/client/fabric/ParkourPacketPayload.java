package com.mcpk.protocol.client.fabric;

import com.mcpk.protocol.core.ParkourProtocol;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.Objects;

/// The [CustomPayload] carrying serialized parkour protocol packets over the dedicated plugin channel.
///
/// @param data the serialized packet bytes, as produced by [ParkourProtocol#serialize]
public record ParkourPacketPayload(byte[] data) implements CustomPayload {

  public static final CustomPayload.Id<ParkourPacketPayload> ID =
    new CustomPayload.Id<>(Objects.requireNonNull(Identifier.tryParse(ParkourProtocol.MESSENGER_CHANNEL)));

  public static final PacketCodec<PacketByteBuf, ParkourPacketPayload> CODEC = CustomPayload.codecOf(
    (payload, buf) -> buf.writeBytes(payload.data),
    buf -> {
      byte[] data = new byte[buf.readableBytes()];
      buf.readBytes(data);
      return new ParkourPacketPayload(data);
    }
  );

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
