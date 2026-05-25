package com.mcpk.protocol.server.minestom.event;

import com.mcpk.protocol.core.Packet;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;

/// Called before a [Packet] is sent to a [Player].
/// If the event is canceled, the packet will not be sent.
@Data
@RequiredArgsConstructor
public class ParkourPacketSendEvent implements CancellableEvent {

  private final Packet packet;
  private final Player recipient;

  private boolean cancelled;
}
