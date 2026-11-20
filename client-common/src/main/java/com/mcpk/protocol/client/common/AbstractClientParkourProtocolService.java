package com.mcpk.protocol.client.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.RevokePermissionPacket;
import com.mcpk.protocol.core.packet.ServerHelloPacket;
import com.mcpk.protocol.core.packet.ServerLoginPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;

public abstract class AbstractClientParkourProtocolService extends AbstractParkourProtocolService {

  private final Map<Class<? extends Packet>, Set<PacketHandler<? extends Packet>>> handlers = new HashMap<>();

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
  /// @throws IllegalArgumentException if the packet is part of the handshake
  public <P extends Packet> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    if (isHandshakePacket(packetClass)) {
      throw new IllegalArgumentException(
        "Packet " + packetClass.getSimpleName() + " is part of the handshake and handled by the service");
    }
    handlers.computeIfAbsent(packetClass, k -> new HashSet<>()).add(handler);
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
  /// @throws IllegalArgumentException if the packet is not meant to be sent by clients,
  ///                                  or is part of the handshake
  public void sendPacket(Packet packet) {
    if (isHandshakePacket(packet.getClass())) {
      throw new IllegalArgumentException(
        "Packet " + packet.getClass().getSimpleName() + " is part of the handshake and cannot be sent directly");
    }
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
  protected abstract void dispatch(Packet packet);

  /// Handles a received packet. The handshake is processed internally: the client answers a
  /// [ServerHelloPacket] with its [ClientLoginPacket] and starts a session on the
  /// [ServerLoginPacket]. Every other packet
  /// updates the session and is then dispatched to all handlers registered for its type.
  /// Packets received outside a session are dropped.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(Packet packet) {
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

    Set<PacketHandler<? extends Packet>> matching =
      this.handlers.getOrDefault(packet.getClass(), Collections.emptySet());
    matching.forEach(handler -> ((PacketHandler) handler).handle(packet));
  }

  /// @return whether the packet type belongs to the internal handshake
  private static boolean isHandshakePacket(Class<? extends Packet> packetClass) {
    return packetClass == ServerHelloPacket.class
      || packetClass == ClientLoginPacket.class
      || packetClass == ServerLoginPacket.class;
  }
}
