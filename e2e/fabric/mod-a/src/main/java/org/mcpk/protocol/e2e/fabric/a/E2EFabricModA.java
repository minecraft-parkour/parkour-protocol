package org.mcpk.protocol.e2e.fabric.a;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.mcpk.protocol.client.common.ClientSession;
import org.mcpk.protocol.client.common.ClientSessionListener;
import org.mcpk.protocol.client.fabric.ParkourProtocolService;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.AddLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourJoinPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourLeavePacket;
import org.mcpk.protocol.core.packet.clientbound.RemoveLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.e2e.E2EReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/// Registers a handler for every clientbound packet and checks the server's scenario with an [E2EReport].
/// Also logs every session start and end, with the thread it ran on and the permission state.
/// `/e2e` prints the result and which library version Fabric Loader picked.
public final class E2EFabricModA implements ClientModInitializer {

  private static final String MOD_ID = "e2e-fabric-a";
  private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private final E2EReport report = new E2EReport();

  @Override
  public void onInitializeClient() {
    register(GrantPermissionPacket.class);
    register(RevokePermissionPacket.class);
    register(ParkourJoinPacket.class);
    register(ParkourLeavePacket.class);
    register(AddLandingBlockPacket.class);
    register(RemoveLandingBlockPacket.class);
    registerSessionListener();

    ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
      dispatcher.register(ClientCommands.literal("e2e").executes(context -> {
        ParkourProtocolService service = ParkourProtocolService.get();
        chat("session: " + (service.getSession() != null ? "active" : "none")
          + ", EXECUTE_MACROS: " + service.hasPermission(CommonPermissions.EXECUTE_MACROS));
        chat(versions());
        chat(this.report.summary());
        return 1;
      })));

    LOGGER.info("Loaded; {}", versions());
  }

  private <P extends ClientboundPacket> void register(Class<P> type) {
    ParkourProtocolService service = ParkourProtocolService.get();
    service.registerHandler(type, packet -> {
      boolean onClientThread = Minecraft.getInstance().isSameThread();
      String result = this.report.record(packet, service.getSession(), service.hasPermission(CommonPermissions.EXECUTE_MACROS));
      if (!onClientThread) {
        result = "FAIL handler ran off the client thread; " + result;
      }
      LOGGER.info(result);
      chat(result);
      if (this.report.passed()) {
        LOGGER.info(this.report.summary());
        chat(this.report.summary());
      }
    });
  }

  private void registerSessionListener() {
    final ParkourProtocolService service = ParkourProtocolService.get();
    service.registerSessionListener(new ClientSessionListener() {
      @Override
      public void onSessionStart(ClientSession session) {
        log("Session " + id(session) + " started");
      }

      @Override
      public void onSessionEnd(ClientSession session) {
        log("Session " + id(session) + " ended; current session: " + id(service.getSession())
          + ", EXECUTE_MACROS: " + service.hasPermission(CommonPermissions.EXECUTE_MACROS));
      }

      private void log(String message) {
        String thread = Minecraft.getInstance().isSameThread()
          ? "on the client thread" : "FAIL off the client thread (" + Thread.currentThread().getName() + ")";
        String line = "[session] " + message + ", " + thread;
        LOGGER.info(line);
        chat(line);
      }
    });
  }

  /// @return a short id that tells sessions apart in the log, or `none`
  private static String id(ClientSession session) {
    return session == null ? "none" : "#" + Integer.toHexString(System.identityHashCode(session));
  }

  /// @return the library version this mod bundles and the one Fabric Loader actually loaded
  private static String versions() {
    String bundled = FabricLoader.getInstance().getModContainer(MOD_ID)
      .map(mod -> mod.getMetadata().getCustomValue("e2e:bundledLibrary").getAsString())
      .orElse("?");
    String loaded = FabricLoader.getInstance().getModContainer("parkour-protocol")
      .map(ModContainer::getMetadata)
      .map(metadata -> metadata.getVersion().getFriendlyString())
      .orElse("missing");
    return "bundles library " + bundled + ", Fabric Loader loaded " + loaded;
  }

  private static void chat(String message) {
    Minecraft client = Minecraft.getInstance();
    if (client.player != null) {
      client.player.sendSystemMessage(Component.literal("[e2e-a] " + message));
    }
  }
}
