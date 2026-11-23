package org.mcpk.protocol.e2e.minestom;

import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPacketOutEvent;
import net.minestom.server.event.player.PlayerPluginMessageEvent;
import net.minestom.server.network.packet.server.common.PluginMessagePacket;
import org.mcpk.protocol.core.ParkourProtocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/// Watches the `parkour:protocol` channel in both directions and logs every packet on it.
///
/// Reports a `VIOLATION` if the server sends a player anything other than the `ServerHelloPacket`
/// before that player's client sent its `ClientLoginPacket`.
final class HandshakeMonitor {

  private static final Logger LOGGER = LoggerFactory.getLogger("e2e.monitor");

  /// Packet names by id, as registered in `ParkourProtocol`.
  private static final String[] NAMES = {
    "ServerHello", "ClientLogin", "ServerLoginResult", "GrantPermission", "RevokePermission",
    "ParkourJoin", "ParkourLeave", "AddLandingBlock", "RemoveLandingBlock"
  };
  private static final int SERVER_HELLO = 0;
  private static final int CLIENT_LOGIN = 1;

  private static final Set<UUID> LOGGED_IN = ConcurrentHashMap.newKeySet();
  private static final AtomicInteger VIOLATIONS = new AtomicInteger();

  private HandshakeMonitor() {
  }

  static void register(GlobalEventHandler events) {
    events.addListener(PlayerPluginMessageEvent.class, event -> {
      if (!event.getIdentifier().equals(ParkourProtocol.MESSENGER_CHANNEL)) {
        return;
      }
      int id = packetId(event.getMessage());
      if (id == CLIENT_LOGIN) {
        LOGGED_IN.add(event.getPlayer().getUuid());
      }
      LOGGER.info("<- {} from {}", name(id), event.getPlayer().getUsername());
    });

    events.addListener(PlayerPacketOutEvent.class, event -> {
      if (!(event.getPacket() instanceof PluginMessagePacket(String channel, byte[] data))
        || !channel.equals(ParkourProtocol.MESSENGER_CHANNEL)) {
        return;
      }
      int id = packetId(data);
      String player = event.getPlayer().getUsername();
      if (id != SERVER_HELLO && !LOGGED_IN.contains(event.getPlayer().getUuid())) {
        LOGGER.error("VIOLATION #{}: sent {} to {} before their client sent ClientLogin",
          VIOLATIONS.incrementAndGet(), name(id), player);
        return;
      }
      LOGGER.info("-> {} to {}", name(id), player);
    });

    events.addListener(PlayerDisconnectEvent.class, event -> {
      LOGGED_IN.remove(event.getPlayer().getUuid());
      LOGGER.info("{} disconnected; violations so far: {}", event.getPlayer().getUsername(), VIOLATIONS.get());
    });
  }

  private static String name(int id) {
    return id >= 0 && id < NAMES.length ? NAMES[id] : "unknown packet " + id;
  }

  /// Reads the leading varint packet id, or returns -1 if the data is not a valid varint.
  private static int packetId(byte[] data) {
    int value = 0;
    for (int i = 0; i < Math.min(data.length, 5); i++) {
      value |= (data[i] & 0x7F) << (7 * i);
      if ((data[i] & 0x80) == 0) {
        return value;
      }
    }
    return -1;
  }
}
