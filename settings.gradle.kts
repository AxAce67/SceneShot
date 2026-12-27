pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
    }
    plugins {
        id("net.fabricmc.fabric-loom") version "1.19.7"
        id("net.fabricmc.fabric-loom-remap") version "1.19.7"
    }
}
rootProject.name = "SceneShot"
include(
    "fabric-1.21.1", "fabric-1.21.3", "fabric-1.21.4", "fabric-1.21.5", "fabric-1.21.8", "fabric-1.21.10", "fabric-1.21.11",
    "fabric-26.1.2", "fabric-26.2", "fabric-26.3", "fabric-26.4",
)
