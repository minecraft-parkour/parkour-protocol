plugins {
    // The same Loom as client-fabric: no remapping, since Minecraft 26.1+ is unobfuscated.
    id("net.fabricmc.fabric-loom") version "1.19.4" apply false
}

// Fabric API per Minecraft version. 26.1.2 is the oldest 26.1 release Paper has a build for.
val fabricApiVersions = mapOf(
    "26.1.2" to "0.155.3+26.1.2",
    // For the Minestom test server, which speaks exactly one version.
    "26.2" to "0.161.0+26.2",
    "26.3" to "0.166.2+26.3",
)
val mc = providers.gradleProperty("mc").get()
val fabricApi = fabricApiVersions[mc] ?: error("Unknown -Pmc=$mc, expected one of ${fabricApiVersions.keys}")

subprojects {
    apply(plugin = "net.fabricmc.fabric-loom")

    repositories {
        // Only the library under test comes from Maven Local.
        mavenLocal {
            content { includeGroup("org.mcpk.protocol") }
        }
        mavenCentral()
    }

    dependencies {
        "minecraft"("com.mojang:minecraft:$mc")
        "implementation"("net.fabricmc:fabric-loader:${property("loaderVersion")}")
        "implementation"("net.fabricmc.fabric-api:fabric-api:$fabricApi")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(25)
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 25
    }
}

// collectMods below needs the subprojects' jar tasks.
evaluationDependsOnChildren()

// Copies the production mod jars, which bundle the library, into build/e2e-mods/<mc>/,
// ready for the mods/ folder of a real Fabric installation.
tasks.register<Sync>("collectMods") {
    group = "e2e"
    description = "Collects the production mod jars for a real Fabric $mc client."
    from(project(":mod-a").tasks.named("jar"))
    from(project(":mod-b").tasks.named("jar"))
    into(layout.buildDirectory.dir("e2e-mods/$mc"))
}
