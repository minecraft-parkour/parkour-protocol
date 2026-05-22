package com.pkdata.server.bukkit.handler;

import com.pkdata.core.packet.ClientLoginPacket;
import com.pkdata.server.bukkit.ParkourPlayer;
import com.pkdata.server.bukkit.ParkourProtocolService;
import com.pkdata.server.common.PacketHandler;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;

import java.util.UUID;

@RequiredArgsConstructor
public class DefaultClientLoginHandler implements PacketHandler<ClientLoginPacket> {

  private final ParkourProtocolService service;

  @Override
  public void handle(ClientLoginPacket packet, UUID sender) {
    ParkourPlayer player = new ParkourPlayer(Bukkit.getPlayer(sender), packet.getProtocolVersion());
    this.service.onPlayerJoin(player);
  }
}
