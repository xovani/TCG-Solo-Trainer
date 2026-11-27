plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin { jvmToolchain(17) }

val verifySingleEngineSources by tasks.registering {
    group = "verification"
    doLast {
        val legacy = rootProject.file("app/src/main/java/br/com/solotrainer/domain")
        check(!legacy.exists() || legacy.walkTopDown().none { it.isFile && it.extension == "kt" }) {
            "Motor duplicado detectado no Android: novas regras devem ficar em shared/src/main/kotlin/br/com/solotrainer/domain."
        }
    }
}
tasks.named("compileKotlin") { dependsOn(verifySingleEngineSources) }

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(project(":game-data"))
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
