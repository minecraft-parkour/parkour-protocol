rootProject.name = "e2e-fabric"

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
    }
}

// mod-a checks the full scenario, mod-b bundles an older library version next to it,
// and runner starts a client that loads both from its mods/ folder like a real installation.
include("mod-a", "mod-b", "runner")
