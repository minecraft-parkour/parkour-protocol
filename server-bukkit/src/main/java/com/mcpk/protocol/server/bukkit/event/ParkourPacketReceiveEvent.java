package com.mcpk.protocol.server.bukkit.event;

import com.mcpk.protocol.core.ServerboundPacket;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/// Called when a [ServerboundPacket] is received from a [Player] and before any handlers are called.
@Data
@EqualsAndHashCode(callSuper = true)
@RequiredArgsConstructor
public final class ParkourPacketReceiveEvent extends Event implements Cancellable {

  private static final HandlerList handlers = new HandlerList();

  private final ServerboundPacket packet;
  private final Player sender;

  private boolean cancelled;

  @Override
  public HandlerList getHandlers() {
    return handlers;
  }

  public static HandlerList getHandlerList() {
    return handlers;
  }
}
