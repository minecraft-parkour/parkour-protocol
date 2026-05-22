package com.pkdata.server.minestom;

import com.pkdata.core.ParkourProtocol;
import com.pkdata.core.Packet;
import com.pkdata.core.packet.ClientLoginPacket;
import com.pkdata.server.common.AbstractServerParkourProtocolService;
import com.pkdata.server.minestom.event.ParkourPacketReceiveEvent;
import com.pkdata.server.minestom.event.ParkourPacketSendEvent;
import com.pkdata.server.minestom.handler.DefaultClientLoginHandler;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPluginMessageEvent;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParkourProtocolService extends AbstractServerParkourProtocolService<ParkourPlayer> {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  public static void init() {
    INSTANCE.ensureNotInitialized();
    INSTANCE.setup();
  }

  public static ParkourProtocolService get() {
    INSTANCE.ensureInitialized();
    return INSTANCE;
  }

  private void setup() {
    MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, event -> {
      this.onPlayerQuit(event.getPlayer().getUuid());
    });

    MinecraftServer.getGlobalEventHandler().addListener(PlayerPluginMessageEvent.class, this::handlePluginMessage);

    this.registerHandler(ClientLoginPacket.class, new DefaultClientLoginHandler(this));

    this.initialized = true;
  }

  @Override
  public void sendPacket(UUID recipient, Packet packet) {
    this.ensurePacketFlow(packet);

    ParkourPlayer player = this.getPlayer(recipient);
    if (player == null) {
      return;
    }

    Player minestomPlayer = player.getPlayerObject();
    ParkourPacketSendEvent event = new ParkourPacketSendEvent(packet, minestomPlayer);

    MinecraftServer.getGlobalEventHandler().callCancellable(event, () ->
      minestomPlayer.sendPluginMessage(
        ParkourProtocol.MESSENGER_CHANNEL,
        ParkourProtocolService.this.protocol.serialize(packet)));
  }

  private void handlePluginMessage(PlayerPluginMessageEvent event) {
    if (!event.getIdentifier().equals(ParkourProtocol.MESSENGER_CHANNEL)) {
      return;
    }

    Packet packet = this.protocol.deserialize(event.getMessage());
    ParkourPacketReceiveEvent receiveEvent = new ParkourPacketReceiveEvent(packet, event.getPlayer());

    MinecraftServer.getGlobalEventHandler().callCancellable(receiveEvent, () ->
      this.handleIncoming(packet, event.getPlayer().getUuid()));
  }
}
