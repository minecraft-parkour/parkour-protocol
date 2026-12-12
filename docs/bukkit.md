# Bukkit Server

The `server-bukkit` module registers the `parkour:protocol` plugin channel, performs the [handshake](handshake.md)
and tracks protocol-capable players for you.

## Setup

The artifacts are on Maven Central:

```gradle
repositories {
  mavenCentral()
}
```

The library runs as a standalone plugin named `ParkourProtocol`: `server-bukkit-0.2.0-plugin.jar`, which bundles
everything it needs. It is not on Maven Central: server owners download it from the
[releases](https://github.com/minecraft-parkour/parkour-protocol/releases) and install it in the `plugins/` folder
next to your plugin, so link to it in your plugin's install instructions. The plugin initializes the service
itself, and every plugin that uses the protocol shares it.

Compile against the `server-bukkit` jar from Maven Central, which holds only the API. The plugin provides it at runtime:

```gradle
dependencies {
  compileOnly "org.mcpk.protocol:server-bukkit:0.2.0"
}
```

and depend on the plugin in your `plugin.yml`, so it is enabled before yours:

```yaml
depend: [ParkourProtocol]
```

Use `softdepend` instead if your plugin should also run without it. Then check that the plugin is enabled before
touching any protocol class.

Do not shade `server-bukkit` into your plugin jar. Only one copy of the library can handle the `parkour:protocol`
channel, and a shaded copy is never initialized: `ParkourProtocolService.get()` throws an `IllegalStateException`.

### Versions

All plugins on a server share the one installed `ParkourProtocol` plugin. Build against the oldest version that
has what you need, and require at least that version in your install instructions: a plugin compiled against
a newer version can fail with `NoSuchMethodError` or `NoClassDefFoundError` on a server that has an older one.

## Sessions

A player's protocol [session](handshake.md#sessions) starts once their client completed the handshake, which is announced
by the `ParkourSessionStartEvent`. This is the entry point for your plugin: from there on, packets and permissions you send reach the client.

```java
@EventHandler
public void onSessionStart(ParkourSessionStartEvent event) {
  Player player = event.getPlayer().getPlayerObject();
  LOGGER.info(player.getName() + " speaks parkour protocol version " + event.getPlayer().getProtocolVersion());
}
```

## Sending packets

Send [packets](../README.md#packets) to a player by their UUID. Players whose client never completed the handshake are skipped automatically:

```java
var startPos = new DoubleVec3(0, 64, 0);
var split = new Split(new BoundingBox(new DoubleVec3(5, 64, 5), new DoubleVec3(6, 65, 6)), IntersectionType.INTERSECT_XZ_SAME_Y, "Ladder", null);
var finish = new Split(new BoundingBox(new DoubleVec3(10, 64, 10), new DoubleVec3(11, 65, 11)), IntersectionType.INTERSECT, null, null);
var packet = new ParkourJoinPacket("Example Parkour", "Hard", startPos, List.of(split), finish);
ParkourProtocolService.get().sendPacket(player.getUniqueId(), packet);
```

## Permissions

Permissions belong to the player's session and are discarded when the player quits or logs in again.
Every session starts with the defaults in `CommonPermissions.DEFAULTS`, such as `parkour:highlight_landing_blocks`.
Grant and revoke them through the service, which keeps track of what the client holds:

```java
ParkourProtocolService.get().grantPermission(player.getUniqueId(), CommonPermissions.EXECUTE_MACROS);
ParkourProtocolService.get().revokePermission(player.getUniqueId(), CommonPermissions.EXECUTE_MACROS);
```
