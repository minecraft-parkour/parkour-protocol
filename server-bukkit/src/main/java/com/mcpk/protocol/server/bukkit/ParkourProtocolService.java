package com.mcpk.protocol.server.bukkit;

import com.mcpk.protocol.core.handshake.ClientLoginPacket;
import com.mcpk.protocol.core.ClientboundPacket;
import com.mcpk.protocol.core.ServerboundPacket;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.WirePacket;
import com.mcpk.protocol.server.bukkit.event.ParkourPacketReceiveEvent;
import com.mcpk.protocol.server.bukkit.event.ParkourPacketSendEvent;
import com.mcpk.protocol.server.bukkit.event.ParkourSessionStartEvent;
import com.mcpk.protocol.server.bukkit.listener.ConnectionListener;
import com.mcpk.protocol.server.common.AbstractServerParkourProtocolService;
import com.mcpk.protocol.core.ProtocolLogger;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParkourProtocolService extends AbstractServerParkourProtocolService<ParkourPlayer> {

  private static final ParkourProtocolService INSTANCE = new ParkourProtocolService();

  private JavaPlugin plugin;
  private ProtocolLogger logger;

  public static void init(JavaPlugin plugin) {
    INSTANCE.ensureNotInitialized();
    INSTANCE.setup(plugin);
  }

  public static ParkourProtocolService get() {
    INSTANCE.ensureInitialized();
    return INSTANCE;
  }

  private void setup(JavaPlugin plugin) {
    this.plugin = plugin;
    this.logger = new BukkitProtocolLogger(plugin.getLogger());

    plugin.getServer().getPluginManager().registerEvents(new ConnectionListener(this), plugin);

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

    this.initialized = true;
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  @Override
  protected @Nullable ParkourPlayer createPlayer(ClientLoginPacket packet, UUID sender) {
    Player bukkitPlayer = Bukkit.getPlayer(sender);
    return bukkitPlayer == null ? null : new ParkourPlayer(bukkitPlayer, packet);
  }

  @Override
  protected void callSessionStartEvent(ParkourPlayer player) {
    Bukkit.getPluginManager().callEvent(new ParkourSessionStartEvent(player));
  }

  @Override
  protected void dispatch(ParkourPlayer player, ClientboundPacket packet) {
    Player bukkitPlayer = player.getPlayerObject();
    ParkourPacketSendEvent event = new ParkourPacketSendEvent(packet, bukkitPlayer);

    Bukkit.getPluginManager().callEvent(event);
    if (event.isCancelled()) {
      return;
    }

    bukkitPlayer.sendPluginMessage(this.plugin, ParkourProtocol.MESSENGER_CHANNEL, this.protocol.serialize(packet));
  }

  @Override
  protected void sendHandshake(UUID recipient, WirePacket packet) {
    Player bukkitPlayer = Bukkit.getPlayer(recipient);
    if (bukkitPlayer != null) {
      bukkitPlayer.sendPluginMessage(this.plugin, ParkourProtocol.MESSENGER_CHANNEL, this.protocol.serialize(packet));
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
    if (packet == null) {
      return;
    }

    // Only serverbound packets reach the cancellable receive event; the handshake and packets
    // of the wrong direction go straight to the service, which handles or drops them.
    if (packet instanceof ServerboundPacket) {
      ParkourPacketReceiveEvent event = new ParkourPacketReceiveEvent((ServerboundPacket) packet, player);
      Bukkit.getPluginManager().callEvent(event);
      if (event.isCancelled()) {
        return;
      }
    }

    this.handleIncoming(packet, player.getUniqueId());
  }
}
