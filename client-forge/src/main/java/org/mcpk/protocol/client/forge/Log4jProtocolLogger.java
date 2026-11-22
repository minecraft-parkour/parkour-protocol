package org.mcpk.protocol.client.forge;

import org.mcpk.protocol.core.ProtocolLogger;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

/// [ProtocolLogger] backed by a log4j logger, which Forge uses for its own logging.
@RequiredArgsConstructor
final class Log4jProtocolLogger implements ProtocolLogger {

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
