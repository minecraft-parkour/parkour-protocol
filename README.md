# Parkour Protocol

The standardized protocol for minecraft parkour servers and client mods.

## Philosophy

Parkour lives on many Minecraft servers, and many client-side mods exist to enhance the experience — timers, splits, visualizers, you name it.
Currently players set start and end positions by hand, reconfigure finish boxes whenever they switch servers, and re-do the same setup every time.
The server already knows what the parkour is; the client just has no standard way to ask.

Parkour Protocol is a small, standalone library that defines a common language between parkour servers and parkour-aware clients.
A server that speaks it can advertise the active parkour — its name, difficulty, start, end, checkpoints, landing blocks, or whatever else is relevant — and any client that speaks it can receive that information and do with it whatever it likes.

## Project Structure

- `core`: Shared code between client and server
- `server-common`: Server specific implementations
  - `server-bukkit`: Bukkit Plugin API
  - `server-minestom`: Minestom Server API
- `client-common`: Client specific implementations
  - `client-fabric`: Fabric Client API Mod
  - `client-forge`: Forge Client API Mod

To build the library and install it into your local Maven repository:

```sh
./gradlew build publishToMavenLocal
```

Note that consuming mods must depend on `client-fabric` as a *remapped* mod dependency
(`modImplementation`) resolved from a Maven repository. Loom reads a mod dependency's
jar metadata during its `afterEvaluate`, so a consumer cannot live in this build as a
subproject with a `project(...)` dependency — nothing can produce the remapped jar
during the configuration phase, and such a build could never configure from clean.

## Integration

All artifacts are published under the Maven group `com.mcpk.protocol`. Released versions live in a
Maven repository hosted on GitHub Pages, so add it to your `repositories`:

```gradle
repositories {
  mavenCentral()
  maven { url "https://minecraft-parkour.github.io/parkour-protocol/" }
}
```

To build against unreleased changes instead, clone this repository, run `./gradlew publishToMavenLocal`,
and add `mavenLocal()`.

### Releasing

Pushing a `v`-prefixed tag publishes that version:

```sh
git tag v0.1.0 && git push origin v0.1.0
```

The tag is the source of truth for the version — the `version` in `gradle.properties` only applies to
local and snapshot builds. Each release is layered onto the `gh-pages` branch, so earlier versions stay
available.

### Client

On Fabric, depend on the `parkour-protocol` library mod:

```gradle
dependencies {
  modImplementation "com.mcpk.protocol:client-fabric:0.1.0"
}
```

and declare it as a dependency in your `fabric.mod.json`:

```json
"depends": {
  "parkour-protocol": "*"
}
```

The library owns the plugin channel and performs the login handshake automatically; your mod only talks to the `ParkourProtocolService`:

```java
public class YourMod implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    // Receive packets from the server
    ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet ->
      LOGGER.info("Joined parkour {}", packet.getName()));
  }
}
```

On Forge 1.8.9, depend on the `client-forge` library mod as a remapped mod dependency
(e.g. with [Essential Loom](https://github.com/EssentialGG/architectury-loom)):

```gradle
dependencies {
  modImplementation "com.mcpk.protocol:client-forge:0.1.0"
}
```

and declare it as a dependency in your `@Mod` annotation, so it initializes before your mod:

```java
@Mod(modid = "yourmod", dependencies = "required-after:parkour-protocol")
public class YourMod {

  @Mod.EventHandler
  public void onInit(FMLInitializationEvent event) {
    ParkourProtocolService.get().registerHandler(ParkourJoinPacket.class, packet ->
      LOGGER.info("Joined parkour {}", packet.getName()));
  }
}
```

The Forge jar bundles `core` and `client-common`, since Forge 1.8.9 has no jar-in-jar. On both platforms,
handlers run on the client thread.

Sending a packet to the server works the same way from anywhere in your mod:

```java
ParkourProtocolService.get().sendPacket(packet);
```

Everything the server tells the client lives in a session, which the library manages for you.
It starts when the server answers the handshake and ends when you disconnect or the server starts a new one,
so nothing carries over between servers. Query permissions from the current session instead of tracking them yourself:

```java
if (ParkourProtocolService.get().hasPermission(CommonPermissions.EXECUTE_MACROS)) {
  // ...
}
```

### Server

On Bukkit, depend on the `server-bukkit` module and shade it into your plugin jar (e.g. with the [Shadow](https://gradleup.com/shadow/) plugin):

```gradle
dependencies {
  implementation "com.mcpk.protocol:server-bukkit:0.1.0"
}
```

Alternatively, the `server-bukkit` jar is itself a standalone plugin named `ParkourProtocol`: install it in the server's `plugins/` folder, list it under `depend` in your `plugin.yml`, and use `compileOnly` instead — the plugin then initializes the service itself and you skip the `init` call below.

Then initialize the service once in your plugin. It registers the plugin channel, performs the handshake and tracks protocol-capable players for you:

```java
public class MyPlugin extends JavaPlugin {

  @Override
  public void onEnable() {
    ParkourProtocolService.init(this);
  }
}
```

A player's protocol session starts once their client completed the handshake, which is announced by the `ParkourSessionStartEvent`.
This is the entry point for your plugin: from there on, packets and permissions you send reach the client.

```java
@EventHandler
public void onSessionStart(ParkourSessionStartEvent event) {
  Player player = event.getPlayer().getPlayerObject();
  LOGGER.info(player.getName() + " speaks parkour protocol version " + event.getPlayer().getProtocolVersion());
}
```

Send packets to a player by their UUID; players whose client never completed the handshake are skipped automatically:

```java
var startPos = new DoubleVec3(0, 64, 0);
var split = new Split(new BoundingBox(new DoubleVec3(5, 64, 5), new DoubleVec3(6, 65, 6)), IntersectionType.IntersectXZSameY, "Ladder", null);
var finish = new Split(new BoundingBox(new DoubleVec3(10, 64, 10), new DoubleVec3(11, 65, 11)), IntersectionType.Intersect, null, null);
var packet = new ParkourJoinPacket("Example Parkour", "Hard", startPos, List.of(split), finish);
ParkourProtocolService.get().sendPacket(player.getUniqueId(), packet);
```

Permissions belong to the player's session and are discarded when the player quits or logs in again.
Grant and revoke them through the service, which keeps track of what the client holds:

```java
ParkourProtocolService.get().grantPermission(player.getUniqueId(), CommonPermissions.EXECUTE_MACROS);
ParkourProtocolService.get().revokePermission(player.getUniqueId(), CommonPermissions.EXECUTE_MACROS);
```

## Packets

Communication between client and server is done through packets. The packets are sent in the form of byte buffers.
Each packet consists of a unique identifier and its data.

Every packet has a fixed direction, expressed by its type: `ClientboundPacket`s go from the server to the client, `ServerboundPacket`s from the client to the server.
Each side's `sendPacket` and `registerHandler` only accept packets of the matching direction, and packets that arrive from the wrong direction are dropped.

The `ServerHelloPacket`, `ClientLoginPacket` and `ServerLoginPacket` form the handshake between the client and the server.
The handshake is handled by the libraries themselves: these packets are no `Packet`s, so the sending and handler APIs do not accept them.

1. The client registers the `parkour:protocol` plugin channel via `minecraft:register`, which is how it announces that it speaks the protocol.
   Server platforms such as Bukkit only deliver plugin messages on registered channels, so the server waits for this registration.
2. The server greets the client with a `ServerHelloPacket`.
3. The client answers with a `ClientLoginPacket`, telling the server the protocol version it speaks.
4. If the server supports that version, it answers with a `ServerLoginPacket`, which starts a session.
   Otherwise it does not answer, and the client is treated like one without the protocol.

Clients without the protocol never register the channel and never receive anything.
Behind a proxy, the proxy forwards the registration to each backend server, so every backend starts its own handshake.
On receipt, the client discards everything from any previous session.
All other server packets are only valid within a session and are dropped by the client otherwise.
A session ends when the client disconnects or the server sends a new `ServerLoginPacket`.

| ID | Name                     | Data                                      | Flow |
|----|--------------------------|-------------------------------------------|------|
| 0  | ServerHelloPacket        | –                                         | S2C  |
| 1  | ClientLoginPacket        | `protocolVersion: Int`                    | C2S  |
| 2  | ServerLoginPacket        | –                                         | S2C  |
| 3  | GrantPermissionPacket    | `permission: String`                      | S2C  |
| 4  | RevokePermissionPacket   | `permission: String`                      | S2C  |
| 5  | ParkourJoinPacket        | `name: String, difficulty: String?, startPosition: DoubleVec3, splits: List<Split>, finish: Split` | S2C  |
| 6  | ParkourLeavePacket       | –                                         | S2C  |
| 7  | AddLandingBlockPacket    | `id: UUID, boundingBox: BoundingBox, mode: LandingBlockMode` | S2C  |
| 8  | RemoveLandingBlockPacket | `id: UUID`                                | S2C  |

A `Split` is encoded as `box: BoundingBox, intersectionType: IntersectionType, name: String?, personalBest: Long?`.
Splits are listed in display order; clients should not assume the player reaches them in that order.
The finish is a split too: its personal best is the player's personal best on the whole parkour.

## Contributing

The protocol is meant to grow with the people who use it.
If you maintain a parkour server or a parkour-related client mod and something is missing – a packet, a field, or a platform – open an issue or a pull request.
