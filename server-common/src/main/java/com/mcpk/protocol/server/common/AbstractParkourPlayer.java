package com.mcpk.protocol.server.common;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/// A protocol-capable player and the state of their protocol session.
///
/// An instance lives exactly as long as one session: it is created when the client's
/// login is accepted and discarded when the player quits or logs in again.
@Getter
@RequiredArgsConstructor
public abstract class AbstractParkourPlayer<T> {

  private final T playerObject;
  private final int protocolVersion;
  private final UUID uuid;

  @Getter(AccessLevel.NONE)
  private final Set<String> permissions = new HashSet<>();

  /// Whether the session start has been sent to the client.
  /// Until then, permission changes are only recorded and reach the client with the session start.
  @Getter(AccessLevel.PACKAGE)
  private boolean sessionStarted;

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

  void markSessionStarted() {
    this.sessionStarted = true;
  }
}
