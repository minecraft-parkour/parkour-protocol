package com.mcpk.protocol.server.minestom.event;

import com.mcpk.protocol.server.minestom.ParkourPlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minestom.server.event.Event;

/// Called after a player completed the protocol handshake and was registered.
/// From this point on, packets can be sent to the player.
@Getter
@RequiredArgsConstructor
public final class ParkourPlayerLoginEvent implements Event {

  private final ParkourPlayer player;
}
