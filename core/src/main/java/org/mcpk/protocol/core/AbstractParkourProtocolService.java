package org.mcpk.protocol.core;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

// Note: No abstraction layer to share handlers between server and client implementations to keep strong type safety
//       on the registerHandler functions.
/// Entry point for interacting with the Parkour Protocol on either side.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractParkourProtocolService {

  // Resolves logger() on every call: platforms create their logger after this field is initialized.
  protected final ParkourProtocol protocol = new ParkourProtocol(new ProtocolLogger() {
    @Override
    public void info(String message) {
      AbstractParkourProtocolService.this.logger().info(message);
    }

    @Override
    public void warn(String message) {
      AbstractParkourProtocolService.this.logger().warn(message);
    }

    @Override
    public void error(String message, @Nullable Throwable throwable) {
      AbstractParkourProtocolService.this.logger().error(message, throwable);
    }
  });

  /// @return the logger backed by the platform's logging system
  protected abstract ProtocolLogger logger();
}
