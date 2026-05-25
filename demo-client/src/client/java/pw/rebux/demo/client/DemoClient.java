package pw.rebux.demo.client;

import com.mcpk.protocol.core.packet.ParkourJoinPacket;
import net.fabricmc.api.ClientModInitializer;

public class DemoClient implements ClientModInitializer {

    // TODO: Both client-fabric and client-forge should be standalone API mods rather than bundled libraries
    //       (Because if multiple mods implement the protocol there will be conflicts since they will all
    //       try to register the same plugin channel)
    @Override
    public void onInitializeClient() {
        ParkourProtocolService.init("DemoClient 1.0.0");
        ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, new ParkourJoinPacketHandler());
    }
}
