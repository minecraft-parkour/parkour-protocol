# Releasing

All artifacts are published under the Maven group `com.mcpk.protocol` to a Maven repository hosted on GitHub Pages:
`https://minecraft-parkour.github.io/parkour-protocol/`.

Pushing a `v`-prefixed tag publishes that version:

```sh
git tag v0.1.0 && git push origin v0.1.0
```

The [release workflow](../.github/workflows/release.yml) can also be started by hand from the Actions tab, with the version
(without a leading `v`) as input. Snapshot versions are refused.

The tag is the source of truth for the version — the `version` in `gradle.properties` only applies to
local and snapshot builds. Each release is layered onto the `gh-pages` branch, so earlier versions stay available.
