package org.mcpk.protocol.core;

import org.jspecify.annotations.Nullable;

/// Platform-agnostic logger used by the shared protocol code.
///
/// Each platform provides an implementation backed by its own logging system,
/// so messages end up in the platform's regular log output.
public interface ProtocolLogger {

  void info(String message);

  void warn(String message);

  void error(String message, @Nullable Throwable throwable);

  default void error(String message) {
    this.error(message, null);
  }
}
