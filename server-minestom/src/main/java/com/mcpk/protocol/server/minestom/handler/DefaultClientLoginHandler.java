package com.mcpk.protocol.server.minestom.handler;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.common.PacketHandler;
import com.mcpk.protocol.server.minestom.ParkourPlayer;
import com.mcpk.protocol.server.minestom.ParkourProtocolService;
import net.minestom.server.entity.Player;
import lombok.RequiredArgsConstructor;
import net.minestom.server.MinecraftServer;

import java.util.UUID;

@RequiredArgsConstructor
public class DefaultClientLoginHandler implements PacketHandler<ClientLoginPacket> {

  private final ParkourProtocolService service;

  @Override
  public void handle(ClientLoginPacket packet, UUID sender) {
    Player minestomPlayer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(sender);
    if (minestomPlayer == null) {
      return;
    }
    this.service.startSession(new ParkourPlayer(minestomPlayer, packet));
  }
}
