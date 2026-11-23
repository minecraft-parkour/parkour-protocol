package org.mcpk.protocol.e2e.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mcpk.protocol.client.common.PacketHandler;
import org.mcpk.protocol.client.forge.ParkourProtocolService;
import org.mcpk.protocol.core.packet.clientbound.ParkourJoinPacket;

/// A second consumer of the library, to check that two mods receive packets at the same time.
@Mod(
  modid = "e2e-forge-b",
  useMetadata = true,
  clientSideOnly = true,
  acceptableRemoteVersions = "*",
  dependencies = "required-after:parkour-protocol"
)
public final class E2EForgeModB {

  private static final Logger LOGGER = LogManager.getLogger("e2e-forge-b");

  @Mod.EventHandler
  public void onInit(FMLInitializationEvent event) {
    ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, new PacketHandler<ParkourJoinPacket>() {
      @Override
      public void handle(ParkourJoinPacket packet) {
        String message = "received Join '" + packet.getName() + "'";
        LOGGER.info(message);
        E2EForgeModA.chat("[e2e-b] " + message);
      }
    });
    LOGGER.info("Loaded; parkour-protocol " + E2EForgeModA.libraryVersion());
  }
}
