package com.mcpk.protocol.server.bukkit;

import com.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import com.mcpk.protocol.server.common.AbstractParkourPlayer;
import org.bukkit.entity.Player;

public class ParkourPlayer extends AbstractParkourPlayer<Player> {

  public ParkourPlayer(Player player, ClientLoginPacket login) {
    super(player, login.getProtocolVersion(), player.getUniqueId());
  }
}
