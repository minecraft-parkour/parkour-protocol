package org.mcpk.protocol.core.exception;

import lombok.Getter;

/// Thrown when a packet is too large to be sent once serialized.
@Getter
public class PacketTooLargeException extends IllegalArgumentException {

  /// The serialized size of the packet in bytes.
  private final int size;
  /// The largest allowed serialized size in bytes.
  private final int maxSize;

  public PacketTooLargeException(String packetName, int size, int maxSize) {
    super(packetName + " is " + size + " bytes long, at most " + maxSize + " are allowed");
    this.size = size;
    this.maxSize = maxSize;
  }
}
