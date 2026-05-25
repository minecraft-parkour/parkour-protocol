package com.mcpk.protocol.server.minestom.handler;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.common.PacketHandler;
import com.mcpk.protocol.server.minestom.ParkourPlayer;
import com.mcpk.protocol.server.minestom.ParkourProtocolService;
import lombok.RequiredArgsConstructor;
import net.minestom.server.MinecraftServer;

import java.util.UUID;

@RequiredArgsConstructor
public class DefaultClientLoginHandler implements PacketHandler<ClientLoginPacket> {

  private final ParkourProtocolService service;

  @Override
  public void handle(ClientLoginPacket packet, UUID sender) {
    ParkourPlayer player = new ParkourPlayer(
      MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(sender),
      packet.getProtocolVersion());

    this.service.onPlayerJoin(player);
  }
}
