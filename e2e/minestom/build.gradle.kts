plugins {
    application
}

repositories {
    // Only the library under test comes from Maven Local, everything else from Central.
    mavenLocal {
        content { includeGroup("org.mcpk.protocol") }
    }
    mavenCentral()
}

dependencies {
    implementation("org.mcpk.protocol:server-minestom:${property("protocolVersion")}")
    implementation("net.minestom:minestom:${property("minestomVersion")}")
    // Minestom ships slf4j at runtime but does not expose it on the compile classpath.
    implementation("org.slf4j:slf4j-api:2.0.17")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.17")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

// The scenario every e2e server sends and every e2e mod checks.
sourceSets.main {
    java.srcDir("../shared/src/main/java")
}

application {
    mainClass = "org.mcpk.protocol.e2e.minestom.E2EMinestomServer"
}

tasks.named<JavaExec>("run") {
    workingDir = file("run")
    standardInput = System.`in`
    doFirst { workingDir.mkdirs() }
}
