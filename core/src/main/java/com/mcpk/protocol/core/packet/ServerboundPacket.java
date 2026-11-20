package com.mcpk.protocol.core.packet;

/// A packet sent by the client to the server.
///
/// Client mods send these and server plugins handle them. The APIs only accept packets of the
/// matching direction, so sending or handling one on the wrong side does not compile.
public interface ServerboundPacket extends Packet {
}
