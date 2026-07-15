package com.mcpk.protocol.client.fabric;

import com.mcpk.protocol.client.common.AbstractClientParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.packet.ClientLoginPacket;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/// Fabric implementation of the client-side Parkour Protocol service.
///
/// This library owns the plugin channel, its global receiver, and the login handshake.
/// Consuming mods register their handlers through this facade:
///
/// ```java
/// ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet -> ...);
/// ```
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("unused")
public final class ParkourProtocolService extends AbstractClientParkourProtocolService {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  /// @return the singleton service instance
  public static ParkourProtocolService get() {
    return INSTANCE;
  }

  /// Serializes the given packet and sends it to the server.
  ///
  /// @param packet the packet to send; must be a client-to-server packet.
  /// @throws IllegalArgumentException if the packet is not meant to be sent by clients
  @Override
  public void sendPacket(Packet packet) {
    this.ensurePacketFlow(packet);
    ClientPlayNetworking.send(new ParkourPacketPayload(this.protocol.serialize(packet)));
  }

  static void setup() {
    ClientPlayNetworking.registerGlobalReceiver(ParkourPacketPayload.ID, INSTANCE::handleReceive);
    ClientPlayConnectionEvents.JOIN.register(
      (handler, sender, client) -> INSTANCE.onJoin());
  }

  private void onJoin() {
    this.sendPacket(new ClientLoginPacket(ParkourProtocol.VERSION));
  }

  private void handleReceive(ParkourPacketPayload payload, ClientPlayNetworking.Context context) {
    try {
      this.handleIncoming(this.protocol.deserialize(payload.data()));
    } catch (Exception e) {
      log.warn("Failed to handle incoming parkour protocol packet", e);
    }
  }
}
