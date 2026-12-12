package org.mcpk.protocol.client.common;

/// Listens for the start and end of protocol [sessions][ClientSession], e.g. to clear what a mod
/// shows about the current server's parkour once the session it came from ends.
///
/// Both methods do nothing by default, so implement only the ones you need.
/// They run on the thread that handles incoming packets.
public interface ClientSessionListener {

  /// Called after a session started. From now on, packet handlers receive the server's packets.
  ///
  /// @param session the session that just started, already returned by `getSession()`
  default void onSessionStart(ClientSession session) {
  }

  /// Called after a session ended, because the client disconnected, the server started a new
  /// handshake or rejected the login, or a new session replaced it.
  /// Discard everything you kept from this session: none of it is valid anymore.
  ///
  /// @param session the session that just ended, no longer returned by `getSession()`
  default void onSessionEnd(ClientSession session) {
  }
}
