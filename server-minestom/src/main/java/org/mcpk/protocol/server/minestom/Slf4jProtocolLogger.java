package org.mcpk.protocol.server.minestom;

import org.mcpk.protocol.core.ProtocolLogger;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/// [ProtocolLogger] backed by an slf4j logger, which Minestom uses for its own logging.
@RequiredArgsConstructor
final class Slf4jProtocolLogger implements ProtocolLogger {

  private final Logger logger;

  @Override
  public void info(String message) {
    this.logger.info(message);
  }

  @Override
  public void warn(String message) {
    this.logger.warn(message);
  }

  @Override
  public void error(String message, @Nullable Throwable throwable) {
    if (throwable == null) {
      this.logger.error(message);
    } else {
      this.logger.error(message, throwable);
    }
  }
}
