# Development

## Project structure

- `core`: Shared code between client and server
- `server-common`: Server specific implementations
  - `server-bukkit`: Bukkit Plugin API
  - `server-minestom`: Minestom Server API
- `client-common`: Client specific implementations
  - `client-fabric`: Fabric Client API Mod
  - `client-forge`: Forge Client API Mod

## Requirements

The build needs **both a Java 8 and a Java 25 JDK** installed. You can run Gradle itself
with either one; it then picks the JDK for each module through Java toolchains:

- Java 8: `core`, `server-common`, `server-bukkit`, `client-common` and `client-forge`,
  so they stay compatible with Minecraft 1.8
- Java 25: `client-fabric` and `server-minestom`, plus javadoc for every module
  (JDK 8's javadoc ignores the Markdown `///` doc comments)

Gradle does not download missing JDKs. It finds JDKs installed in the usual places
(`/Library/Java/JavaVirtualMachines` on macOS, SDKMAN!, asdf, IntelliJ's download
directory and others). Run `./gradlew -q javaToolchains` to see which ones it found.

If a JDK sits somewhere Gradle does not look, list environment variables that point to
your JDKs in the `org.gradle.java.installations.fromEnv` property:

```sh
./gradlew build -Porg.gradle.java.installations.fromEnv=JAVA_HOME_8,JAVA_HOME_25
```

To avoid passing it every time, put the same line, without `-P`, in
`~/.gradle/gradle.properties`. CI does the same with the `JAVA_HOME_*_X64` variables
that `actions/setup-java` sets (see `.github/workflows/build.yml`).

## Building

To build the library and install it into your local Maven repository:

```sh
./gradlew build publishToMavenLocal
```

To build a mod or plugin against these unreleased changes, add `mavenLocal()` to its `repositories`.

## Running tests

The unit tests use JUnit 5 and currently live in `core` and `server-common`.
`./gradlew build` already runs them. To run only the tests:

```sh
./gradlew test
```

To run the tests of one module, or a single test class or method:

```sh
./gradlew :core:test
./gradlew :core:test --tests org.mcpk.protocol.core.io.PacketIoTest
./gradlew :core:test --tests 'org.mcpk.protocol.core.io.PacketIoTest.varIntUsesMinimalEncoding'
```

Gradle skips tests whose inputs have not changed since the last run. Add `--rerun` to the
task to force a run. Test reports are written to `<module>/build/reports/tests/test/index.html`.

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
