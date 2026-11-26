package org.mcpk.protocol.server.bukkit.listener;

import org.mcpk.protocol.server.bukkit.ParkourProtocolService;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

@RequiredArgsConstructor
public class ConnectionListener implements Listener {

  private final ParkourProtocolService service;

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    this.service.onPlayerQuit(event.getPlayer().getUniqueId());
  }
}
