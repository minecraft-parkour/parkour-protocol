package com.pkdata.server.minestom.handler;

import com.pkdata.core.packet.ClientLoginPacket;
import com.pkdata.server.common.PacketHandler;
import com.pkdata.server.minestom.ParkourPlayer;
import com.pkdata.server.minestom.ParkourProtocolService;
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
