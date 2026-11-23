plugins {
    // The same Loom as client-fabric. Remap variant, since these Minecraft versions are obfuscated.
    id("net.fabricmc.fabric-loom-remap") version "1.17.14" apply false
}

// Yarn and Fabric API per Minecraft version.
data class Preset(val yarn: String, val fabricApi: String)

val presets = mapOf(
    "1.20.5" to Preset("1.20.5+build.1", "0.97.8+1.20.5"),
    "1.21.11" to Preset("1.21.11+build.6", "0.141.6+1.21.11"),
)
val mc = providers.gradleProperty("mc").get()
val preset = presets[mc] ?: error("Unknown -Pmc=$mc, expected one of ${presets.keys}")

subprojects {
    apply(plugin = "net.fabricmc.fabric-loom-remap")

    repositories {
        // Only the library under test comes from Maven Local.
        mavenLocal {
            content { includeGroup("org.mcpk.protocol") }
        }
        mavenCentral()
    }

    dependencies {
        "minecraft"("com.mojang:minecraft:$mc")
        "mappings"("net.fabricmc:yarn:${preset.yarn}:v2")
        "modImplementation"("net.fabricmc:fabric-loader:${property("loaderVersion")}")
        "modImplementation"("net.fabricmc.fabric-api:fabric-api:${preset.fabricApi}")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(21)
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 21
    }
}

// collectMods below needs the subprojects' remapJar tasks.
evaluationDependsOnChildren()

// Copies the production mod jars, which bundle the library, into build/e2e-mods/<mc>/,
// ready for the mods/ folder of a real Fabric installation.
tasks.register<Sync>("collectMods") {
    group = "e2e"
    description = "Collects the production mod jars for a real Fabric $mc client."
    from(project(":mod-a").tasks.named("remapJar"))
    from(project(":mod-b").tasks.named("remapJar"))
    into(layout.buildDirectory.dir("e2e-mods/$mc"))
}
