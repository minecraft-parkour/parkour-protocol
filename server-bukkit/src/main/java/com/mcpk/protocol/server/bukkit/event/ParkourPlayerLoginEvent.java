package com.mcpk.protocol.server.bukkit.event;

import com.mcpk.protocol.server.bukkit.ParkourPlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/// Called after a player completed the protocol handshake and was registered.
/// From this point on, packets can be sent to the player.
@Getter
@RequiredArgsConstructor
public final class ParkourPlayerLoginEvent extends Event {

  private static final HandlerList handlers = new HandlerList();

  private final ParkourPlayer player;

  @Override
  public HandlerList getHandlers() {
    return handlers;
  }

  public static HandlerList getHandlerList() {
    return handlers;
  }
}
