package org.mcpk.protocol.client.fabric;

import org.mcpk.protocol.client.common.AbstractClientParkourProtocolService;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.core.packet.WirePacket;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.slf4j.LoggerFactory;

/// Fabric implementation of the client-side Parkour Protocol service.
///
/// This library owns the plugin channel, its global receiver, and the login handshake.
/// Consuming mods register their handlers through this facade:
///
/// ```java
/// ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet -> ...);
/// boolean macros = ParkourProtocolService.get().hasPermission(CommonPermissions.EXECUTE_MACROS);
/// ```
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("unused")
public final class ParkourProtocolService extends AbstractClientParkourProtocolService {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  private final ProtocolLogger logger = new Slf4jProtocolLogger(LoggerFactory.getLogger(ParkourProtocolService.class));

  /// @return the singleton service instance
  public static ParkourProtocolService get() {
    return INSTANCE;
  }

  @Override
  protected void dispatch(WirePacket packet) {
    ClientPlayNetworking.send(new ParkourPacketPayload(this.protocol.serialize(packet)));
  }

  static void setup() {
    ClientPlayNetworking.registerGlobalReceiver(ParkourPacketPayload.TYPE, INSTANCE::handleReceive);
    ClientPlayConnectionEvents.DISCONNECT.register(
      (handler, client) -> INSTANCE.endSession());
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  private void handleReceive(ParkourPacketPayload payload, ClientPlayNetworking.Context context) {
    try {
      this.handleIncoming(this.protocol.deserialize(payload.data()));
    } catch (Exception e) {
      this.logger.error("Failed to handle incoming parkour protocol packet", e);
    }
  }
}
