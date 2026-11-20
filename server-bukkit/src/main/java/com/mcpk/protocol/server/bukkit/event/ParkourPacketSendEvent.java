package com.mcpk.protocol.server.bukkit.event;

import com.mcpk.protocol.core.ClientboundPacket;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/// Called before a [ClientboundPacket] is sent to a [Player].
/// If the event is canceled, the packet will not be sent.
@Data
@EqualsAndHashCode(callSuper = true)
@RequiredArgsConstructor
public final class ParkourPacketSendEvent extends Event implements Cancellable {

  private static final HandlerList handlers = new HandlerList();

  private final ClientboundPacket packet;
  private final Player recipient;

  private boolean cancelled;

  @Override
  public HandlerList getHandlers() {
    return handlers;
  }

  public static HandlerList getHandlerList() {
    return handlers;
  }
}
