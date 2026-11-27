package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class EffectPackageSecurityTest {
    private val pkg get() = EffectPackageFixtures.pkg()
    private val evidence get() = EffectValidationEvidence(pkg.definitions.map { it.reference })
    private fun raw(text: String) = EffectPackageValidator.validate(text.toByteArray(), evidence)
    private fun code(result: EffectPackageValidation, code: EffectDiagnosticCode) {
        assertFalse(result.toString(), result.technicallyCompatible)
        assertTrue(result.diagnostics.toString(), result.diagnostics.any { it.code == code })
        assertTrue(result.candidates.isEmpty())
    }
    private fun program(change: (ExternalEffectProgram) -> ExternalEffectProgram) =
        EffectPackageFixtures.validate(pkg.copy(definitions = pkg.definitions.map { it.copy(program = change(it.program!!)) }))

    @Test fun `external round trip preserves data and requires semantic review`() {
        val encoded = EffectPackageCodec.encode(pkg)
        assertEquals(pkg, EffectPackageCodec.decode(encoded.toByteArray()))
        val result = raw(encoded)
        assertTrue(result.technicallyCompatible); assertTrue(result.semanticReviewRequired)
        assertEquals(1, result.candidates.size)
        assertEquals(EffectDiagnosticCategory.SEMANTIC_REVIEW, result.diagnostics.single().category)
        assertFalse(result.diagnostics.single().blocking)
    }
    @Test fun `invalid and truncated json never produces a program`() {
        listOf("", "null", "[]", "{}", "{", "{\"a\":true,}", "[1,]", "{unquoted:1}", "true false",
            "/*comment*/{}", "{\"a\":NaN}", "{\"a\":01}", "{\"a\":1e}", "{\"a\":\"\\x\"}", "{\"a\":\"\\uD800\"}").forEach {
            assertFalse(it, raw(it).technicallyCompatible)
        }
        val text = EffectPackageCodec.encode(pkg)
        for (length in listOf(1, text.length / 2, text.length - 1)) assertFalse(raw(text.take(length)).technicallyCompatible)
    }
    @Test fun `duplicate keys including escaped and nested aliases are rejected before tree construction`() {
        listOf("{\"x\":1,\"x\":2}", "{\"x\":1,\"\\u0078\":2}", "{\"nested\":{\"x\":1,\"x\":2}}").forEach {
            code(raw(it), EffectDiagnosticCode.DUPLICATE_KEY)
        }
    }
    @Test fun `unknown fields flags code urls actions and snapshots are not part of the contract`() {
        val original = Json.parseToJsonElement(EffectPackageCodec.encode(pkg)).jsonObject
        listOf("validated", "script", "kotlin", "actionId", "gameState", "remoteCodeUrl").forEach {
            code(raw(JsonObject(original + (it to JsonPrimitive("do something"))).toString()), EffectDiagnosticCode.UNKNOWN_FIELD)
        }
        code(raw(EffectPackageCodec.encode(pkg).replace("\"opcode\":\"DRAW\"", "\"opcode\":\"DRAW\",\"script\":\"eval()\"")), EffectDiagnosticCode.UNKNOWN_FIELD)
        assertFalse(raw("```json\n${EffectPackageCodec.encode(pkg)}\n```").technicallyCompatible)
    }
    @Test fun `primitive types cannot be silently coerced`() {
        val text = EffectPackageCodec.encode(pkg)
        listOf(text.replace("\"packageFormatVersion\":1", "\"packageFormatVersion\":\"1\""),
            text.replace("\"opcode\":\"DRAW\"", "\"opcode\":7"),
            text.replace("\"amount\":2", "\"amount\":2.0"),
            text.replace("\"amount\":2", "\"amount\":2e0"),
            text.replace("\"optional\":false", "\"optional\":\"false\""),
            text.replace("\"amount\":2", "\"amount\":2147483648"),
            text.replace("\"opcode\":\"DRAW\"", "\"opcode\":null")).forEach { code(raw(it), EffectDiagnosticCode.INVALID_TYPE) }
    }
    @Test fun `invalid UTF8 byte size token depth array and node budgets are enforced`() {
        code(EffectPackageValidator.validate(byteArrayOf(0xC3.toByte(), 0x28), evidence), EffectDiagnosticCode.INVALID_UTF8)
        code(EffectPackageValidator.validate(ByteArray(EffectPackageLimits.MAX_BYTES + 1), evidence), EffectDiagnosticCode.INPUT_TOO_LARGE)
        code(raw("[".repeat(18) + "0" + "]".repeat(18)), EffectDiagnosticCode.COMPLEXITY_LIMIT)
        code(raw("{\"x\":\"" + "x".repeat(30_001) + "\"}"), EffectDiagnosticCode.COMPLEXITY_LIMIT)
        code(raw(List(2401) { "0" }.joinToString(",", "[", "]")), EffectDiagnosticCode.COMPLEXITY_LIMIT)
        val nested = List(22) { List(2399) { "0" }.joinToString(",", "[", "]") }.joinToString(",", "[", "]")
        code(raw(nested), EffectDiagnosticCode.COMPLEXITY_LIMIT)
    }
    @Test fun `future package schema and IR versions are rejected`() {
        code(EffectPackageFixtures.validate(pkg.copy(packageFormatVersion = 2)), EffectDiagnosticCode.VERSION_INCOMPATIBLE)
        code(EffectPackageFixtures.validate(pkg.copy(effectSchemaVersion = 2)), EffectDiagnosticCode.VERSION_INCOMPATIBLE)
        code(program { it.copy(irVersion = 2) }, EffectDiagnosticCode.VERSION_INCOMPATIBLE)
    }
    @Test fun `unknown opcode and known opcode in the wrong context have different diagnoses`() {
        code(program { it.copy(instructions = listOf(ExternalEffectInstruction("RUN_KOTLIN"))) }, EffectDiagnosticCode.UNKNOWN_OPCODE)
        code(program { it.copy(instructions = listOf(ExternalEffectInstruction("SELF_DAMAGE", 30))) }, EffectDiagnosticCode.CONTEXT_NOT_ALLOWED)
        code(program { it.copy(instructions = listOf(ExternalEffectInstruction("DRAW", 11))) }, EffectDiagnosticCode.INVALID_PARAMETER)
    }
    @Test fun `cost conditions trigger modifier and incompleteness are independently diagnosed`() {
        code(program { it.copy(cost = ExternalEffectCost("ATTACHED_ENERGY", 1)) }, EffectDiagnosticCode.COST_NOT_REPRESENTABLE)
        code(program { it.copy(requirements = listOf("HAS_EVOLVED_THIS_TURN")) }, EffectDiagnosticCode.CONDITION_NOT_REPRESENTABLE)
        code(program { it.copy(trigger = "ON_KNOCKOUT") }, EffectDiagnosticCode.TRIGGER_UNSUPPORTED)
        code(program { it.copy(modifiers = listOf(UnresolvedEffectClause("DURATION", "until next turn"))) }, EffectDiagnosticCode.TEMPORARY_MODIFIER_UNAVAILABLE)
        code(EffectPackageFixtures.validate(pkg.copy(definitions = pkg.definitions.map { it.copy(program = null) })), EffectDiagnosticCode.UNRESOLVED_CLAUSE)
    }
    @Test fun `selector type plus hp and attack sequencing remain blocked externally`() {
        code(program { it.copy(instructions = listOf(ExternalEffectInstruction("SEARCH", selector = ExternalCardSelector("BASIC_POKEMON", "METAL", 70)))) }, EffectDiagnosticCode.INCOMPATIBLE_SELECTOR)
        val ref = EffectPackageFixtures.reference(EffectContext.ATTACK, "Draw 2 cards. This attack also does 30 damage to this Pokémon.")
        code(EffectPackageFixtures.validate(EffectPackageFixtures.pkg(ExternalEffectProgram(1, "ATTACK", listOf(
            ExternalEffectInstruction("DRAW", 2), ExternalEffectInstruction("SELF_DAMAGE", 30))), ref)), EffectDiagnosticCode.SEQUENCING_UNPROVEN)
        code(program { it.copy(cost = ExternalEffectCost(amount = 1), instructions = listOf(ExternalEffectInstruction("HEAL", 30))) }, EffectDiagnosticCode.UNSUPPORTED_COMBINATION)
    }
    @Test fun `unknown selectors types destinations and ranges never reach executor`() {
        listOf(ExternalEffectInstruction("SEARCH", selector = ExternalCardSelector("SCRIPT")),
            ExternalEffectInstruction("SEARCH", selector = ExternalCardSelector("BASIC_ENERGY", "NEW_TYPE")),
            ExternalEffectInstruction("SEARCH", selector = ExternalCardSelector("BASIC_ENERGY"), destination = "LOST_ZONE"),
            ExternalEffectInstruction("DRAW", -1), ExternalEffectInstruction("HEAL", 31),
            ExternalEffectInstruction("DRAW", targetType = "METAL"), ExternalEffectInstruction("DRAW", sameTarget = true)).forEach { i ->
            assertFalse(i.toString(), program { it.copy(instructions = listOf(i)) }.technicallyCompatible)
        }
    }
    @Test fun `reference digest cannot establish its own trust and text identity changes are rejected`() {
        val def = pkg.definitions.single()
        code(EffectPackageValidator.validate(EffectPackageCodec.encode(pkg).toByteArray(), EffectValidationEvidence(emptyList())), EffectDiagnosticCode.INVALID_REFERENCE)
        val altered = def.reference.copy(text = "Draw 3 cards.")
        val forged = pkg.copy(definitions = listOf(def.copy(reference = altered, referenceDigest = EffectPackageCodec.referenceDigest(altered))))
        code(EffectPackageFixtures.validate(forged, evidence), EffectDiagnosticCode.DIGEST_MISMATCH)
        code(EffectPackageFixtures.validate(pkg.copy(definitions = listOf(def.copy(referenceDigest = "sha256-json-v1:" + "0".repeat(64))))), EffectDiagnosticCode.DIGEST_MISMATCH)
        val badSource = def.reference.copy(source = "javascript:eval()")
        code(EffectPackageFixtures.validate(pkg.copy(definitions = listOf(def.copy(reference = badSource)))), EffectDiagnosticCode.INVALID_REFERENCE)
    }
    @Test fun `ambiguous variant and ambiguous local evidence are rejected`() {
        val def = pkg.definitions.single(); val ref = def.reference.copy(card = def.reference.card.copy(variant = ""))
        code(EffectPackageFixtures.validate(pkg.copy(definitions = listOf(def.copy(reference = ref, referenceDigest = EffectPackageCodec.referenceDigest(ref))))), EffectDiagnosticCode.IDENTITY_AMBIGUOUS)
        code(EffectPackageFixtures.validate(pkg, EffectValidationEvidence(listOf(def.reference, def.reference))), EffectDiagnosticCode.IDENTITY_AMBIGUOUS)
    }
    @Test fun `request and batch identity must match independent persisted evidence`() {
        code(EffectPackageFixtures.validate(pkg.copy(requestId = "request-a", batchId = "batch-1"), evidence), EffectDiagnosticCode.REQUEST_MISMATCH)
        assertTrue(EffectPackageFixtures.validate(pkg.copy(requestId = "request-a", batchId = "batch-1"),
            evidence.copy(requestId = "request-a", batchId = "batch-1")).technicallyCompatible)
    }
    @Test fun `missing and invented capabilities are reported by identifier`() {
        val missing = EffectPackageFixtures.validate(pkg.copy(requiredCapabilities = emptyList()))
        code(missing, EffectDiagnosticCode.MISSING_CAPABILITY)
        assertTrue(missing.diagnostics.any { it.missingCapability == "TRAINER.DRAW" })
        code(EffectPackageFixtures.validate(pkg.copy(requiredCapabilities = pkg.requiredCapabilities + "TRAINER.RUN")), EffectDiagnosticCode.MISSING_CAPABILITY)
    }
    @Test fun `unresolved author diagnostics cannot be ignored even with a valid program`() {
        listOf("COST", "CONDITION", "MODIFIER", "TRIGGER", "TEXT", "UNKNOWN").forEach { kind ->
            val result = EffectPackageFixtures.validate(pkg.copy(definitions = pkg.definitions.map { it.copy(diagnostics = listOf(UnresolvedEffectClause(kind, "missing clause"))) }))
            assertFalse(kind, result.technicallyCompatible); assertTrue(result.candidates.isEmpty())
        }
    }
    @Test fun `local text compiler disagreement blocks semantic interpretation`() {
        val result = program { it.copy(instructions = listOf(ExternalEffectInstruction("DRAW", 3))) }
        code(result, EffectDiagnosticCode.SEMANTIC_MISMATCH)
        assertTrue(result.diagnostics.any { it.category == EffectDiagnosticCategory.SEMANTIC_REVIEW && it.blocking })
    }
    @Test fun `duplicates conflicts and excessive record and instruction counts are atomic failures`() {
        val def = pkg.definitions.single()
        code(EffectPackageFixtures.validate(pkg.copy(definitions = listOf(def, def))), EffectDiagnosticCode.DUPLICATE_DEFINITION)
        code(EffectPackageFixtures.validate(pkg.copy(definitions = listOf(def, def.copy(definitionVersion = 2)))), EffectDiagnosticCode.DEFINITION_CONFLICT)
        code(EffectPackageFixtures.validate(pkg.copy(definitions = List(201) { def })), EffectDiagnosticCode.INVALID_PARAMETER)
        code(program { it.copy(instructions = List(13) { ExternalEffectInstruction("DRAW") }) }, EffectDiagnosticCode.INVALID_PARAMETER)
        code(program { it.copy(instructions = emptyList()) }, EffectDiagnosticCode.INVALID_PARAMETER)
    }
    @Test fun `canonical digest is independent of JSON property order but binds exact text and identity`() {
        val ref = pkg.definitions.single().reference
        val encoded = EffectPackageCodec.json.encodeToJsonElement(EffectReference.serializer(), ref).jsonObject
        val reordered = JsonObject(encoded.entries.reversed().associate { it.toPair() })
        val decoded = EffectPackageCodec.json.decodeFromJsonElement<EffectReference>(reordered)
        assertEquals(EffectPackageCodec.referenceDigest(ref), EffectPackageCodec.referenceDigest(decoded))
        assertNotEquals(EffectPackageCodec.referenceDigest(ref), EffectPackageCodec.referenceDigest(ref.copy(text = ref.text + " ")))
        assertNotEquals(EffectPackageCodec.referenceDigest(ref), EffectPackageCodec.referenceDigest(ref.copy(card = ref.card.copy(variant = "reverse"))))
    }
    @Test fun `published schema is generated from the strict external shape`() {
        val schema = EffectPackageCodec.schema()
        assertEquals(JsonPrimitive(false), schema["additionalProperties"])
        assertTrue(schema.getValue("properties").jsonObject.containsKey("definitions"))
        assertFalse(schema.toString().contains("gameState"))
    }
    @Test fun `exact byte depth instruction and definition boundaries are explicit`() {
        val encoded = EffectPackageCodec.encode(pkg)
        val padded = encoded + " ".repeat(EffectPackageLimits.MAX_BYTES - encoded.toByteArray().size)
        assertTrue(raw(padded).technicallyCompatible)
        assertTrue(raw("[".repeat(16) + "0" + "]".repeat(16)).diagnostics.none { it.code == EffectDiagnosticCode.COMPLEXITY_LIMIT })
        code(raw("[".repeat(17) + "0" + "]".repeat(17)), EffectDiagnosticCode.COMPLEXITY_LIMIT)
        val definitions = (1..200).map { n ->
            val reference = pkg.definitions.single().reference.let { it.copy(effect = it.effect.copy(key = "effect-$n")) }
            pkg.definitions.single().copy(reference = reference, referenceDigest = EffectPackageCodec.referenceDigest(reference))
        }
        assertTrue(EffectPackageFixtures.validate(pkg.copy(definitions = definitions)).technicallyCompatible)
        val reference = EffectPackageFixtures.reference(text = List(12) { "Draw 1 card." }.joinToString(" "))
        assertTrue(EffectPackageFixtures.validate(EffectPackageFixtures.pkg(ExternalEffectProgram(1, "PLAY_TRAINER", List(12) { ExternalEffectInstruction("DRAW") }), reference)).technicallyCompatible)
    }
}
