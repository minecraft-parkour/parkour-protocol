package org.mcpk.protocol.e2e.minestom;

import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.timer.TaskSchedule;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.e2e.E2EScenario;
import org.mcpk.protocol.server.minestom.ParkourProtocolService;
import org.mcpk.protocol.server.minestom.event.ParkourSessionStartEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/// A flat Minestom server that plays the [E2EScenario] to every player whose session started.
///
/// Usage: `run [port]`, port 25566 by default so it can run next to the Paper test server.
public final class E2EMinestomServer {

  private static final Logger LOGGER = LoggerFactory.getLogger("e2e");

  private E2EMinestomServer() {
  }

  public static void main(String[] args) {
    int port = args.length > 0 ? Integer.parseInt(args[0]) : 25566;

    MinecraftServer server = MinecraftServer.init();
    GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

    InstanceContainer instance = MinecraftServer.getInstanceManager().createInstanceContainer();
    instance.setGenerator(unit -> unit.modifier().fillHeight(0, 64, Block.GRASS_BLOCK));
    instance.setChunkSupplier(LightingChunk::new);

    // Registered before the service, so it sees the client's login before the service answers it.
    HandshakeMonitor.register(events);
    ParkourProtocolService.init();

    events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
      event.setSpawningInstance(instance);
      event.getPlayer().setRespawnPoint(new Pos(0.5, 64, 0.5));
      // The player has no session yet, so the service must not send this. The monitor reports it if it does.
      tryEarlySend(event.getPlayer(), "configuration");
    });

    events.addListener(PlayerSpawnEvent.class, event -> {
      if (!event.isFirstSpawn()) {
        return;
      }
      Player player = event.getPlayer();
      player.setGameMode(GameMode.CREATIVE);
      player.sendMessage(Component.text("[e2e] Minestom test server. The scenario plays once your session starts; /e2e replays it."));
      tryEarlySend(player, "first spawn");
    });

    events.addListener(ParkourSessionStartEvent.class, event -> {
      Player player = event.getPlayer().getPlayerObject();
      LOGGER.info("Session started for {} (protocol version {})", player.getUsername(), event.getPlayer().getProtocolVersion());
      player.sendMessage(Component.text("[e2e] Session started (protocol version " + event.getPlayer().getProtocolVersion() + ")"));
      // Delayed, so the scenario also works when sent from outside the handshake's call stack.
      player.scheduler().buildTask(() -> playScenario(player)).delay(TaskSchedule.seconds(1)).schedule();
    });

    Command command = new Command("e2e");
    command.setDefaultExecutor((sender, context) -> {
      if (sender instanceof Player player) {
        playScenario(player);
      } else {
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(E2EMinestomServer::playScenario);
      }
    });
    MinecraftServer.getCommandManager().register(command);

    server.start("0.0.0.0", port);
    LOGGER.info("E2E Minestom server listening on port {}", port);
  }

  private static void tryEarlySend(Player player, String phase) {
    if (ParkourProtocolService.get().getPlayer(player.getUuid()) != null) {
      LOGGER.info("{} already has a session at {}, skipping the early send check", player.getUsername(), phase);
      return;
    }
    LOGGER.info("Trying to send a packet to {} at {}, before the handshake; the service must drop it", player.getUsername(), phase);
    ParkourProtocolService.get().sendPacket(player.getUuid(), E2EScenario.packets().get(1));
    ParkourProtocolService.get().grantPermission(player.getUuid(), CommonPermissions.EXECUTE_MACROS);
  }

  private static void playScenario(Player player) {
    UUID uuid = player.getUuid();
    ParkourProtocolService service = ParkourProtocolService.get();
    if (service.getPlayer(uuid) == null) {
      player.sendMessage(Component.text("[e2e] You have no protocol session, nothing to send."));
      return;
    }

    LOGGER.info("Playing the scenario to {}", player.getUsername());
    for (ClientboundPacket packet : E2EScenario.packets()) {
      if (packet instanceof GrantPermissionPacket grant) {
        if (!service.grantPermission(uuid, grant.getPermission())) {
          LOGGER.warn("grantPermission returned false; the client will miss the grant");
        }
      } else if (packet instanceof RevokePermissionPacket revoke) {
        if (!service.revokePermission(uuid, revoke.getPermission())) {
          LOGGER.warn("revokePermission returned false; the client will miss the revoke");
        }
      } else {
        service.sendPacket(uuid, packet);
      }
    }
    player.sendMessage(Component.text("[e2e] Sent " + E2EScenario.packets().size() + " scenario packets."));
  }
}
