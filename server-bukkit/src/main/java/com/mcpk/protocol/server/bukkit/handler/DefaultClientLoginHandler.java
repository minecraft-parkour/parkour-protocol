package com.mcpk.protocol.server.bukkit.handler;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.bukkit.ParkourPlayer;
import com.mcpk.protocol.server.bukkit.ParkourProtocolService;
import org.bukkit.entity.Player;
import com.mcpk.protocol.server.common.PacketHandler;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;

import java.util.UUID;

@RequiredArgsConstructor
public class DefaultClientLoginHandler implements PacketHandler<ClientLoginPacket> {

  private final ParkourProtocolService service;

  @Override
  public void handle(ClientLoginPacket packet, UUID sender) {
    Player bukkitPlayer = Bukkit.getPlayer(sender);
    if (bukkitPlayer == null) {
      return;
    }
    this.service.startSession(new ParkourPlayer(bukkitPlayer, packet));
  }
}
