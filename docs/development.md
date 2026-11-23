# Development

## Project structure

- `core`: Shared code between client and server
- `server-common`: Server specific implementations
  - `server-bukkit`: Bukkit Plugin API
  - `server-minestom`: Minestom Server API
- `client-common`: Client specific implementations
  - `client-fabric`: Fabric Client API Mod
  - `client-forge`: Forge Client API Mod

## Building

To build the library and install it into your local Maven repository:

```sh
./gradlew build publishToMavenLocal
```

To build a mod or plugin against these unreleased changes, add `mavenLocal()` to its `repositories`.

## Testing with a client mod

Consuming Forge mods must depend on `client-forge` as a *remapped* mod dependency
(`modImplementation`) resolved from a Maven repository. Loom reads a mod dependency's
jar metadata during its `afterEvaluate`, so a consumer cannot live in this build as a
subproject with a `project(...)` dependency — nothing can produce the remapped jar
during the configuration phase, and such a build could never configure from clean.
Fabric mods for 26.1+ need no remapping, but testing them like real consumers, against
the published artifacts, still catches packaging mistakes a `project(...)` dependency would hide.

Publish to your local Maven repository instead and consume it from a separate build.

## End-to-end tests

[e2e/](../e2e/README.md) has test servers (Paper, Minestom) and test mods (Fabric, Forge 1.8.9)
built this way, to check the libraries in real servers and clients.
