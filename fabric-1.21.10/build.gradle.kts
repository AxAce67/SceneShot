plugins { id("net.fabricmc.fabric-loom-remap") }

loom {
    accessWidenerPath = file("src/main/resources/sceneshot.accesswidener")
    runs.named("client") { programArgs("--username", "Aki") }
}

dependencies {
    minecraft("com.mojang:minecraft:${project.extra["game"]}")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${rootProject.property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.extra["fabricApi"]}")
}

// ./gradlew runClient -Pvisuals (or runClientGameTest): with Sodium and Iris, which draw the world in their own way
if (hasProperty("visuals")) {
    repositories { exclusiveContent { forRepository { maven("https://api.modrinth.com/maven") }; filter { includeGroup("maven.modrinth") } } }
    dependencies {
        "modLocalRuntime"("maven.modrinth:sodium:sFfidWgd")
        "modLocalRuntime"("maven.modrinth:iris:a98UkgML")
    }
}

fabricApi.configureTests {
    createSourceSet = true
    modId = "sceneshot-test"
    enableGameTests = false
    enableClientGameTests = true
    eula = true
}

// On a slow machine the test tool's own waiting for packets can stall while a world loads on 1.21.9 to 1.21.11, with or without the mod.
loom.runs.named("clientGameTest") { vmArg("-Dfabric.client.gametest.disableNetworkSynchronizer=true") }
