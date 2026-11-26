package org.mcpk.protocol.core.model;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/// A set of commonly used permissions, not tied to a specific server or client implementation.
/// All of them are under the `parkour` namespace, which is reserved for the protocol itself.
/// A permission is not held until the server grants it.
@SuppressWarnings("unused")
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommonPermissions {

  /// Allows replaying recorded inputs, or scripted movement.
  public static final String EXECUTE_MACROS = "parkour:execute_macros";
}
