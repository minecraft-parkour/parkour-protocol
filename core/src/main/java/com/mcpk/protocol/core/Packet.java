package com.mcpk.protocol.core;

import com.mcpk.protocol.core.io.PacketReader;
import com.mcpk.protocol.core.io.PacketWriter;

public interface Packet {

  /// Reads packet data from provided the `reader`.
  void read(PacketReader reader);

  /// Writes packet data excluding the packet id to the provided `writer`.
  void write(PacketWriter writer);
}
