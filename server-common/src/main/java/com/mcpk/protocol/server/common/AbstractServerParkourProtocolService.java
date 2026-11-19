package com.mcpk.protocol.server.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
import com.mcpk.protocol.core.exception.MalformedPacketException;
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

  public void onPlayerJoin(Player player) {
    this.players.put(player.getUuid(), player);
  }

  public void onPlayerQuit(UUID uuid) {
    this.players.remove(uuid);
  }

  public abstract void sendPacket(UUID recipient, Packet packet);
}
