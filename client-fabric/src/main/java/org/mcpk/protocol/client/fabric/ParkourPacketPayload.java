package org.mcpk.protocol.client.fabric;

import org.mcpk.protocol.core.ParkourProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Objects;

/// The [CustomPacketPayload] carrying serialized parkour protocol packets over the dedicated plugin channel.
///
/// @param data the serialized packet bytes, as produced by [ParkourProtocol#serialize]
public record ParkourPacketPayload(byte[] data) implements CustomPacketPayload {

  public static final CustomPacketPayload.Type<ParkourPacketPayload> TYPE =
    new CustomPacketPayload.Type<>(Objects.requireNonNull(Identifier.tryParse(ParkourProtocol.MESSENGER_CHANNEL)));

  public static final StreamCodec<FriendlyByteBuf, ParkourPacketPayload> CODEC = CustomPacketPayload.codec(
    (payload, buf) -> buf.writeBytes(payload.data),
    buf -> {
      byte[] data = new byte[buf.readableBytes()];
      buf.readBytes(data);
      return new ParkourPacketPayload(data);
    }
  );

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
