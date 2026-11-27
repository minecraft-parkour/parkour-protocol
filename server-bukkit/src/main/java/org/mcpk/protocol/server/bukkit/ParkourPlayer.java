package org.mcpk.protocol.server.bukkit;

import org.mcpk.protocol.server.common.AbstractParkourPlayer;
import org.bukkit.entity.Player;

public final class ParkourPlayer extends AbstractParkourPlayer<Player> {

  ParkourPlayer(Player player, int protocolVersion) {
    super(player, protocolVersion, player.getUniqueId());
  }
}
