# Parkour Protocol

[![Modrinth](https://img.shields.io/modrinth/v/MpXavMRx?logo=modrinth&label=Modrinth)](https://modrinth.com/project/MpXavMRx)
[![Maven Central](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo1.maven.org%2Fmaven2%2Forg%2Fmcpk%2Fprotocol%2Fcore%2Fmaven-metadata.xml&label=Maven%20Central&logo=apachemaven)](https://central.sonatype.com/namespace/org.mcpk.protocol)

The standardized protocol for Minecraft parkour servers and client mods.

## Philosophy

Parkour lives on many Minecraft servers, and many client-side mods exist to enhance the experience — timers, splits, visualizers, you name it.
Currently players set start and end positions by hand, reconfigure finish boxes whenever they switch servers, and re-do the same setup every time.
The server already knows what the parkour is; the client just has no standard way to ask.

Parkour Protocol is a small, standalone library that defines a common language between parkour servers and parkour-aware clients.
A server that speaks it can advertise the active parkour — its name, difficulty, start, end, checkpoints, landing blocks, or whatever else is relevant — and any client that speaks it can receive that information and do with it whatever it likes.

## Integration

> [!WARNING]
> Parkour Protocol is in alpha (0.x). The wire format and APIs may change between releases without backwards
> compatibility, so keep servers and clients on matching versions.

All artifacts are published to Maven Central under the group `org.mcpk.protocol`.

Pick the guide for your platform:

| Platform        | Module            | Guide                              |
|-----------------|-------------------|------------------------------------|
| Fabric 26.1+    | `client-fabric`   | [docs/fabric.md](docs/fabric.md)   |
| Forge 1.8.9     | `client-forge`    | [docs/forge.md](docs/forge.md)     |
| Bukkit          | `server-bukkit`   | [docs/bukkit.md](docs/bukkit.md)   |
| Minestom        | `server-minestom` | [docs/minestom.md](docs/minestom.md) |

## Packets

Communication between client and server is done through packets on the `parkour:protocol` plugin channel.
The packets are sent in the form of byte buffers. Each packet consists of a unique identifier and its data.

Every packet has a fixed direction, expressed by its type: `ClientboundPacket`s go from the server to the client, `ServerboundPacket`s from the client to the server.
Each side's `sendPacket` and `registerHandler` only accept packets of the matching direction, and packets that arrive from the wrong direction are dropped.

Packets 0 to 2 form the [handshake](docs/handshake.md) and are handled by the libraries themselves.

| ID | Name                     | Data                                      | Flow |
|----|--------------------------|-------------------------------------------|------|
| 0  | ServerHelloPacket        | `protocolVersion: Int`                    | S2C  |
| 1  | ClientLoginPacket        | `protocolVersion: Int`                    | C2S  |
| 2  | ServerLoginResultPacket  | `success: Boolean, reason: String?`       | S2C  |
| 3  | GrantPermissionPacket    | `permission: String`                      | S2C  |
| 4  | RevokePermissionPacket   | `permission: String`                      | S2C  |
| 5  | ParkourJoinPacket        | `name: String, difficulty: String?, startPosition: DoubleVec3, splits: List<Split>, finish: Split` | S2C  |
| 6  | ParkourLeavePacket       | –                                         | S2C  |
| 7  | AddLandingBlockPacket    | `id: UUID, boundingBox: BoundingBox, mode: LandingBlockMode` | S2C  |
| 8  | RemoveLandingBlockPacket | `id: UUID`                                | S2C  |

### Permissions

A permission is an arbitrary string, granted and revoked by the server for the rest of the session.
Namespace custom permissions under your mod or server, e.g. `mymod:fly`: the `parkour` namespace is reserved for the
permissions the protocol provides in `CommonPermissions`, such as `parkour:execute_macros`.

Permissions describe what the server allows. The server cannot enforce them, so they only bind clients that respect them.

## Contributing

The protocol is meant to grow with the people who use it.
If you maintain a parkour server or a parkour-related client mod and something is missing – a packet, a field, or a platform – open an issue or a pull request.

- [Development](docs/development.md): project structure, building and testing locally
