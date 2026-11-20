package com.mcpk.protocol.server.common;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/// A protocol-capable player and the state of their protocol session.
///
/// An instance lives exactly as long as one session: it is created when the handshake
/// completes and discarded when the player quits or logs in again.
@Getter
@RequiredArgsConstructor
public abstract class AbstractParkourPlayer<T> {

  private final T playerObject;
  private final int protocolVersion;
  private final UUID uuid;

  @Getter(AccessLevel.NONE)
  private final Set<String> permissions = ConcurrentHashMap.newKeySet();

  /// @return an unmodifiable view of the permissions granted in this session
  public Set<String> getPermissions() {
    return Collections.unmodifiableSet(this.permissions);
  }

  public boolean hasPermission(String permission) {
    return this.permissions.contains(permission);
  }

  /// @return `true` if the permission was not granted before
  boolean addPermission(String permission) {
    return this.permissions.add(permission);
  }

  /// @return `true` if the permission was granted before
  boolean removePermission(String permission) {
    return this.permissions.remove(permission);
  }
}
