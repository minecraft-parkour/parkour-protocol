package org.mcpk.protocol.e2e.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.e2e.E2EScenario;
import org.mcpk.protocol.server.bukkit.ParkourPlayer;
import org.mcpk.protocol.server.bukkit.ParkourProtocolService;
import org.mcpk.protocol.server.bukkit.event.ParkourSessionStartEvent;

import java.util.UUID;

/// Plays the [E2EScenario] to every player whose protocol session started.
public final class E2EPlugin extends JavaPlugin implements Listener {

  @Override
  public void onEnable() {
    Bukkit.getPluginManager().registerEvents(this, this);
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    event.getPlayer().sendMessage("[e2e] Bukkit test server. The scenario plays once your session starts; /e2e replays it.");
  }

  @EventHandler
  public void onSessionStart(ParkourSessionStartEvent event) {
    ParkourPlayer parkourPlayer = event.getPlayer();
    final Player player = parkourPlayer.getPlayerObject();
    getLogger().info("Session started for " + player.getName() + " (protocol version " + parkourPlayer.getProtocolVersion() + ")");
    player.sendMessage("[e2e] Session started (protocol version " + parkourPlayer.getProtocolVersion() + ")");
    // Delayed, so the scenario also works when sent from outside the handshake's call stack.
    Bukkit.getScheduler().runTaskLater(this, new Runnable() {
      @Override
      public void run() {
        playScenario(player);
      }
    }, 20L);
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (sender instanceof Player) {
      playScenario((Player) sender);
    } else {
      for (Player player : Bukkit.getOnlinePlayers()) {
        playScenario(player);
      }
    }
    return true;
  }

  private void playScenario(Player player) {
    if (!player.isOnline()) {
      return;
    }
    UUID uuid = player.getUniqueId();
    ParkourProtocolService service = ParkourProtocolService.get();
    if (service.getPlayer(uuid) == null) {
      player.sendMessage("[e2e] You have no protocol session, nothing to send.");
      return;
    }

    getLogger().info("Playing the scenario to " + player.getName());
    for (ClientboundPacket packet : E2EScenario.packets()) {
      if (packet instanceof GrantPermissionPacket) {
        if (!service.grantPermission(uuid, ((GrantPermissionPacket) packet).getPermission())) {
          getLogger().warning("grantPermission returned false; the client will miss the grant");
        }
      } else if (packet instanceof RevokePermissionPacket) {
        if (!service.revokePermission(uuid, ((RevokePermissionPacket) packet).getPermission())) {
          getLogger().warning("revokePermission returned false; the client will miss the revoke");
        }
      } else {
        service.sendPacket(uuid, packet);
      }
    }
    player.sendMessage("[e2e] Sent " + E2EScenario.packets().size() + " scenario packets.");
  }
}
