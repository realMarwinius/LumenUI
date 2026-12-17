plugins {
    java
}

group = "de.marwinius"
version = "0.1.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Only Paper API is used (no NMS, no packets). 1.21.8 is the first version with the full Dialog API.
    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    // The resource pack goes into the jar, where the PackManager plugin finds it.
    from("src/main/pack") { into("pack") }
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

// The resource pack: src/main/pack zipped to build/pack/LumenUI-pack.zip.
// Same input always gives the same bytes, so its SHA-1 only changes when the art changes.
val packZip by tasks.registering(Zip::class) {
    from("src/main/pack")
    archiveFileName.set("LumenUI-pack.zip")
    destinationDirectory.set(layout.buildDirectory.dir("pack"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.build {
    dependsOn(packZip)
}
