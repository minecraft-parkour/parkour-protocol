package pw.rebux.demo.server;

import com.mcpk.protocol.core.packet.ClientLoginPacket;
import com.mcpk.protocol.server.bukkit.ParkourProtocolService;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class Demo extends JavaPlugin {

    @Override
    public void onEnable() {
        ParkourProtocolService.init(this);
        ParkourProtocolService.get().registerHandler(ClientLoginPacket.class, new LoginPacketHandler());

        Objects.requireNonNull(this.getCommand("join")).setExecutor(new JoinCommand());
        Objects.requireNonNull(this.getCommand("grant")).setExecutor(new GrantCommand());
    }
}
