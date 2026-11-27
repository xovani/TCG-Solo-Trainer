import groovy.json.JsonSlurper
plugins { `java-library` }

// One authoritative asset tree; Android import scripts and SDK stay unchanged.
val canonicalAssets = rootProject.file("app/src/main/assets")
sourceSets { named("main") { resources.setSrcDirs(listOf(canonicalAssets)) } }
val verifySharedCardAssets by tasks.registering {
    group = "verification"
    inputs.dir(canonicalAssets)
    doLast {
        val manifest = JsonSlurper().parse(canonicalAssets.resolve("presets/deck-library.json")) as Map<*, *>
        val decks = manifest["decks"] as List<*>
        val refs = JsonSlurper().parse(canonicalAssets.resolve(manifest["references"] as String)) as List<*>
        val images = JsonSlurper().parse(canonicalAssets.resolve("card-images/index.json")) as Map<*, *>
        check(decks.size >= 16 && refs.isNotEmpty() && refs.size == images.size)
        val keys = refs.map { item ->
            val id = (item as Map<*, *>)["id"] as Map<*, *>
            (id["setCode"] as String) + ":" + (id["number"] as String).trimStart('0').ifEmpty { "0" }
        }.toSet()
        check(keys == images.keys.toSet()) { "Identidades e imagens PT-BR divergem." }
        images.forEach { (key, value) ->
            val item = value as Map<*, *>
            check(item["language"] == "pt") { "Arte não PT: $key" }
            val asset = canonicalAssets.resolve(item["asset"] as String)
            check(asset.isFile && asset.length() == (item["bytes"] as Number).toLong()) { "Arte ausente ou diferente: $key" }
        }
        logger.lifecycle("Corpus PT-BR: ${decks.size} decks, ${refs.size} referências, ${images.size} artes.")
    }
}
tasks.named("processResources") { dependsOn(verifySharedCardAssets) }
