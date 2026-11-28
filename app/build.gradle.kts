import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "br.com.solotrainer"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.com.solotrainer"
        minSdk = 26
        targetSdk = 35
        versionCode = 69
        versionName = "0.20.38"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions.unitTests.isIncludeAndroidResources = true
    testOptions.unitTests.all { task ->
        // Keep the Robolectric download lock inside the writable project, not the Windows profile.
        task.systemProperty("user.home", rootProject.file(".android").absolutePath)
        task.systemProperty("java.io.tmpdir", rootProject.file(".android/test-tmp").absolutePath)
        task.doFirst { rootProject.file(".android/test-tmp").mkdirs() }
        task.systemProperty("maven.repo.local", rootProject.file(".gradle-user-home/robolectric").absolutePath)
        task.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    }
    sourceSets.getByName("test").resources.srcDir("src/main/assets")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

val verifyDeckLibraryAssets by tasks.registering {
    group = "verification"
    description = "Confere todas as listas e referências PT/EN que precisam acompanhar o APK."
    inputs.dir("src/main/assets/presets")
    doLast {
        val assets = file("src/main/assets")
        val manifest = JsonSlurper().parse(assets.resolve("presets/deck-library.json")) as Map<*, *>
        val decks = manifest["decks"] as List<*>
        val references = JsonSlurper().parse(assets.resolve(manifest["references"] as String)) as List<*>
        fun key(set: String, number: String) = "$set:${number.trimStart('0').ifEmpty { "0" }}"
        val available = references.map { value ->
            val ref = value as Map<*, *>; val id = ref["id"] as Map<*, *>
            check(ref["portuguese"] != null) { "Referência sem português: $id" }
            key(id["setCode"] as String, id["number"] as String)
        }.toSet()
        val used = mutableSetOf<String>()
        val entry = Regex("^(\\d+)\\s+.+?\\s+([A-Z0-9-]+)\\s+([A-Za-z0-9/-]+)$")
        check(decks.isNotEmpty() && available.size == references.size)
        decks.forEach { value ->
            val deck = value as Map<*, *>
            val matches = assets.resolve(deck["asset"] as String).readLines().mapNotNull { entry.matchEntire(it.trim()) }
            check(matches.sumOf { it.groupValues[1].toInt() } == 60) { "Deck incompleto no APK: ${deck["name"]}" }
            matches.forEach { used += key(it.groupValues[2], it.groupValues[3]) }
        }
        check(used == available) { "As referências do APK não cobrem todas as listas distribuídas." }
        logger.lifecycle("Biblioteca offline: ${decks.size} decks completos, ${available.size} referências PT/EN.")
    }
}
tasks.named("preBuild") { dependsOn(verifyDeckLibraryAssets) }
// A deliverable APK must pass the executable coverage tests as well as the asset check.
tasks.configureEach {
    if (name == "assembleDebug") finalizedBy("testDebugUnitTest")
    if (name == "assembleRelease") finalizedBy("testReleaseUnitTest")
}

kapt {
    arguments { arg("room.schemaLocation", "$projectDir/schemas") }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2025.03.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    kapt("androidx.room:room-compiler:2.7.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    testImplementation("junit:junit:4.13.2")
    // Host-only Android/Room migration tests; never included in the installed APK.
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(platform("androidx.compose:compose-bom:2025.03.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.03.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    // Espresso 3.5 reflects removed InputManager APIs on current Android; test APK only.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
