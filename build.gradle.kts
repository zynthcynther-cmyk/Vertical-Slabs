plugins {
    java
}

group = "dev.vslabs"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Paper 26.3 (resolves the newest 26.3 build)
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25) // Minecraft 26.x runs on Java 25
    }

    processResources {
        val pluginVersion = project.version.toString()
        inputs.property("version", pluginVersion)
        filesMatching("plugin.yml") {
            expand("version" to pluginVersion)
        }
    }
}
