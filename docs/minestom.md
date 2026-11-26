# Minestom Server

The `server-minestom` module listens for the `parkour:protocol` plugin channel registration, performs the
[handshake](handshake.md) and tracks protocol-capable players for you. It requires Java 25.

## Setup

The artifacts are on Maven Central:

```gradle
repositories {
  mavenCentral()
}
```

Depend on `server-minestom`. Minestom itself is not bundled, so your server provides it:

```gradle
dependencies {
  implementation "org.mcpk.protocol:server-minestom:0.1.0"
}
```

Then initialize the service once, after `MinecraftServer.init()`:

```java
MinecraftServer server = MinecraftServer.init();
ParkourProtocolService.init();
server.start("0.0.0.0", 25565);
```

## Sessions

A player's protocol [session](handshake.md#sessions) starts once their client completed the handshake, which is announced
by the `ParkourSessionStartEvent` on the global event handler. This is the entry point for your server:
from there on, packets and permissions you send reach the client.

```java
MinecraftServer.getGlobalEventHandler().addListener(ParkourSessionStartEvent.class, event -> {
  Player player = event.getPlayer().getPlayerObject();
  LOGGER.info("{} speaks parkour protocol version {}", player.getUsername(), event.getPlayer().getProtocolVersion());
});
```

## Sending packets

Send [packets](../README.md#packets) to a player by their UUID. Players whose client never completed the handshake are skipped automatically:

```java
var startPos = new DoubleVec3(0, 64, 0);
var finish = new Split(new BoundingBox(new DoubleVec3(10, 64, 10), new DoubleVec3(11, 65, 11)), IntersectionType.INTERSECT, null, null);
var packet = new ParkourJoinPacket("Example Parkour", "Hard", startPos, List.of(), finish);
ParkourProtocolService.get().sendPacket(player.getUuid(), packet);
```

## Permissions

Permissions belong to the player's session and are discarded when the player disconnects or logs in again.
Every session starts with the defaults in `CommonPermissions.DEFAULTS`, such as `parkour:highlight_landing_blocks`.
Grant and revoke them through the service, which keeps track of what the client holds:

```java
ParkourProtocolService.get().grantPermission(player.getUuid(), CommonPermissions.EXECUTE_MACROS);
ParkourProtocolService.get().revokePermission(player.getUuid(), CommonPermissions.EXECUTE_MACROS);
```
