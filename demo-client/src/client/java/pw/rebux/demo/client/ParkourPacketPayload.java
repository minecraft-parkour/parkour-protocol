package pw.rebux.demo.client;

import com.mcpk.protocol.core.ParkourProtocol;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record ParkourPacketPayload(byte[] data) implements CustomPacketPayload {

  public static final Type<ParkourPacketPayload> TYPE = new Type<>(Identifier.parse(ParkourProtocol.MESSENGER_CHANNEL));
  public static final StreamCodec<FriendlyByteBuf, ParkourPacketPayload> CODEC = StreamCodec.ofMember(
    (payload, buf) -> buf.writeBytes(payload.data),
    buf -> {
      byte[] data = new byte[buf.readableBytes()];
      buf.readBytes(data);
      return new ParkourPacketPayload(data);
    }
  );

  static {
    PayloadTypeRegistry.playS2C().register(TYPE, ParkourPacketPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(TYPE, ParkourPacketPayload.CODEC);
  }

  @Override
  public @NonNull Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
