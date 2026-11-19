package com.mcpk.protocol.server.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.exception.MalformedPacketException;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.RevokePermissionPacket;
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

  public <P extends Packet> void registerHandler(Class<P> packetClass, PacketHandler<P> handler) {
    handlers.computeIfAbsent(packetClass, k -> new HashSet<>()).add(handler);
  }

  /// @return the logger backed by the platform's logging system
  protected abstract ProtocolLogger logger();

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

  /// Dispatches a received packet to all handlers registered for its type.
  /// An exception thrown by one handler is logged and does not prevent the others from running.
  @SuppressWarnings({"unchecked", "rawtypes"})
  protected void handleIncoming(Packet packet, UUID sender) {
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

  /// Starts a new protocol session for a player whose login was accepted.
  /// Called by the platform's login handler; plugins normally do not need to call it.
  ///
  /// Any previous session of the same player is replaced, discarding its permissions.
  /// The platform's login event is fired before the session start is sent, so permissions
  /// granted by its listeners arrive with the [ServerLoginPacket] instead of as separate packets.
  ///
  /// @param player the player starting the session
  public void startSession(Player player) {
    this.players.put(player.getUuid(), player);
    this.callLoginEvent(player);

    // A login listener may have kicked the player or the player may have quit meanwhile.
    if (this.players.get(player.getUuid()) != player) {
      return;
    }

    player.markSessionStarted();
    this.send(player.getUuid(), new ServerLoginPacket(new HashSet<>(player.getPermissions())));
  }

  /// Fires the platform's event announcing that a player completed the login handshake.
  protected abstract void callLoginEvent(Player player);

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
    if (player.isSessionStarted()) {
      this.send(uuid, new GrantPermissionPacket(permission));
    }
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
    if (player.isSessionStarted()) {
      this.send(uuid, new RevokePermissionPacket(permission));
    }
    return true;
  }

  /// Sends a packet to a player. Players without a protocol session are skipped.
  ///
  /// Packets that make up the session lifecycle ([ServerLoginPacket], [GrantPermissionPacket]
  /// and [RevokePermissionPacket]) cannot be sent directly, because the service has to keep
  /// track of what the client knows. Use [#grantPermission] and [#revokePermission] instead.
  ///
  /// @param recipient the UUID of the receiving player
  /// @param packet    the packet to send; must be a server-to-client packet
  /// @throws IllegalArgumentException if the packet is not meant to be sent by servers,
  ///                                  or is managed by the session lifecycle
  public void sendPacket(UUID recipient, Packet packet) {
    if (packet instanceof ServerLoginPacket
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

  /// Delivers an already validated packet to a player over the platform's plugin channel.
  protected abstract void dispatch(Player player, Packet packet);
}
