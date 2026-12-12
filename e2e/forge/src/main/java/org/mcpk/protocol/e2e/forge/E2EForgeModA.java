package org.mcpk.protocol.e2e.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mcpk.protocol.client.common.ClientSession;
import org.mcpk.protocol.client.common.ClientSessionListener;
import org.mcpk.protocol.client.common.PacketHandler;
import org.mcpk.protocol.client.forge.ParkourProtocolService;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.AddLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourJoinPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourLeavePacket;
import org.mcpk.protocol.core.packet.clientbound.RemoveLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.e2e.E2EReport;

/// Registers a handler for every clientbound packet and checks the server's scenario with an [E2EReport].
/// Also logs every session start and end, with the thread it ran on and the permission state.
/// `/e2e` prints the result.
@Mod(
  modid = "e2e-forge-a",
  useMetadata = true,
  clientSideOnly = true,
  acceptableRemoteVersions = "*",
  // As documented in docs/forge.md.
  dependencies = "required-after:parkour-protocol"
)
public final class E2EForgeModA {

  private static final Logger LOGGER = LogManager.getLogger("e2e-forge-a");

  private final E2EReport report = new E2EReport();

  @Mod.EventHandler
  public void onInit(FMLInitializationEvent event) {
    register(GrantPermissionPacket.class);
    register(RevokePermissionPacket.class);
    register(ParkourJoinPacket.class);
    register(ParkourLeavePacket.class);
    register(AddLandingBlockPacket.class);
    register(RemoveLandingBlockPacket.class);
    registerSessionListener();

    ClientCommandHandler.instance.registerCommand(new E2ECommand());
    LOGGER.info("Loaded; parkour-protocol " + libraryVersion());
  }

  private <P extends ClientboundPacket> void register(Class<P> type) {
    final ParkourProtocolService service = ParkourProtocolService.get();
    service.registerHandler(type, new PacketHandler<P>() {
      @Override
      public void handle(P packet) {
        boolean onClientThread = Minecraft.getMinecraft().isCallingFromMinecraftThread();
        String result = report.record(packet, service.getSession(), service.hasPermission(CommonPermissions.EXECUTE_MACROS));
        if (!onClientThread) {
          result = "FAIL handler ran off the client thread; " + result;
        }
        LOGGER.info(result);
        chat("[e2e-a] " + result);
        if (report.passed()) {
          LOGGER.info(report.summary());
          chat("[e2e-a] " + report.summary());
        }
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
        String thread = Minecraft.getMinecraft().isCallingFromMinecraftThread()
          ? "on the client thread" : "FAIL off the client thread (" + Thread.currentThread().getName() + ")";
        String line = "[session] " + message + ", " + thread;
        LOGGER.info(line);
        chat("[e2e-a] " + line);
      }
    });
  }

  /// @return a short id that tells sessions apart in the log, or `none`
  private static String id(ClientSession session) {
    return session == null ? "none" : "#" + Integer.toHexString(System.identityHashCode(session));
  }

  static String libraryVersion() {
    ModContainer library = Loader.instance().getIndexedModList().get("parkour-protocol");
    return library == null ? "missing" : library.getVersion() + " from " + library.getSource().getName();
  }

  static void chat(String message) {
    Minecraft minecraft = Minecraft.getMinecraft();
    if (minecraft.ingameGUI != null) {
      // Chat lines do not wrap on newlines, so print each line on its own.
      for (String line : message.split("\n")) {
        minecraft.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(line));
      }
    }
  }

  private final class E2ECommand extends CommandBase {

    @Override
    public String getCommandName() {
      return "e2e";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
      return "/e2e";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
      return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
      ParkourProtocolService service = ParkourProtocolService.get();
      chat("[e2e-a] session: " + (service.getSession() != null ? "active" : "none")
        + ", EXECUTE_MACROS: " + service.hasPermission(CommonPermissions.EXECUTE_MACROS));
      chat("[e2e-a] parkour-protocol " + libraryVersion());
      chat("[e2e-a] " + report.summary());
    }
  }
}
