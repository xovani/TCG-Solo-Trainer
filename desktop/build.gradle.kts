import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}
kotlin { jvmToolchain(17) }

// One release version feeds the installer, window title and in-app label.
val desktopReleaseVersion = "0.2.27"
val generateDesktopVersion by tasks.registering {
    val target = layout.buildDirectory.file("generated/desktop-version/desktop-version.properties")
    inputs.property("desktopReleaseVersion", desktopReleaseVersion)
    outputs.file(target)
    doLast {
        target.get().asFile.apply {
            parentFile.mkdirs()
            writeText("version=$desktopReleaseVersion\n", Charsets.UTF_8)
        }
    }
}
tasks.named<ProcessResources>("processResources") {
    dependsOn(generateDesktopVersion)
    from(layout.buildDirectory.dir("generated/desktop-version"))
}
dependencies {
    implementation(project(":shared"))
    implementation(project(":game-data"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.foundation)
    implementation("org.xerial:sqlite-jdbc:3.41.2.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
val verifyDesktopOffline by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Valida motor Kotlin compartilhado, 17 decks e artes PT-BR sem abrir GUI."
    dependsOn(tasks.named("classes"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("br.com.solotrainer.desktop.MainKt")
    args("--check-data")
}

compose.desktop {
    application {
        mainClass = "br.com.solotrainer.desktop.MainKt"
        nativeDistributions {
            // Keep previously opened app images intact; package each release separately.
            outputBaseDir.set(project.layout.buildDirectory.dir("compose/releases/$desktopReleaseVersion"))
            appResourcesRootDir.set(project.layout.projectDirectory.dir("piper-resources"))
            modules("java.sql", "java.desktop", "java.logging", "java.xml", "jdk.unsupported", "jdk.crypto.ec")
            targetFormats(TargetFormat.Exe)
            packageName = "PokemonTCGSoloTrainerDesktop"
            packageVersion = desktopReleaseVersion
            windows {
                perUserInstall=true
                menuGroup="Pokemon TCG Solo Trainer"
                shortcut=true
                menu=true
                upgradeUuid="f4856885-bf04-4db7-bf6d-4e0179f7c901"
            }
        }
    }
}
// Same Android audio originals; generated resources only, no editable copies.
tasks.named<ProcessResources>("processResources") { from(rootProject.file("app/src/main/res/raw")) { into("audio") } }

val verifyDesktopMatches by tasks.registering(JavaExec::class) {
    group="verification"
    dependsOn(tasks.named("classes"))
    classpath=sourceSets["main"].runtimeClasspath
    mainClass.set("br.com.solotrainer.desktop.MainKt")
    args("--smoke-session")
}

// Explicit development paths; packaged applications resolve compose.application.resources.dir.
val piperDirectory = layout.projectDirectory.dir("piper-resources/common/piper").asFile.absolutePath
tasks.withType<JavaExec>().configureEach { systemProperty("solo.piper.dir", piperDirectory) }
tasks.withType<Test>().configureEach { systemProperty("solo.piper.dir", piperDirectory); maxHeapSize = "1536m" }

// Compose 1.8 packaging must track the external voice bundle as an explicit input.
// Otherwise the portable app image can stay UP-TO-DATE after worker/model resource changes.
tasks.configureEach {
    if (name == "createDistributable" || name == "packageExe" || name == "test") {
        inputs.dir(project.file("piper-resources")).withPropertyName("piperOfflineBundle")
    }
}
