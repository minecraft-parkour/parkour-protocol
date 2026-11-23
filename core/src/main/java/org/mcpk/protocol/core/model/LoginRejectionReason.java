package org.mcpk.protocol.core.model;

/// Why the server rejected a client's login. Sent in a rejecting
/// [org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket].
///
/// Reasons are encoded by name, so new reasons can be added without breaking older clients:
/// a client that does not know a reason reads it as `null`.
public enum LoginRejectionReason {

  /// The client speaks an older protocol version than the server supports.
  /// The player has to update their client.
  CLIENT_OUTDATED,

  /// The client speaks a newer protocol version than the server supports.
  /// The server has to update before the client can use the protocol on it.
  SERVER_OUTDATED,
}
