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
include("fabric-1.21.8", "fabric-26.3")
