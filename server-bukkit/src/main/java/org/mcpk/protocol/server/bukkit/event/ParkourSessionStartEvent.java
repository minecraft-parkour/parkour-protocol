package org.mcpk.protocol.server.bukkit.event;

import org.mcpk.protocol.server.bukkit.ParkourPlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/// Called after a player completed the protocol handshake and their session started.
///
/// This is the entry point for plugins: the client has been told about the new session,
/// so packets and permissions sent from here on are accepted by the client.
/// Any previous session of the player, including its permissions, has been discarded.
@Getter
@RequiredArgsConstructor
public final class ParkourSessionStartEvent extends Event {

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
