package org.mcpk.protocol.server.minestom.event;

import org.mcpk.protocol.server.minestom.ParkourPlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minestom.server.event.Event;

/// Called after a player completed the protocol handshake and their session started.
///
/// This is the entry point for plugins: the client has been told about the new session,
/// so packets and permissions sent from here on are accepted by the client.
/// Any previous session of the player, including its permissions, has been discarded.
@Getter
@RequiredArgsConstructor
public final class ParkourSessionStartEvent implements Event {

  private final ParkourPlayer player;
}
