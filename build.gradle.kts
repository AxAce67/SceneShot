import java.util.Properties

// One project per jar. The code is in common/; each project adds what differs in its own src/.
plugins {
    id("net.fabricmc.fabric-loom") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
}

// Jars that run on more than one Minecraft version. ./gradlew :fabric-1.21.8:build -Pgame=1.21.6 builds with another of them.
val games = mapOf(
    "1.21.3" to listOf("1.21.2", "1.21.3"),
    "1.21.8" to listOf("1.21.6", "1.21.7", "1.21.8"),
    "1.21.10" to listOf("1.21.9", "1.21.10"),
    "26.1.2" to listOf("26.1", "26.1.1", "26.1.2"),
    "26.4" to listOf("26.4", "26.4.1"),
)
val fabricApi = Properties().apply { file("versions.properties").inputStream().use(::load) }

subprojects {
    apply(plugin = "java")
    val minecraft = name.removePrefix("fabric-")
    val runsOn = games[minecraft] ?: listOf(minecraft)
    val game = findProperty("game")?.toString()?.takeIf { it in runsOn } ?: runsOn.last()
    extra["game"] = game
    extra["fabricApi"] = "${fabricApi.getProperty(game)}+$game"
    val java = if (minecraft.startsWith("1.")) 21 else 25
    group = "sh.aki"
    version = "${rootProject.property("version")}+$minecraft"

    extensions.configure<SourceSetContainer> {
        named("main") {
            this.java.srcDir(rootDir.resolve("common/main/java"))
            resources.srcDir(rootDir.resolve("common/main/resources"))
        }
        // Made by configureTests in the projects: tests that run inside the game, with ./gradlew runClientGameTest
        matching { it.name == "gametest" }.configureEach {
            this.java.srcDir(rootDir.resolve("common/gametest/java"))
            if (!file("src/gametest/resources").exists()) resources.srcDir(rootDir.resolve("common/gametest/resources"))
        }
        named("test") { this.java.srcDir(rootDir.resolve("common/test/java")) }
    }
    dependencies {
        "testImplementation"(platform("org.junit:junit-bom:5.13.4"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }
    extensions.configure<BasePluginExtension> { archivesName = "SceneShot" }
    tasks.withType<JavaCompile>().configureEach {
        options.release = java
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:all,-processing,-classfile", "-Werror"))
    }
    tasks.named<ProcessResources>("processResources") {
        val range = if (runsOn.size == 1) minecraft else ">=${runsOn.first()} <=${runsOn.last()}"
        val values = mapOf("version" to project.version.toString(), "minecraft" to range, "java" to java.toString())
        inputs.properties(values)
        filesMatching("fabric.mod.json") { expand(values) }
    }
    tasks.named<Test>("test") { useJUnitPlatform() }
    tasks.named<Jar>("jar") { from(rootDir.resolve("LICENSE")) }
}
