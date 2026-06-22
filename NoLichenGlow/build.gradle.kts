import io.papermc.paperweight.userdev.ReobfArtifactConfiguration

plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
}

group = "com.fellipe"
version = "1.0.0"

dependencies {
    paperweight.paperDevBundle("1.21.10-R0.1-SNAPSHOT")
}

paperweight.reobfArtifactConfiguration = ReobfArtifactConfiguration.MOJANG_PRODUCTION

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    processResources {
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }

    register<Zip>("zipResourcePack") {
        group = "build"
        description = "Builds the NoLichenGlow resource pack zip."
        archiveFileName.set("NoLichenGlow-pack-${project.version}.zip")
        destinationDirectory.set(layout.buildDirectory.dir("resource-pack"))
        from(layout.projectDirectory.dir("pack")) {
            exclude("README.md")
        }
    }
}
