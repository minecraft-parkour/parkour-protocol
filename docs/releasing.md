# Releasing

The libraries are published to Maven Central under the group `org.mcpk.protocol`, including the Forge and Fabric
mods, which other mods compile against.

## Cutting a release

Push a `v`-prefixed tag:

```sh
git tag v0.1.0 && git push origin v0.1.0
```

The [release workflow](../.github/workflows/release.yml) can also be started by hand from the Actions tab, with the version
(without a leading `v`) as input. Snapshot versions are refused.

The tag is the source of truth for the version — the `version` in `gradle.properties` only applies to
local and snapshot builds.

## What the workflow does

The workflow runs in four jobs:

1. **build** builds every module, signs every file with the project's GPG key and zips all modules into one
   bundle (`./gradlew centralBundle`). It hands the bundle and the three jars people install by hand (the Bukkit
   plugin and the Forge and Fabric mods) to the other jobs.
2. **central** uploads the bundle to the [Central Portal](https://central.sonatype.com/publishing/deployments)
   as a single deployment, waits until Central has validated it, and fails if Central rejects it.
3. **github** creates a GitHub Release for the tag, marked as a pre-release, with release notes generated from
   the commits and the three jars attached.
4. **modrinth** uploads the same three jars to the [Modrinth project](https://modrinth.com/project/MpXavMRx) as
   separate versions (`<version>-bukkit`, `<version>-forge`, `<version>-fabric`), each with its loaders and
   Minecraft versions. The Bukkit and Fabric versions list every Minecraft release Modrinth knows from 1.8.8 and
   26.1 on at release time.

**github** and **modrinth** start once Central has validated the deployment, and run side by side.

## When part of a release fails

Each destination has its own job, so *Re-run failed jobs* on the run only repeats what failed. Reruns are safe:
the GitHub Release gets its files replaced, and Modrinth versions that already exist are skipped.

To redo one destination in a new run instead, for example after the workflow itself was fixed, start the workflow
by hand with the version and a **target** of `central`, `github` or `modrinth`. Such a run builds the tagged commit
and publishes only there, so it needs the tag to exist. Do not pick `central` while an earlier deployment of the
same version still waits in the Central Portal: drop that one first.

The Central deployment is **not published automatically**. It waits in the Central Portal until someone clicks
*Publish* there, or *Drop* to discard it. A version published on Maven Central can never be deleted or
replaced, so check the deployment before publishing it.

## Secrets

The workflow reads these repository secrets:

| Secret             | Content                                                   |
|--------------------|-----------------------------------------------------------|
| `CENTRAL_USERNAME` | Username of a Central Portal user token                   |
| `CENTRAL_PASSWORD` | Password of that user token                               |
| `SIGNING_KEY`      | The project's ASCII-armored private GPG key               |
| `SIGNING_PASSWORD` | The passphrase of that key                                |
| `MODRINTH_TOKEN`   | A Modrinth personal access token with the Read projects, Read versions, Create versions and Write versions scopes |

The GitHub Release uses the workflow's own `GITHUB_TOKEN`, so it needs no secret.

The key's public half is on `keyserver.ubuntu.com` and `keys.openpgp.org`, where Central checks the signatures.

## Building the bundle locally

`./gradlew centralBundle` writes the bundle to `build/central/central-bundle.zip`. Files are only signed when the
`signingKey` and `signingPassword` Gradle properties are set, e.g. through the `ORG_GRADLE_PROJECT_signingKey` and
`ORG_GRADLE_PROJECT_signingPassword` environment variables.
