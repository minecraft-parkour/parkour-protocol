#!/usr/bin/env sh
# Publishes the library to Maven Local twice: as an older stand-in version (0.0.1-e2e), which
# mod-b of the Fabric test bundles, and as the version under test (from gradle.properties).
# Run it again after every library change before running the e2e builds.
set -eu
cd "$(dirname "$0")/.."

./gradlew publishToMavenLocal -Pversion=0.0.1-e2e
./gradlew publishToMavenLocal
