package org.mcpk.protocol.server.bukkit;

import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.server.common.AbstractParkourPlayer;
import org.bukkit.entity.Player;

public class ParkourPlayer extends AbstractParkourPlayer<Player> {

  public ParkourPlayer(Player player, ClientLoginPacket login) {
    super(player, login.getProtocolVersion(), player.getUniqueId());
  }
}
