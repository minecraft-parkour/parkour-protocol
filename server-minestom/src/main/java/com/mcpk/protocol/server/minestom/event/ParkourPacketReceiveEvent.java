package com.mcpk.protocol.server.minestom.event;

import com.mcpk.protocol.core.ServerboundPacket;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;

/// Called when a [ServerboundPacket] is received from a [Player] and before any handlers are called.
@Data
@RequiredArgsConstructor
public final class ParkourPacketReceiveEvent implements CancellableEvent {

  private final ServerboundPacket packet;
  private final Player sender;

  private boolean cancelled;
}
