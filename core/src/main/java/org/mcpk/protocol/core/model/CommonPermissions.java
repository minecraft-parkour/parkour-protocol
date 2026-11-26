package org.mcpk.protocol.core.model;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/// A set of commonly used permissions, not tied to a specific server or client implementation.
/// All of them are under the `parkour` namespace, which is reserved for the protocol itself.
/// Unless documented as granted by default, a permission is not held until the server grants it.
@SuppressWarnings("unused")
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommonPermissions {

  /// Allows replaying recorded inputs, or scripted movement.
  public static final String EXECUTE_MACROS = "parkour:execute_macros";
  /// Allows highlighting landing blocks in the world. Granted by default.
  public static final String HIGHLIGHT_LANDING_BLOCKS = "parkour:highlight_landing_blocks";

  /// The permissions every session starts with. The server can revoke them like any other permission.
  /// Both sides must agree on this set, so changing it requires a new protocol version.
  public static final Set<String> DEFAULTS = Collections.unmodifiableSet(new HashSet<>(Collections.singletonList(
    HIGHLIGHT_LANDING_BLOCKS
  )));
}
