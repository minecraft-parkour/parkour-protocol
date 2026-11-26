package org.mcpk.protocol.client.common;

import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/// The state of one protocol session with a server.
///
/// A session starts when the server sends a successful
/// [ServerLoginResultPacket] and ends when the client
/// disconnects or the server starts a new session. Nothing carries over between sessions.
public final class ClientSession {

  // Concurrent, because packets may update the session while the game thread queries it.
  private final Set<String> permissions = ConcurrentHashMap.newKeySet();

  ClientSession() {
    this.permissions.addAll(CommonPermissions.DEFAULTS);
  }

  /// @return an unmodifiable view of the permissions held in this session
  public Set<String> getPermissions() {
    return Collections.unmodifiableSet(this.permissions);
  }

  public boolean hasPermission(String permission) {
    return this.permissions.contains(permission);
  }

  void grantPermission(String permission) {
    this.permissions.add(permission);
  }

  void revokePermission(String permission) {
    this.permissions.remove(permission);
  }
}
