package org.mcpk.protocol.server.bukkit;

import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.server.bukkit.event.ParkourSessionStartEvent;
import org.mcpk.protocol.server.common.AbstractServerParkourProtocolService;
import org.mcpk.protocol.core.ProtocolLogger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

public final class ParkourProtocolService extends AbstractServerParkourProtocolService<ParkourPlayer> {

  // Volatile, because plugins may call get() from async tasks.
  private static volatile @Nullable ParkourProtocolService instance;

  private final JavaPlugin plugin;
  private final ProtocolLogger logger;

  public static ParkourProtocolService get() {
    ParkourProtocolService service = instance;
    if (service == null) {
      throw new IllegalStateException("ParkourProtocolService is not initialized");
    }
    return service;
  }

  /// Starts the service. Called by the standalone `ParkourProtocol` plugin when it is enabled.
  static void enable(JavaPlugin plugin) {
    instance = new ParkourProtocolService(plugin);
  }

  /// Stops handing out the service. Bukkit itself unregisters the channel and listeners of a disabled plugin.
  static void disable() {
    instance = null;
  }

  private ParkourProtocolService(JavaPlugin plugin) {
    this.plugin = plugin;
    this.logger = new BukkitProtocolLogger(plugin.getLogger());

    Messenger messenger = plugin.getServer().getMessenger();
    messenger.registerIncomingPluginChannel(plugin, ParkourProtocol.MESSENGER_CHANNEL, this::handlePluginMessage);
    messenger.registerOutgoingPluginChannel(plugin, ParkourProtocol.MESSENGER_CHANNEL);

    // Bukkit only delivers plugin messages on channels the client registered, so the handshake
    // starts once the channel is registered. A client that registered it before joining is
    // greeted on join instead, since the player cannot receive plugin messages before that.
    this.listen(PlayerRegisterChannelEvent.class, event -> {
      if (ParkourProtocol.MESSENGER_CHANNEL.equals(event.getChannel())) {
        this.startHandshake(event.getPlayer().getUniqueId());
      }
    });
    this.listen(PlayerJoinEvent.class, event -> {
      if (event.getPlayer().getListeningPluginChannels().contains(ParkourProtocol.MESSENGER_CHANNEL)) {
        this.startHandshake(event.getPlayer().getUniqueId());
      }
    });

    // MONITOR runs last, so other plugins' quit listeners still see the session.
    this.listen(PlayerQuitEvent.class, event -> this.onPlayerQuit(event.getPlayer().getUniqueId()));
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  @Override
  protected @Nullable ParkourPlayer createPlayer(UUID uuid, int protocolVersion) {
    Player bukkitPlayer = Bukkit.getPlayer(uuid);
    return bukkitPlayer == null ? null : new ParkourPlayer(bukkitPlayer, protocolVersion);
  }

  @Override
  protected boolean isOnline(ParkourPlayer player) {
    return player.getPlayerObject().isOnline();
  }

  @Override
  protected void callSessionStartEvent(ParkourPlayer player) {
    Bukkit.getPluginManager().callEvent(new ParkourSessionStartEvent(player));
  }

  @Override
  protected void transmit(UUID recipient, byte[] data) {
    Player bukkitPlayer = Bukkit.getPlayer(recipient);
    if (bukkitPlayer != null) {
      bukkitPlayer.sendPluginMessage(this.plugin, ParkourProtocol.MESSENGER_CHANNEL, data);
    }
  }

  /// Registers an internal event listener without exposing handler methods on the service.
  private <E extends Event> void listen(Class<E> eventClass, Consumer<E> handler) {
    this.plugin.getServer().getPluginManager().registerEvent(
      eventClass, new Listener() {}, EventPriority.MONITOR,
      (listener, event) -> {
        if (eventClass.isInstance(event)) {
          handler.accept(eventClass.cast(event));
        }
      },
      this.plugin);
  }

  private void handlePluginMessage(String channel, Player player, byte[] data) {
    WirePacket packet = this.decode(data, player.getName());
    if (packet != null) {
      this.handleIncoming(packet, player.getUniqueId());
    }
  }
}
