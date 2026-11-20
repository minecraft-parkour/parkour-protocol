package com.mcpk.protocol.core.packet;

/// A packet sent by the server to the client.
///
/// Server plugins send these and client mods handle them. The APIs only accept packets of the
/// matching direction, so sending or handling one on the wrong side does not compile.
public interface ClientboundPacket extends Packet {
}
