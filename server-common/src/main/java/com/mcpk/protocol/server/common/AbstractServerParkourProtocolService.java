package com.mcpk.protocol.server.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.ParkourProtocol;
import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.RevokePermissionPacket;
import com.mcpk.protocol.core.packet.ServerHelloPacket;
import com.mcpk.protocol.core.packet.ServerLoginPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;

@SuppressWarnings("unused")
public abstract class AbstractServerParkourProtocolService<Player extends AbstractParkourPlayer<?>>
  extends AbstractParkourProtocolService {

  private final Map<Class<? extends Packet>, Set<PacketHandler<? extends Packet>>> handlers = new HashMap<>();
  private final Map<UUID, Player> players = new HashMap<>();

  protected boolean initialized;

  protected AbstractServerParkourProtocolService() {
    super(Side.Server);
  }

  protected void ensureInitialized() {
    if (!this.initialized) {
      throw new IllegalStateException("ParkourProtocolService is not initialized");
    }
  }

  protected void ensureNotInitialized() {
    if (this.initialized) {
      throw new IllegalStateException("ParkourProtocolService is already initialized");
    }
  }

  /// Registers a handler for the given packet type.
  /// Multiple handlers can be registered for the same packet type, and all will be invoked upon receipt.
  ///
  /// The handshake is handled by the service itself; listen for the platform's session start event instead.
  ///
  /// @throws IllegalArgumentException if the packet is part of the handshake
  public <P extends Packet> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    if (isHandshakePacket(packetClass)) {
      throw new IllegalArgumentException(
        "Packet " + packetClass.getSimpleName() + " is part of the handshake and handled by the service");
    }
    handlers.computeIfAbsent(packetClass, k -> new HashSet<>()).add(handler);
  }

  /// Deserializes raw plugin message data received from a client.
  /// Malformed data is logged and dropped.
  ///
  /// @param data       the raw plugin message data
  /// @param senderName the name of the sending player, used in log messages
  /// @return the decoded packet, or `null` if the data was malformed
  protected @Nullable Packet decode(byte[] data, String senderName) {
    try {
      return this.protocol.deserialize(data);
    } catch (MalformedPacketException e) {
      this.logger().error("Received malformed parkour protocol packet from " + senderName + ": " + e.getMessage());
      return null;
    }
  }

  /// @return whether the packet type belongs to the internal handshake, which plugins can neither
  ///         handle, send nor cancel
  protected static boolean isHandshakePacket(Class<? extends Packet> packetClass) {
    return packetClass == ServerHelloPacket.class
      || packetClass == ClientLoginPacket.class
      || packetClass == ServerLoginPacket.class;
  }

  /// Handles a received packet. The handshake is processed internally;
  /// every other packet is dispatched to all handlers registered for its type.
  /// An exception thrown by one handler is logged and does not prevent the others from running.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(Packet packet, UUID sender) {
    if (packet instanceof ClientLoginPacket) {
      this.handleLogin((ClientLoginPacket) packet, sender);
      return;
    }

    Set<PacketHandler<? extends Packet>> matching =
      this.handlers.getOrDefault(packet.getClass(), Collections.emptySet());

    for (PacketHandler handler : matching) {
      try {
        handler.handle(packet, sender);
      } catch (Exception e) {
        this.logger().error(
          "Failed to handle parkour protocol packet " + packet.getClass().getSimpleName() + " from " + sender, e);
      }
    }
  }

  public @Nullable Player getPlayer(UUID uuid) {
    return this.players.get(uuid);
  }

  public Collection<Player> getPlayers() {
    return this.players.values();
  }

  /// Starts the handshake by sending a [ServerHelloPacket]. Platforms call this once a player in
  /// the play phase has registered the protocol's plugin channel, which is how a client announces
  /// that it speaks the protocol. The client answers with a [ClientLoginPacket].
  ///
  /// @param uuid the player that registered the channel
  protected void startHandshake(UUID uuid) {
    this.sendHandshake(uuid, new ServerHelloPacket());
  }

  /// Completes the handshake: answers the client's login with a [ServerLoginPacket], which starts a
  /// new session, and then announces the session through the platform's session start event.
  ///
  /// Any previous session of the same player is replaced, discarding its permissions.
  /// A client speaking an unsupported protocol version is not answered and gets no session,
  /// so it is treated like a client without the protocol.
  private void handleLogin(ClientLoginPacket packet, UUID sender) {
    // The client discards its session before logging in, so a previous one is over either way.
    this.players.remove(sender);

    if (!ParkourProtocol.isSupportedVersion(packet.getProtocolVersion())) {
      this.logger().warn("Rejecting parkour protocol login from " + sender + ": unsupported protocol version "
        + packet.getProtocolVersion() + " (server speaks " + ParkourProtocol.VERSION + ")");
      return;
    }

    Player player = this.createPlayer(packet, sender);
    if (player == null) {
      return;
    }

    this.players.put(sender, player);
    this.sendHandshake(sender, new ServerLoginPacket());
    this.callSessionStartEvent(player);
  }

  /// Creates the protocol player for an accepted login.
  ///
  /// @return the player, or `null` if the sender is no longer online
  protected abstract @Nullable Player createPlayer(ClientLoginPacket packet, UUID sender);

  /// Fires the platform's event announcing that a player's protocol session started.
  protected abstract void callSessionStartEvent(Player player);

  /// Ends the protocol session of the given player, discarding all of its state.
  public void onPlayerQuit(UUID uuid) {
    this.players.remove(uuid);
  }

  /// Grants a permission to a player for the rest of their current session.
  /// Does nothing if the player has no session or already holds the permission.
  ///
  /// @return `true` if the permission was newly granted
  public boolean grantPermission(UUID uuid, String permission) {
    Player player = this.players.get(uuid);
    if (player == null || !player.addPermission(permission)) {
      return false;
    }
    this.send(uuid, new GrantPermissionPacket(permission));
    return true;
  }

  /// Revokes a permission from a player for the rest of their current session.
  /// Does nothing if the player has no session or does not hold the permission.
  ///
  /// @return `true` if the permission was revoked
  public boolean revokePermission(UUID uuid, String permission) {
    Player player = this.players.get(uuid);
    if (player == null || !player.removePermission(permission)) {
      return false;
    }
    this.send(uuid, new RevokePermissionPacket(permission));
    return true;
  }

  /// Sends a packet to a player. Players without a protocol session are skipped.
  ///
  /// Packets that make up the handshake or the session lifecycle ([ServerHelloPacket],
  /// [ServerLoginPacket], [GrantPermissionPacket] and [RevokePermissionPacket]) cannot be sent directly, because the service has to keep
  /// track of what the client knows. Use [#grantPermission] and [#revokePermission] instead.
  ///
  /// @param recipient the UUID of the receiving player
  /// @param packet    the packet to send; must be a server-to-client packet
  /// @throws IllegalArgumentException if the packet is not meant to be sent by servers,
  ///                                  or is managed by the session lifecycle
  public void sendPacket(UUID recipient, Packet packet) {
    if (isHandshakePacket(packet.getClass())
      || packet instanceof GrantPermissionPacket
      || packet instanceof RevokePermissionPacket) {
      throw new IllegalArgumentException(
        "Packet " + packet.getClass().getSimpleName() + " is managed by the session lifecycle and cannot be sent directly");
    }
    this.send(recipient, packet);
  }

  private void send(UUID recipient, Packet packet) {
    this.ensurePacketFlow(packet);

    Player player = this.players.get(recipient);
    if (player != null) {
      this.dispatch(player, packet);
    }
  }

  /// Delivers an already validated packet to a player over the platform's plugin channel,
  /// firing the platform's cancellable send event first.
  protected abstract void dispatch(Player player, Packet packet);

  /// Delivers a handshake packet to an online player over the platform's plugin channel.
  /// The player may not have a session yet, and the platform's send event is not fired,
  /// because the handshake cannot be cancelled.
  protected abstract void sendHandshake(UUID recipient, Packet packet);
}
