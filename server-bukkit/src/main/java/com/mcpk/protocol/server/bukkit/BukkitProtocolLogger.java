package com.mcpk.protocol.server.bukkit;

import com.mcpk.protocol.server.common.ProtocolLogger;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.util.logging.Level;
import java.util.logging.Logger;

/// [ProtocolLogger] backed by a plugin's `java.util.logging` logger.
@RequiredArgsConstructor
final class BukkitProtocolLogger implements ProtocolLogger {

  private final Logger logger;

  @Override
  public void info(String message) {
    this.logger.info(message);
  }

  @Override
  public void warn(String message) {
    this.logger.warning(message);
  }

  @Override
  public void error(String message, @Nullable Throwable throwable) {
    this.logger.log(Level.SEVERE, message, throwable);
  }
}
