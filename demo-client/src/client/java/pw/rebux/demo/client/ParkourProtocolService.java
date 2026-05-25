package pw.rebux.demo.client;

import com.mcpk.protocol.client.common.AbstractClientParkourProtocolService;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.core.Packet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ParkourProtocolService extends AbstractClientParkourProtocolService {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  public static void init(String clientIdentifier) {
    INSTANCE.ensureNotInitialized();
    INSTANCE.setup(clientIdentifier);
  }

  public static ParkourProtocolService get() {
    INSTANCE.ensureInitialized();
    return INSTANCE;
  }

  @Override
  public void sendPacket(Packet packet) {
    this.ensurePacketFlow(packet);

    byte[] data = this.protocol.serialize(packet);
    ClientPlayNetworking.send(new ParkourPacketPayload(data));
  }

  private void setup(String clientIdentifier) {
    ClientPlayNetworking.registerGlobalReceiver(ParkourPacketPayload.TYPE, this::handleReceive);
    ClientPlayConnectionEvents.JOIN.register((listener, sender, server) ->
      this.sendPacket(new ClientLoginPacket(clientIdentifier, ParkourProtocol.VERSION)));

    this.initialized = true;
  }

  private void handleReceive(ParkourPacketPayload payload, ClientPlayNetworking.Context context) {
    Packet packet = this.protocol.deserialize(payload.data());
    this.handleIncoming(packet);
  }
}
