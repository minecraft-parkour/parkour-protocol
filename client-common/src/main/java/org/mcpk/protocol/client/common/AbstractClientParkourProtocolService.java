package org.mcpk.protocol.client.common;

import org.mcpk.protocol.core.AbstractParkourProtocolService;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.exception.PacketTooLargeException;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.packet.ServerboundPacket;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public abstract class AbstractClientParkourProtocolService extends AbstractParkourProtocolService {

  // Concurrent, because mods may register handlers while packets arrive on the network thread.
  private final Map<Class<? extends ClientboundPacket>, Set<PacketHandler<? extends ClientboundPacket>>> handlers =
    new ConcurrentHashMap<>();

  private final List<ClientSessionListener> sessionListeners = new CopyOnWriteArrayList<>();

  // Atomic, so that a session ends exactly once even if the platform ends it from another thread.
  private final AtomicReference<@Nullable ClientSession> session = new AtomicReference<>();

  /// Registers a handler for the given packet type.
  /// Multiple handlers can be registered for the same packet type, and all will be invoked upon receipt.
  ///
  /// Handlers only receive packets that arrive within a session. By the time a handler runs,
  /// the session already reflects the packet, e.g. a granted permission is already held.
  /// The handshake is handled by the service itself.
  /// @param packetClass the class of the packet to handle
  /// @param handler     the handler to invoke when a packet of that type is received
  public <P extends ClientboundPacket> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    handlers.computeIfAbsent(packetClass, k -> ConcurrentHashMap.newKeySet()).add(handler);
  }

  /// Registers a listener that is told when a session starts or ends, in registration order.
  /// A listener registered during a session is not told about that session's start: check
  /// [#getSession()] for it.
  ///
  /// @param listener the listener to register
  public void registerSessionListener(ClientSessionListener listener) {
    this.sessionListeners.add(listener);
  }

  /// @return the current session, or `null` if the server has not started one
  public @Nullable ClientSession getSession() {
    return this.session.get();
  }

  /// @return whether the permission is held in the current session, either by default or because
  ///         the server granted it; always `false` without a session
  public boolean hasPermission(String permission) {
    ClientSession current = this.session.get();
    return current != null && current.hasPermission(permission);
  }

  /// Serializes the given packet and sends it to the current server.
  ///
  /// @param packet the packet to send
  /// @throws PacketTooLargeException if the serialized packet is longer than [ParkourProtocol#MAX_PACKET_SIZE] bytes
  public void sendPacket(ServerboundPacket packet) {
    this.dispatch(packet);
  }

  /// Ends the current session, if any. Platforms call this when the client disconnects.
  ///
  /// Platforms do not start the handshake themselves: the server greets the client with a
  /// [ServerHelloPacket] once the client registered the plugin channel, which platforms do by
  /// registering a receiver for it.
  protected void endSession() {
    ClientSession ended = this.session.getAndSet(null);
    if (ended != null) {
      this.notifySessionListeners(listener -> listener.onSessionEnd(ended), "end");
    }
  }

  /// Called after the server completed the handshake and a new session started, on the thread
  /// that handles incoming packets. At this point the server supports the client's protocol version.
  /// Platforms may override this, e.g. to inform the player; the default does nothing.
  ///
  /// @param session the session that just started
  protected void onSessionStart(ClientSession session) {
  }

  /// Called after the server rejected the client's login, on the thread that handles incoming
  /// packets. No session starts, so the client is treated like one on a server without the protocol.
  /// Platforms may override this, e.g. to inform the player; the default logs the rejection.
  ///
  /// @param reason why the server rejected the login, or `null` if it gave no reason or one this
  ///               client does not know
  protected void onLoginRejected(@Nullable LoginRejectionReason reason) {
    this.logger().warn("Server rejected parkour protocol login: "
      + (reason == null ? "unknown reason" : reason.name()));
  }

  /// Delivers an already validated packet to the current server over the platform's plugin channel.
  protected abstract void dispatch(WirePacket packet);

  /// Handles a received packet. The handshake is processed internally: the client answers a
  /// [ServerHelloPacket] with its [ClientLoginPacket] and starts a session on a successful
  /// [ServerLoginResultPacket]. Every other packet
  /// updates the session and is then dispatched to all handlers registered for its type.
  /// Packets received outside a session are dropped.
  /// An exception thrown by one handler is logged and does not prevent the others from running.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(WirePacket packet) {
    if (packet instanceof ServerHelloPacket) {
      // A new handshake; nothing from an earlier server or session is valid anymore.
      this.endSession();
      this.dispatch(new ClientLoginPacket(ParkourProtocol.VERSION));
      return;
    }
    if (packet instanceof ServerLoginResultPacket) {
      ServerLoginResultPacket login = (ServerLoginResultPacket) packet;
      if (!login.isSuccess()) {
        this.endSession();
        this.onLoginRejected(login.getReason());
        return;
      }
      ClientSession started = new ClientSession();
      ClientSession replaced = this.session.getAndSet(started);
      if (replaced != null) {
        this.notifySessionListeners(listener -> listener.onSessionEnd(replaced), "end");
      }
      this.onSessionStart(started);
      this.notifySessionListeners(listener -> listener.onSessionStart(started), "start");
      return;
    }

    if (!(packet instanceof ClientboundPacket)) {
      this.logger().warn("Ignoring unexpected " + packet.getClass().getSimpleName());
      return;
    }

    ClientSession current = this.session.get();
    if (current == null) {
      this.logger().warn("Dropping " + packet.getClass().getSimpleName() + " received outside of a session");
      return;
    }
    if (packet instanceof GrantPermissionPacket) {
      current.grantPermission(((GrantPermissionPacket) packet).getPermission());
    } else if (packet instanceof RevokePermissionPacket) {
      current.revokePermission(((RevokePermissionPacket) packet).getPermission());
    }

    ClientboundPacket received = (ClientboundPacket) packet;
    Set<PacketHandler<? extends ClientboundPacket>> matching =
      this.handlers.getOrDefault(received.getClass(), Collections.emptySet());

    for (PacketHandler handler : matching) {
      try {
        handler.handle(received);
      } catch (Exception e) {
        this.logger().error(
          "Failed to handle parkour protocol packet " + packet.getClass().getSimpleName(), e);
      }
    }
  }

  private void notifySessionListeners(Consumer<ClientSessionListener> event, String name) {
    for (ClientSessionListener listener : this.sessionListeners) {
      try {
        event.accept(listener);
      } catch (Exception e) {
        this.logger().error("Failed to notify parkour protocol session listener of session " + name, e);
      }
    }
  }
}
