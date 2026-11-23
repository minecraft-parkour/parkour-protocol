package org.mcpk.protocol.client.fabric;

import org.mcpk.protocol.core.ParkourProtocol;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/// Client entrypoint of the Parkour Protocol library.
@Slf4j
public final class ParkourProtocolClientInitializer implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    PayloadTypeRegistry.serverboundPlay().register(ParkourPacketPayload.TYPE, ParkourPacketPayload.CODEC);
    PayloadTypeRegistry.clientboundPlay().register(ParkourPacketPayload.TYPE, ParkourPacketPayload.CODEC);

    ParkourProtocolService.setup();

    log.info("ParkourProtocol successfully initialized (Version: {})", ParkourProtocol.VERSION);
  }
}
