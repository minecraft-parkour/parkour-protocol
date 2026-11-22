package org.mcpk.protocol.client.forge;

import org.mcpk.protocol.core.ParkourProtocol;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/// Client entrypoint of the Parkour Protocol library on Forge 1.8.9.
///
/// Consuming mods declare `dependencies = "required-after:parkour-protocol"` in their `@Mod`
/// annotation and then talk to the [ParkourProtocolService].
@Mod(
  modid = ParkourProtocolMod.MOD_ID,
  useMetadata = true,
  clientSideOnly = true,
  // The protocol negotiates its own version, so any server, modded or not, is acceptable.
  acceptableRemoteVersions = "*"
)
public final class ParkourProtocolMod {

  public static final String MOD_ID = "parkour-protocol";

  private static final Logger LOGGER = LogManager.getLogger(ParkourProtocolMod.class);

  @Mod.EventHandler
  public void onInit(FMLInitializationEvent event) {
    ParkourProtocolService.setup();

    LOGGER.info("ParkourProtocol successfully initialized (Version: {})", ParkourProtocol.VERSION);
  }
}
