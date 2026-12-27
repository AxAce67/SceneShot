plugins { id("net.fabricmc.fabric-loom") }

loom {
    accessWidenerPath = file("src/main/resources/sceneshot.accesswidener")
    runs.named("client") { programArgs("--username", "Aki") }
}

dependencies {
    minecraft("com.mojang:minecraft:${project.extra["game"]}")
    implementation("net.fabricmc:fabric-loader:${rootProject.property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${project.extra["fabricApi"]}")
}

// ./gradlew runClient -Pvisuals (or runClientGameTest): with Sodium and Iris, which draw the world in their own way
if (hasProperty("visuals")) {
    repositories { exclusiveContent { forRepository { maven("https://api.modrinth.com/maven") }; filter { includeGroup("maven.modrinth") } } }
    dependencies {
        "localRuntime"("maven.modrinth:sodium:Q5eO2uNw")
        "localRuntime"("maven.modrinth:iris:nBF8yX1c")
    }
}

fabricApi.configureTests {
    createSourceSet = true
    modId = "sceneshot-test"
    enableGameTests = false
    enableClientGameTests = true
    eula = true
}
