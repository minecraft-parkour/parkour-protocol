package com.mcpk.protocol.server.bukkit;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.server.bukkit.event.ParkourPacketReceiveEvent;
import com.mcpk.protocol.server.bukkit.event.ParkourPacketSendEvent;
import com.mcpk.protocol.server.bukkit.event.ParkourPlayerLoginEvent;
import com.mcpk.protocol.server.bukkit.handler.DefaultClientLoginHandler;
import com.mcpk.protocol.server.bukkit.listener.ConnectionListener;
import com.mcpk.protocol.server.common.AbstractServerParkourProtocolService;
import com.mcpk.protocol.server.common.ProtocolLogger;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;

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

    this.registerHandler(ClientLoginPacket.class, new DefaultClientLoginHandler(this));

    this.initialized = true;
  }

  @Override
  protected ProtocolLogger logger() {
    return this.logger;
  }

  @Override
  protected void callLoginEvent(ParkourPlayer player) {
    Bukkit.getPluginManager().callEvent(new ParkourPlayerLoginEvent(player));
  }

  @Override
  protected void dispatch(ParkourPlayer player, Packet packet) {
    Player bukkitPlayer = player.getPlayerObject();
    ParkourPacketSendEvent event = new ParkourPacketSendEvent(packet, bukkitPlayer);

    Bukkit.getPluginManager().callEvent(event);
    if (event.isCancelled()) {
      return;
    }

    bukkitPlayer.sendPluginMessage(this.plugin, ParkourProtocol.MESSENGER_CHANNEL, this.protocol.serialize(packet));
  }

  private void handlePluginMessage(String channel, Player player, byte[] data) {
    Packet packet = this.decode(data, player.getName());
    if (packet == null) {
      return;
    }

    ParkourPacketReceiveEvent event = new ParkourPacketReceiveEvent(packet, player);

    Bukkit.getPluginManager().callEvent(event);
    if (event.isCancelled()) {
      return;
    }

    this.handleIncoming(packet, player.getUniqueId());
  }
}
