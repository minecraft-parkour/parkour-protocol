package org.mcpk.protocol.server.minestom;

import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.server.common.AbstractParkourPlayer;
import net.minestom.server.entity.Player;

public class ParkourPlayer extends AbstractParkourPlayer<Player> {

  public ParkourPlayer(Player player, ClientLoginPacket login) {
    super(player, login.getProtocolVersion(), player.getUuid());
  }
}
