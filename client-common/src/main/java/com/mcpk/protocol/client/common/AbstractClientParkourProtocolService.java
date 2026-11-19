package com.mcpk.protocol.client.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.RevokePermissionPacket;
import com.mcpk.protocol.core.packet.ServerLoginPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class AbstractClientParkourProtocolService extends AbstractParkourProtocolService {

  private final Map<Class<? extends Packet>, Set<PacketHandler<? extends Packet>>> handlers = new HashMap<>();
  private final List<SessionListener> sessionListeners = new CopyOnWriteArrayList<>();

  private volatile @Nullable ClientSession session;

  protected AbstractClientParkourProtocolService() {
    super(Side.Client);
  }

  /// Registers a handler for the given packet type.
  /// Multiple handlers can be registered for the same packet type, and all will be invoked upon receipt.
  ///
  /// Handlers only receive packets that arrive within a session. By the time a handler runs,
  /// the session already reflects the packet, e.g. a granted permission is already held.
  /// @param packetClass the class of the packet to handle
  /// @param handler     the handler to invoke when a packet of that type is received
  public <P extends Packet> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    handlers.computeIfAbsent(packetClass, k -> new HashSet<>()).add(handler);
  }

  /// Registers a listener that is notified when sessions start and end.
  public void registerSessionListener(SessionListener listener) {
    this.sessionListeners.add(listener);
  }

  /// @return the current session, or `null` if the server has not started one
  public @Nullable ClientSession getSession() {
    return this.session;
  }

  /// @return whether the server granted the permission in the current session;
  ///         always `false` without a session
  public boolean hasPermission(String permission) {
    ClientSession current = this.session;
    return current != null && current.hasPermission(permission);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(Packet packet) {
    if (packet instanceof ServerLoginPacket) {
      this.endSession();
      this.startSession((ServerLoginPacket) packet);
    } else {
      ClientSession current = this.session;
      if (current == null) {
        this.warn("Dropping " + packet.getClass().getSimpleName() + " received outside of a session");
        return;
      }
      if (packet instanceof GrantPermissionPacket) {
        current.grantPermission(((GrantPermissionPacket) packet).getPermission());
      } else if (packet instanceof RevokePermissionPacket) {
        current.revokePermission(((RevokePermissionPacket) packet).getPermission());
      }
    }

    Set<PacketHandler<? extends Packet>> matching =
      this.handlers.getOrDefault(packet.getClass(), Collections.emptySet());
    matching.forEach(handler -> ((PacketHandler) handler).handle(packet));
  }

  /// Ends the current session, if any. Platforms call this when the client disconnects
  /// and before starting a new handshake.
  protected void endSession() {
    ClientSession ended = this.session;
    if (ended == null) {
      return;
    }
    this.session = null;
    this.sessionListeners.forEach(listener -> listener.onSessionEnd(ended));
  }

  private void startSession(ServerLoginPacket packet) {
    ClientSession started = new ClientSession(packet.getPermissions());
    this.session = started;
    this.sessionListeners.forEach(listener -> listener.onSessionStart(started));
  }

  /// Logs a warning through the platform's logging system.
  protected abstract void warn(String message);

  public abstract void sendPacket(Packet packet);
}
