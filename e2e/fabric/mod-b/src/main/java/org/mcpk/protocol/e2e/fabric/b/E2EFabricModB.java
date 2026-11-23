package org.mcpk.protocol.e2e.fabric.b;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.mcpk.protocol.client.fabric.ParkourProtocolService;
import org.mcpk.protocol.core.packet.clientbound.ParkourJoinPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/// A second consumer that bundles a different library version than mod-a. Fabric Loader must load
/// only the newest version, and this mod must still receive packets through it.
public final class E2EFabricModB implements ClientModInitializer {

  private static final String MOD_ID = "e2e-fabric-b";
  private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitializeClient() {
    ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet -> {
      String message = "received Join '" + packet.getName() + "'; " + versions();
      LOGGER.info(message);
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.inGameHud != null) {
        client.inGameHud.getChatHud().addMessage(Text.literal("[e2e-b] " + message));
      }
    });

    LOGGER.info("Loaded; {}", versions());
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
}
