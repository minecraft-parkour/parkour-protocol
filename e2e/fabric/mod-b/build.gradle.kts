val library = "org.mcpk.protocol:client-fabric:${property("protocolVersionB")}"

base {
    archivesName = "e2e-fabric-b-${property("mc")}"
}

dependencies {
    // As documented in docs/fabric.md: a normal dependency, bundled with include.
    "implementation"(library)
    "include"(library)
}

val bundled = property("protocolVersionB").toString()

tasks.processResources {
    inputs.property("bundled", bundled)
    filesMatching("fabric.mod.json") {
        expand("bundled" to bundled)
    }
}
