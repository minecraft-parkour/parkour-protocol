package org.mcpk.protocol.server.minestom;

import org.mcpk.protocol.server.common.AbstractParkourPlayer;
import net.minestom.server.entity.Player;

public final class ParkourPlayer extends AbstractParkourPlayer<Player> {

  ParkourPlayer(Player player, int protocolVersion) {
    super(player, protocolVersion, player.getUuid());
  }
}
