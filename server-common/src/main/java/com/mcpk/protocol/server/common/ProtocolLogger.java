package com.mcpk.protocol.server.common;

import org.jspecify.annotations.Nullable;

/// Platform-agnostic logger used by the shared server code.
///
/// Each server platform provides an implementation backed by its own logging system,
/// so messages end up in the server's regular log output.
public interface ProtocolLogger {

  void info(String message);

  void warn(String message);

  void error(String message, @Nullable Throwable throwable);

  default void error(String message) {
    this.error(message, null);
  }
}
