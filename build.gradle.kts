plugins {
    id("java")
}

subprojects {
    plugins.apply("java-library")

    group = "com.mcpk.protocol"
    version = "1.0.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    dependencies {
        implementation("org.jspecify:jspecify:1.0.0")

        compileOnly("org.projectlombok:lombok:1.18.46")
        annotationProcessor("org.projectlombok:lombok:1.18.46")
    }

    // Using Java 8 to ensure compatibility with minecraft 1.8
    java {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
