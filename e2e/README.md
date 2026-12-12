# End-to-end tests

Test servers and test mods for running the library in real Minecraft servers and clients
(PER-21 Fabric, PER-22 Forge 1.8.9, PER-23 Minestom).

Each directory is its own Gradle build that consumes the library from Maven Local, like a real
consumer would. [development.md](../docs/development.md) explains why they cannot be subprojects.
Run them with the root wrapper and `-p`, e.g. `./gradlew -p e2e/minestom run`.

| Build              | What it is                                                                                    |
|--------------------|-----------------------------------------------------------------------------------------------|
| `e2e/shared`       | The scenario: a fixed packet sequence every server sends and every mod checks. Shared as source |
| `e2e/bukkit`       | Paper servers (1.8.8, 26.1.2, 26.3, and 26.3 with Via) with the standalone `ParkourProtocol` plugin and an e2e plugin |
| `e2e/minestom`     | A flat Minestom server (26.2) that also checks the handshake order                            |
| `e2e/fabric`       | Two Fabric test mods bundling *different* library versions, and a runner that loads both     |
| `e2e/forge`        | A Forge 1.8.9 jar with two test mods, run against the shaded `client-forge` jar only          |
| `e2e/proxy`        | Velocity and BungeeCord in front of a backend with the protocol and one without              |

## 1. Publish the library

```sh
e2e/publish-libs.sh
```

This publishes the current code twice: as `0.1.0-SNAPSHOT` (the version under test) and as
`0.0.1-e2e`, a stand-in for an older release that the second Fabric mod bundles. Run it again after
every library change.

## 2. Start a server

| Client           | Server                                   | Command                                         | Address           |
|------------------|------------------------------------------|-------------------------------------------------|-------------------|
| Forge 1.8.9      | Paper 1.8.8                              | `./gradlew -p e2e/bukkit runServer_1_8_8`       | `localhost`       |
| Forge 1.8.9      | Paper 26.3 with ViaVersion, ViaBackwards and ViaRewind | `./gradlew -p e2e/bukkit runServer_26_3_via` | `localhost` |
| Fabric 26.3 with ViaFabricPlus (`-Pviafabricplus`) | Paper 1.8.8 | `./gradlew -p e2e/bukkit runServer_1_8_8` | `localhost` |
| Fabric 26.1.2    | Paper 26.1.2                             | `./gradlew -p e2e/bukkit runServer_26_1_2`      | `localhost`       |
| Fabric 26.3      | Paper 26.3                               | `./gradlew -p e2e/bukkit runServer_26_3`        | `localhost`       |
| Fabric 26.2      | Minestom 26.2                            | `./gradlew -p e2e/minestom run`                 | `localhost:25566` |

The Via server is how most 1.8.9 players reach the protocol: a modern server that translates for old
clients. It checks that the `parkour:protocol` channel, its `REGISTER` and the packets survive Via's
translation in both directions. The Via plugin versions are in `e2e/bukkit/gradle.properties`.

ViaFabricPlus is the other direction: a modern client that joins an old server. Start mod-a with
`-Pmc=26.3 -Pviafabricplus` and pick 1.8.x in ViaFabricPlus's protocol selector on the server list
before joining. The ViaFabricPlus version is in `e2e/fabric/gradle.properties`; each of its builds
supports one Minecraft version.

Minestom speaks exactly one Minecraft version, so the Minestom server needs the Fabric client for that version.

All servers are in offline mode, so dev clients can join. Each Paper version has its own folder under
`e2e/bukkit/run/`.

When a player's session starts, the server says so in chat and plays the scenario a second later.
`/e2e` replays it.

## 3. Start a client

Fabric takes the Minecraft version as `-Pmc=26.1.2` (the default), `-Pmc=26.2` (for Minestom) or `-Pmc=26.3`. 26.1.2 is the oldest 26.x
version Paper has a build for; `client-fabric` itself supports 26.1 and newer.

| Command                                                  | What it runs                                                                                         |
|----------------------------------------------------------|------------------------------------------------------------------------------------------------------|
| `./gradlew -p e2e/fabric :mod-a:runClient`               | Dev client with mod-a only. Quickest check of the handshake and packets                             |
| `./gradlew -p e2e/fabric :runner:runClient`              | Client that loads the *production* jars of mod-a and mod-b from `runner/run/mods/`, so Fabric Loader resolves the bundled library versions like in a real installation |
| `./gradlew -p e2e/fabric collectMods`                    | Writes both production jars to `e2e/fabric/build/e2e-mods/<mc>/`, for a real Fabric installation (add Fabric API) |
| `./gradlew -p e2e/forge runClient`                       | Forge 1.8.9 dev client with both test mods and the published `client-forge` jar (without its POM dependencies) |
| `./gradlew -p e2e/forge collectMods`                     | Writes `client-forge-*.jar` and `e2e-forge.jar` to `e2e/forge/build/e2e-mods/`, for a real Forge 1.8.9-11.15.1.2318 installation |

In the client, `/e2e` prints the session state, the library version and the scenario result.

mod-a of both platforms also logs every session start and end, in the chat (if there is one) and in
the client log:

```
[session] Session #1b2c3d started, on the client thread
[session] Session #1b2c3d ended; current session: none, EXECUTE_MACROS: false, on the client thread
```

A listener that runs anywhere else prints `FAIL off the client thread` with the thread's name.
The chat is gone after a disconnect, so check the log for the end of the session there.

## 4. Behind a proxy

The proxies check that a session ends when the player switches to a backend without the protocol.
Each needs two backends from `e2e/bukkit`: one with the protocol on 25565, and a `_plain` one without
any plugins on 25567. Join the proxy at `localhost:25577`; it sends you to `protocol` first.
Switch with `/server plain` and `/server protocol`.

| Client      | Proxy                                         | Backends                                         |
|-------------|-----------------------------------------------|--------------------------------------------------|
| Fabric 26.3 | `./gradlew -p e2e/proxy runVelocity`          | `runServer_26_3` and `runServer_26_3_plain`      |
| Forge 1.8.9 | `./gradlew -p e2e/proxy runBungeeCord`        | `runServer_1_8_8` and `runServer_1_8_8_plain`    |

The proxy versions are in `e2e/proxy/gradle.properties`. BungeeCord is downloaded from its GitHub
releases, as run-paper has no task for it.

## What a passing run looks like

In the client chat:

```
[e2e] Session started (protocol version 1)
[e2e-a] ok #1/7 Grant
[e2e-a] ok #2/7 Join
[e2e-b] received Join 'E2E Parkour'; bundles library 0.0.1-e2e, Fabric Loader loaded 0.1.0-SNAPSHOT
...
[e2e-a] ok #7/7 Revoke
[e2e-a] PASS: all 7 scenario packets arrived with the right content
[e2e] Sent 7 scenario packets.
```

mod-a compares every packet field by field with the scenario, and checks that a granted permission is
already held (and a revoked one gone) when the handler runs, and that handlers run on the client
thread. Anything else prints `FAIL` with the expected and the actual packet. The same lines are in the
client log.

On the Minestom server, the monitor logs every packet on the channel. Expected:

```
Trying to send a packet to Player123 at configuration, before the handshake; the service must drop it
Trying to send a packet to Player123 at first spawn, before the handshake; the service must drop it
-> ServerHello to Player123
<- ClientLogin from Player123
-> ServerLogin to Player123
Session started for Player123 (protocol version 1)
-> GrantPermission to Player123
...
```

A `VIOLATION` line means the server sent something other than `ServerHello` before the client's
`ClientLogin`. If no `-> ServerHello` line shows up at all, the monitor does not see outgoing packets,
and the check proves nothing.

## Checklists

### PER-21: Fabric

- [ ] `:mod-a:runClient` with `-Pmc=26.1.2` against `runServer_26_1_2`: PASS
- [ ] `:mod-a:runClient` with `-Pmc=26.3` against `runServer_26_3`: PASS
- [ ] `:runner:runClient` (both versions): the log lists only one `parkour-protocol`, version
      `0.1.0-SNAPSHOT`; mod-a passes and mod-b prints `received Join` with `Fabric Loader loaded 0.1.0-SNAPSHOT`
- [x] `:mod-a:runClient -Pmc=26.3 -Pviafabricplus` against `runServer_1_8_8`, with 1.8.x selected in ViaFabricPlus: PASS
- [ ] Optional: the `collectMods` jars in a real launcher instance

### PER-22: Forge 1.8.9

- [ ] `e2e/forge runClient` against `runServer_1_8_8`: PASS, and `[e2e-b] received Join`
- [x] `e2e/forge runClient` against `runServer_26_3_via`: the same result through ViaVersion/ViaRewind
- [ ] The `collectMods` jars in a real Forge 1.8.9 installation: same result. This is the check
      that the published jar works on its own, outside the dev environment
- [ ] `/e2e` prints `parkour-protocol 0.1.0-SNAPSHOT from client-forge-0.1.0-SNAPSHOT.jar`

### Sessions

- [ ] Forge 1.8.9 against `runServer_1_8_8`, then disconnect: the log shows `[session] ... ended`,
      `current session: none, EXECUTE_MACROS: false`, on the client thread
- [ ] Fabric 26.1.2 against `runServer_26_1_2`, then disconnect: the session ends, as above
- [ ] Fabric 26.1.2: rejoin the same server: the old session ended, a new one started, and the scenario passes again
- [ ] Fabric 26.3 behind Velocity: on `/server plain` the session ends, and `/e2e` prints
      `session: none, EXECUTE_MACROS: false`. Back on `/server protocol`, a new session starts and the scenario passes
- [ ] Forge 1.8.9 behind BungeeCord: on `/server plain` the session stays (`/e2e`: `session: active`), the
      documented limit. Back on `/server protocol`, the old session ends and a new one replaces it.
      Disconnecting while on `plain` ends the session

### PER-23: Minestom

- [ ] Fabric `:mod-a:runClient -Pmc=26.2` against `e2e/minestom run`: PASS
- [ ] The server log shows `-> ServerHello`, `<- ClientLogin`, `-> ServerLogin` in that order, and no `VIOLATION`
