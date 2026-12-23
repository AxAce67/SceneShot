plugins { id("net.fabricmc.fabric-loom-remap") }

loom { runs.named("client") { programArgs("--username", "Aki") } }

dependencies {
    minecraft("com.mojang:minecraft:1.21.8")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${rootProject.property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.136.1+1.21.8")
}

fabricApi.configureTests {
    createSourceSet = true
    modId = "sceneshot-test"
    enableGameTests = false
    enableClientGameTests = true
    eula = true
}
