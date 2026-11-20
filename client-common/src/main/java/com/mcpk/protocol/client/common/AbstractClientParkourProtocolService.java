package com.mcpk.protocol.client.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.WirePacket;
import com.mcpk.protocol.core.handshake.ClientLoginPacket;
import com.mcpk.protocol.core.handshake.ServerHelloPacket;
import com.mcpk.protocol.core.handshake.ServerLoginPacket;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.RevokePermissionPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public abstract class AbstractClientParkourProtocolService extends AbstractParkourProtocolService {

  // Concurrent, because mods may register handlers while packets arrive on the network thread.
  private final Map<Class<? extends Packet>, Set<PacketHandler<? extends Packet>>> handlers = new ConcurrentHashMap<>();

  private volatile @Nullable ClientSession session;

  protected AbstractClientParkourProtocolService() {
    super(Side.Client);
  }

  /// Registers a handler for the given packet type.
  /// Multiple handlers can be registered for the same packet type, and all will be invoked upon receipt.
  ///
  /// Handlers only receive packets that arrive within a session. By the time a handler runs,
  /// the session already reflects the packet, e.g. a granted permission is already held.
  /// The handshake is handled by the service itself.
  /// @param packetClass the class of the packet to handle
  /// @param handler     the handler to invoke when a packet of that type is received
  public <P extends Packet> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    handlers.computeIfAbsent(packetClass, k -> ConcurrentHashMap.newKeySet()).add(handler);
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

  /// Serializes the given packet and sends it to the current server.
  ///
  /// @param packet the packet to send; must be a client-to-server packet
  /// @throws IllegalArgumentException if the packet is not meant to be sent by clients
  public void sendPacket(Packet packet) {
    this.ensurePacketFlow(packet);
    this.dispatch(packet);
  }

  /// Ends the current session, if any. Platforms call this when the client disconnects.
  ///
  /// Platforms do not start the handshake themselves: the server greets the client with a
  /// [ServerHelloPacket] once the client registered the plugin channel, which platforms do by
  /// registering a receiver for it.
  protected void endSession() {
    this.session = null;
  }

  /// Called after the server completed the handshake and a new session started, on the thread
  /// that handles incoming packets. At this point the server supports the client's protocol version.
  /// Platforms may override this, e.g. to inform the player; the default does nothing.
  ///
  /// @param session the session that just started
  protected void onSessionStart(ClientSession session) {
  }

  /// Delivers an already validated packet to the current server over the platform's plugin channel.
  protected abstract void dispatch(WirePacket packet);

  /// Handles a received packet. The handshake is processed internally: the client answers a
  /// [ServerHelloPacket] with its [ClientLoginPacket] and starts a session on the
  /// [ServerLoginPacket]. Every other packet
  /// updates the session and is then dispatched to all handlers registered for its type.
  /// Packets received outside a session are dropped.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(WirePacket packet) {
    if (packet instanceof ServerHelloPacket) {
      // A new handshake; nothing from an earlier server or session is valid anymore.
      this.endSession();
      this.dispatch(new ClientLoginPacket(ParkourProtocol.VERSION));
      return;
    }
    if (packet instanceof ServerLoginPacket) {
      ClientSession started = new ClientSession();
      this.session = started;
      this.onSessionStart(started);
      return;
    }

    if (!(packet instanceof Packet)) {
      this.logger().warn("Ignoring unexpected " + packet.getClass().getSimpleName());
      return;
    }

    ClientSession current = this.session;
    if (current == null) {
      this.logger().warn("Dropping " + packet.getClass().getSimpleName() + " received outside of a session");
      return;
    }
    if (packet instanceof GrantPermissionPacket) {
      current.grantPermission(((GrantPermissionPacket) packet).getPermission());
    } else if (packet instanceof RevokePermissionPacket) {
      current.revokePermission(((RevokePermissionPacket) packet).getPermission());
    }

    Packet received = (Packet) packet;
    Set<PacketHandler<? extends Packet>> matching =
      this.handlers.getOrDefault(received.getClass(), Collections.emptySet());
    matching.forEach(handler -> ((PacketHandler) handler).handle(received));
  }
}
