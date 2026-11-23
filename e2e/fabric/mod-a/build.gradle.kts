val library = "org.mcpk.protocol:client-fabric:${property("protocolVersion")}"

base {
    archivesName = "e2e-fabric-a-${property("mc")}"
}

dependencies {
    // As documented in docs/fabric.md: a remapped mod dependency, bundled with include.
    "modImplementation"(library)
    "include"(library)
}

val bundled = property("protocolVersion").toString()

tasks.processResources {
    inputs.property("bundled", bundled)
    filesMatching("fabric.mod.json") {
        expand("bundled" to bundled)
    }
}

// The scenario every e2e server sends and every e2e mod checks.
sourceSets.main {
    java.srcDir("../../shared/src/main/java")
}
