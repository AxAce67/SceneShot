plugins { id("net.fabricmc.fabric-loom") }

loom { runs.named("client") { programArgs("--username", "Aki") } }

dependencies {
    minecraft("com.mojang:minecraft:26.3")
    implementation("net.fabricmc:fabric-loader:${rootProject.property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:0.166.2+26.3")
}

fabricApi.configureTests {
    createSourceSet = true
    modId = "sceneshot-test"
    enableGameTests = false
    enableClientGameTests = true
    eula = true
}
