package com.mcpk.protocol.server.minestom;

import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.common.AbstractServerParkourProtocolService;
import com.mcpk.protocol.server.common.ProtocolLogger;
import com.mcpk.protocol.server.minestom.event.ParkourPacketReceiveEvent;
import com.mcpk.protocol.server.minestom.event.ParkourPacketSendEvent;
import com.mcpk.protocol.server.minestom.handler.DefaultClientLoginHandler;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPluginMessageEvent;
import org.slf4j.LoggerFactory;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParkourProtocolService extends AbstractServerParkourProtocolService<ParkourPlayer> {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  private final ProtocolLogger logger = new Slf4jProtocolLogger(LoggerFactory.getLogger(ParkourProtocolService.class));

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
  protected ProtocolLogger logger() {
    return this.logger;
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

    Packet packet = this.decode(event.getMessage(), event.getPlayer().getUsername());
    if (packet == null) {
      return;
    }

    ParkourPacketReceiveEvent receiveEvent = new ParkourPacketReceiveEvent(packet, event.getPlayer());

    MinecraftServer.getGlobalEventHandler().callCancellable(receiveEvent, () ->
      this.handleIncoming(packet, event.getPlayer().getUuid()));
  }
}
