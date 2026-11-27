package br.com.solotrainer.domain.effects

import java.io.File
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Publishes validation evidence into build/reports. It never writes product assets or documentation. */
class EffectContractArtifactsTest {
    @Test fun `produce schema catalog and bounded examples from the actual implementation`() {
        val project = generateSequence(File(requireNotNull(System.getProperty("user.dir")))) { it.parentFile }
            .first { File(it, "settings.gradle.kts").isFile }
        val output = File(project, "app/build/reports/effect-contract").also { it.mkdirs() }
        val valid = EffectPackageFixtures.pkg()
        val d = valid.definitions.single()
        val invalid = valid.copy(definitions = listOf(d.copy(program = d.program!!.copy(instructions = listOf(ExternalEffectInstruction("EXECUTE_SCRIPT"))))))
        val unfamiliarReference = d.reference.copy(text = "Take two cards from the top of your deck and add them to your hand.")
        val unfamiliar = valid.copy(definitions = listOf(d.copy(reference = unfamiliarReference,
            referenceDigest = EffectPackageCodec.referenceDigest(unfamiliarReference))))
        assertTrue(EffectPackageFixtures.validate(unfamiliar).technicallyCompatible)
        assertTrue(EffectPackageFixtures.validate(valid).technicallyCompatible)
        assertFalse(EffectPackageFixtures.validate(invalid).technicallyCompatible)
        val pretty = Json { prettyPrint = true }
        val artifacts = mapOf(
            "effect-package-v1.schema.json" to EffectPackageCodec.schema(),
            "capabilities-v1.json" to EffectCapabilities.catalog(),
            "valid-draw.json" to Json.parseToJsonElement(EffectPackageCodec.encode(valid)),
            "invalid-opcode.json" to Json.parseToJsonElement(EffectPackageCodec.encode(invalid)),
            "valid-unrecognized-wording.json" to Json.parseToJsonElement(EffectPackageCodec.encode(unfamiliar)),
        )
        artifacts.forEach { (name, value) -> output.resolve(name).writeText(pretty.encodeToString(JsonElement.serializer(), value), Charsets.UTF_8) }
        // Once published, the docs snapshots must agree; they cannot drift from the executable registry/schema.
        val docs = File(project, "docs/examples/effects-020")
        if (docs.isDirectory) artifacts.forEach { (name, value) ->
            assertEquals("Published contract drift: $name", value, Json.parseToJsonElement(docs.resolve(name).readText(Charsets.UTF_8)))
        }
    }
}
