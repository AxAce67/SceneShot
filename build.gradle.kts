plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19.7"
}

group = "sh.aki"
version = "${property("version")}+${property("minecraft_version")}"

loom {
    runs.named("client") { programArgs("--username", "Aki") }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-processing,-classfile", "-Werror"))
}

tasks.processResources {
    val v = version.toString()
    inputs.property("version", v)
    filesMatching("fabric.mod.json") { expand("version" to v) }
}

tasks.test { useJUnitPlatform() }
tasks.jar { from("LICENSE") }
