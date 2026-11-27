package org.mcpk.protocol.server.common;

import org.mcpk.protocol.core.AbstractParkourProtocolService;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.ServerboundPacket;
import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.exception.MalformedPacketException;
import org.mcpk.protocol.core.exception.PacketTooLargeException;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("unused")
public abstract class AbstractServerParkourProtocolService<Player extends AbstractParkourPlayer<?>>
  extends AbstractParkourProtocolService {

  // Concurrent, because platforms like Minestom handle players on several threads.
  private final Map<Class<? extends ServerboundPacket>, Set<PacketHandler<? extends ServerboundPacket>>> handlers =
    new ConcurrentHashMap<>();
  private final Map<UUID, Player> players = new ConcurrentHashMap<>();

  protected volatile boolean initialized;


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
  /// Handlers only receive packets from players with a session.
  ///
  /// The handshake is handled by the service itself; listen for the platform's session start event instead.
  public <P extends ServerboundPacket> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    handlers.computeIfAbsent(packetClass, k -> ConcurrentHashMap.newKeySet()).add(handler);
  }

  /// Deserializes raw plugin message data received from a client.
  /// Malformed data is logged and dropped.
  ///
  /// @param data       the raw plugin message data
  /// @param senderName the name of the sending player, used in log messages
  /// @return the decoded packet, or `null` if the data was malformed
  protected @Nullable WirePacket decode(byte[] data, String senderName) {
    try {
      return this.protocol.deserialize(data);
    } catch (MalformedPacketException e) {
      this.logger().error("Received malformed parkour protocol packet from " + senderName + ": " + e.getMessage());
      return null;
    }
  }

  /// Handles a received packet. The handshake is processed internally;
  /// every other packet is dispatched to all handlers registered for its type.
  /// Packets from players without a session are dropped.
  /// An exception thrown by one handler is logged and does not prevent the others from running.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(WirePacket packet, UUID sender) {
    if (packet instanceof ClientLoginPacket) {
      this.handleLogin((ClientLoginPacket) packet, sender);
      return;
    }
    if (!(packet instanceof ServerboundPacket)) {
      this.logger().warn("Ignoring unexpected " + packet.getClass().getSimpleName() + " from " + sender);
      return;
    }

    if (!this.players.containsKey(sender)) {
      this.logger().warn("Dropping " + packet.getClass().getSimpleName() + " from " + sender
        + " received outside of a session");
      return;
    }

    ServerboundPacket received = (ServerboundPacket) packet;
    Set<PacketHandler<? extends ServerboundPacket>> matching =
      this.handlers.getOrDefault(received.getClass(), Collections.emptySet());

    for (PacketHandler handler : matching) {
      try {
        handler.handle(received, sender);
      } catch (Exception e) {
        this.logger().error(
          "Failed to handle parkour protocol packet " + packet.getClass().getSimpleName() + " from " + sender, e);
      }
    }
  }

  public @Nullable Player getPlayer(UUID uuid) {
    return this.players.get(uuid);
  }

  /// @return an unmodifiable live view of the players that currently have a session
  public Collection<Player> getPlayers() {
    return Collections.unmodifiableCollection(this.players.values());
  }

  /// Starts the handshake by sending a [ServerHelloPacket]. Platforms call this once a player in
  /// the play phase has registered the protocol's plugin channel, which is how a client announces
  /// that it speaks the protocol. The client answers with a [ClientLoginPacket].
  ///
  /// @param uuid the player that registered the channel
  protected void startHandshake(UUID uuid) {
    this.sendHandshake(uuid, new ServerHelloPacket(ParkourProtocol.VERSION));
  }

  /// Completes the handshake: answers the client's login with a [ServerLoginResultPacket], which starts a
  /// new session, and then announces the session through the platform's session start event.
  ///
  /// Any previous session of the same player is replaced, discarding its permissions.
  /// A client speaking an unsupported protocol version is rejected and gets no session,
  /// so it is treated like a client without the protocol.
  private void handleLogin(ClientLoginPacket packet, UUID sender) {
    // The client discards its session before logging in, so a previous one is over either way.
    this.players.remove(sender);

    if (!ParkourProtocol.isSupportedVersion(packet.getProtocolVersion())) {
      this.logger().warn("Rejecting parkour protocol login from " + sender + ": unsupported protocol version "
        + packet.getProtocolVersion() + " (server speaks " + ParkourProtocol.VERSION + ")");
      LoginRejectionReason reason = packet.getProtocolVersion() < ParkourProtocol.VERSION
        ? LoginRejectionReason.CLIENT_OUTDATED
        : LoginRejectionReason.SERVER_OUTDATED;
      this.sendHandshake(sender, ServerLoginResultPacket.rejected(reason));
      return;
    }

    Player player = this.createPlayer(sender, packet.getProtocolVersion());
    if (player == null) {
      return;
    }

    this.players.put(sender, player);
    // The player may have quit since createPlayer saw them online. Their quit then ran before the
    // put and removed nothing, so check again. Platforms mark a player offline before announcing
    // the quit, so either this check or onPlayerQuit removes the session.
    if (!this.isOnline(player)) {
      this.players.remove(sender, player);
      return;
    }
    this.sendHandshake(sender, ServerLoginResultPacket.accepted());
    this.callSessionStartEvent(player);
  }

  /// Creates the protocol player for an accepted login.
  ///
  /// @param uuid            the player that logged in
  /// @param protocolVersion the protocol version the client announced
  /// @return the player, or `null` if the player is no longer online
  protected abstract @Nullable Player createPlayer(UUID uuid, int protocolVersion);

  /// Whether the platform still considers this player online. It must report `false` before the
  /// platform announces the quit that leads to [#onPlayerQuit].
  protected abstract boolean isOnline(Player player);

  /// Fires the platform's event announcing that a player's protocol session started.
  protected abstract void callSessionStartEvent(Player player);

  /// Ends the protocol session of the given player, discarding all of its state.
  /// Platforms call this when the player quits.
  protected void onPlayerQuit(UUID uuid) {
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
  /// Sending a [GrantPermissionPacket] or [RevokePermissionPacket] is the same as calling
  /// [#grantPermission] or [#revokePermission], so the service keeps track of what the client holds.
  ///
  /// @param recipient the UUID of the receiving player
  /// @param packet    the packet to send
  /// @throws PacketTooLargeException if the serialized packet is longer than [ParkourProtocol#MAX_PACKET_SIZE] bytes
  public void sendPacket(UUID recipient, ClientboundPacket packet) {
    if (packet instanceof GrantPermissionPacket) {
      this.grantPermission(recipient, ((GrantPermissionPacket) packet).getPermission());
    } else if (packet instanceof RevokePermissionPacket) {
      this.revokePermission(recipient, ((RevokePermissionPacket) packet).getPermission());
    } else {
      this.send(recipient, packet);
    }
  }

  /// Sends a packet to a player with a session; players without one are skipped.
  private void send(UUID recipient, ClientboundPacket packet) {
    if (this.players.containsKey(recipient)) {
      this.transmit(recipient, this.protocol.serialize(packet));
    }
  }

  /// Sends a handshake packet, which goes out before the player has a session.
  private void sendHandshake(UUID recipient, WirePacket packet) {
    this.transmit(recipient, this.protocol.serialize(packet));
  }

  /// Delivers serialized packet data to an online player over the platform's plugin channel.
  /// Does nothing if the player is no longer online.
  protected abstract void transmit(UUID recipient, byte[] data);
}
