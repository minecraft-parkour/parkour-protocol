package com.mcpk.protocol.server.minestom;

import com.mcpk.protocol.server.common.AbstractParkourPlayer;
import net.minestom.server.entity.Player;

public class ParkourPlayer extends AbstractParkourPlayer<Player> {

  public ParkourPlayer(Player player, int protocolVersion) {
    super(player, protocolVersion, player.getUuid());
  }
}
