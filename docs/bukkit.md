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

There are two ways to use the library.

### Shaded into your plugin

Depend on `server-bukkit` and shade it into your plugin jar (e.g. with the [Shadow](https://gradleup.com/shadow/) plugin):

```gradle
dependencies {
  implementation "org.mcpk.protocol:server-bukkit:0.1.0"
}
```

Then initialize the service once in your plugin:

```java
public class MyPlugin extends JavaPlugin {

  @Override
  public void onEnable() {
    ParkourProtocolService.init(this);
  }
}
```

### As a standalone plugin

The `server-bukkit` artifact also comes as a standalone plugin named `ParkourProtocol`: the jar with the `plugin` classifier
(`server-bukkit-0.1.0-plugin.jar`), which bundles everything it needs. Install it in the server's `plugins/` folder,
list it under `depend` in your `plugin.yml`, and use `compileOnly` instead of `implementation`.
The plugin then initializes the service itself, so you skip the `init` call.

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
