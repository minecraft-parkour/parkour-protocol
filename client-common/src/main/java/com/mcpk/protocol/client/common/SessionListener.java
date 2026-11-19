package com.mcpk.protocol.client.common;

/// Gets notified when a protocol session with a server starts or ends.
public interface SessionListener {

  /// Called after the server started a new session.
  /// @param session the new session, already holding the state sent by the server
  default void onSessionStart(ClientSession session) {
  }

  /// Called after a session ended, either because the client disconnected or
  /// because the server started a new one. All state of the session is discarded.
  /// @param session the session that ended
  default void onSessionEnd(ClientSession session) {
  }
}
