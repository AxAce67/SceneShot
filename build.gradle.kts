// One project per Minecraft version. The code is in common/; each project adds what differs in its own src/.
plugins {
    id("net.fabricmc.fabric-loom") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
}

subprojects {
    apply(plugin = "java")
    val minecraft = name.removePrefix("fabric-")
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
        // 26.4.1 only fixed bugs, and the file for 26.4 runs on it.
        val values = mapOf("version" to project.version.toString(), "minecraft" to (if (minecraft == "26.4") "~26.4" else minecraft), "java" to java.toString())
        inputs.properties(values)
        filesMatching("fabric.mod.json") { expand(values) }
    }
    tasks.named<Test>("test") { useJUnitPlatform() }
    tasks.named<Jar>("jar") { from(rootDir.resolve("LICENSE")) }
}
