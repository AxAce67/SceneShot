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
        "modLocalRuntime"("maven.modrinth:sodium:gXZfuKxx")
        "modLocalRuntime"("maven.modrinth:iris:xQYJAYTI")
    }
}

// Fabric API has no tests in the game for this version, so it uses the small stand-in of 1.21.1.
val gametest = sourceSets.create("gametest") {
    java.srcDir(rootDir.resolve("fabric-1.21.1/src/gametest/java"))
    resources.setSrcDirs(listOf(rootDir.resolve("fabric-1.21.1/src/gametest/resources")))
    compileClasspath += sourceSets["main"].compileClasspath + sourceSets["main"].output
    runtimeClasspath += sourceSets["main"].runtimeClasspath + sourceSets["main"].output
}
loom {
    mods {
        register("sceneshot") { sourceSet(sourceSets["main"]) }
        register("sceneshot-test") { sourceSet(gametest) }
    }
    runs.register("clientGameTest") {
        client()
        source(gametest)
        runDir("build/run/clientGameTest")
    }
}
val cleanGame = tasks.register<Delete>("deleteGameTestRunDir") { delete(layout.buildDirectory.dir("run/clientGameTest")) }
tasks.named("runClientGameTest") {
    dependsOn(cleanGame)
    val options = layout.buildDirectory.file("run/clientGameTest/options.txt")
    doFirst {
        options.get().asFile.apply { parentFile.mkdirs() }.writeText("onboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nrenderDistance:5\nsoundCategory_music:0.0\n")
    }
}
