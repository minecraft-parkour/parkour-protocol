package org.mcpk.protocol.server.minestom;

import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.server.common.AbstractServerParkourProtocolService;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.server.minestom.event.ParkourSessionStartEvent;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPluginMessageEvent;
import net.minestom.server.network.ConnectionState;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParkourProtocolService extends AbstractServerParkourProtocolService<ParkourPlayer> {

  /// The vanilla channel clients use to announce the plugin channels they listen on.
  private static final String REGISTER_CHANNEL = "minecraft:register";

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  private final ProtocolLogger logger = new Slf4jProtocolLogger(LoggerFactory.getLogger(ParkourProtocolService.class));

  private volatile boolean initialized;

  public static void init() {
    if (INSTANCE.initialized) {
      throw new IllegalStateException("ParkourProtocolService is already initialized");
    }
    INSTANCE.setup();
  }

  public static ParkourProtocolService get() {
    if (!INSTANCE.initialized) {
      throw new IllegalStateException("ParkourProtocolService is not initialized");
    }
    return INSTANCE;
  }

  private void setup() {
    MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, event -> {
      this.onPlayerQuit(event.getPlayer().getUuid());
    });

    MinecraftServer.getGlobalEventHandler().addListener(PlayerPluginMessageEvent.class, this::handlePluginMessage);

    this.initialized = true;
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  @Override
  protected @Nullable ParkourPlayer createPlayer(UUID uuid, int protocolVersion) {
    Player minestomPlayer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
    return minestomPlayer == null ? null : new ParkourPlayer(minestomPlayer, protocolVersion);
  }

  @Override
  protected boolean isOnline(ParkourPlayer player) {
    return player.getPlayerObject().isOnline();
  }

  @Override
  protected void callSessionStartEvent(ParkourPlayer player) {
    MinecraftServer.getGlobalEventHandler().call(new ParkourSessionStartEvent(player));
  }

  @Override
  protected void transmit(UUID recipient, byte[] data) {
    Player minestomPlayer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(recipient);
    if (minestomPlayer != null) {
      minestomPlayer.sendPluginMessage(ParkourProtocol.MESSENGER_CHANNEL, data);
    }
  }

  private void handlePluginMessage(PlayerPluginMessageEvent event) {
    if (event.getIdentifier().equals(REGISTER_CHANNEL)) {
      this.handleRegister(event);
      return;
    }
    if (!event.getIdentifier().equals(ParkourProtocol.MESSENGER_CHANNEL)) {
      return;
    }

    WirePacket packet = this.decode(event.getMessage(), event.getPlayer().getUsername());
    if (packet != null) {
      this.handleIncoming(packet, event.getPlayer().getUuid());
    }
  }

  /// Minestom does not track which channels a client registered, so the service watches
  /// `minecraft:register` itself and starts the handshake once the client registers the protocol's
  /// channel. Registrations are per connection phase, and the protocol only exists in the play
  /// phase, so registrations made during configuration are ignored.
  private void handleRegister(PlayerPluginMessageEvent event) {
    Player player = event.getPlayer();
    if (player.getPlayerConnection().getClientState() != ConnectionState.PLAY) {
      return;
    }

    // The payload lists the channel names, separated by NUL characters.
    boolean registersProtocol = Arrays.asList(event.getMessageString().split("\0"))
      .contains(ParkourProtocol.MESSENGER_CHANNEL);
    if (registersProtocol) {
      this.startHandshake(player.getUuid());
    }
  }
}
