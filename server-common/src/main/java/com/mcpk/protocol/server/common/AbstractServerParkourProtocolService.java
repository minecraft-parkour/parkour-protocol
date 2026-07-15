package com.mcpk.protocol.server.common;

import com.mcpk.protocol.core.AbstractParkourProtocolService;
import com.mcpk.protocol.core.Packet;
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

  protected void handleIncoming(Packet packet, UUID sender) {
    Set<PacketHandler<?>> matching = this.handlers.get(packet.getClass());
    matching.forEach(handler -> ((PacketHandler) handler).handle(packet, sender));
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
