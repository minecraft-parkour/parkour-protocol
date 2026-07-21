package pw.rebux.demo.client;

import com.mcpk.protocol.client.fabric.ParkourProtocolService;
import com.mcpk.protocol.core.packet.GrantPermissionPacket;
import com.mcpk.protocol.core.packet.ParkourJoinPacket;
import net.fabricmc.api.ClientModInitializer;

public class DemoClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, new ParkourJoinPacketHandler());
        ParkourProtocolService.get().registerHandler(GrantPermissionPacket.class, new PermissionPacketHandler());
    }
}
