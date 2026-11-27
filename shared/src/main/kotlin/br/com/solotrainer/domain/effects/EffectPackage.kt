package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.EffectProgram
import kotlinx.serialization.Serializable

/** External DTOs. Never decoded using the session repository's permissive Json configuration. */
@Serializable data class SoloEffectPackage(
    val packageFormatVersion: Int,
    val effectSchemaVersion: Int,
    val requiredCapabilities: List<String>,
    val definitions: List<ExternalEffectDefinition>,
    val provenance: EffectProvenance,
    val requestId: String? = null,
    val batchId: String? = null,
)
@Serializable data class EffectProvenance(val origin: String, val createdAt: String)
@Serializable data class EffectCardKey(
    val setCode: String, val number: String, val provider: String, val providerId: String, val variant: String,
)
@Serializable data class EffectComponentKey(val kind: String, val key: String, val name: String)
@Serializable data class EffectReference(
    val card: EffectCardKey, val effect: EffectComponentKey,
    val language: String, val text: String, val source: String, val mechanicsDigest: String,
)
@Serializable data class ExternalEffectDefinition(
    val reference: EffectReference,
    val referenceDigest: String,
    val definitionVersion: Int,
    val program: ExternalEffectProgram?,
    val diagnostics: List<UnresolvedEffectClause> = emptyList(),
)
/** Unresolved clauses are data for diagnostics, never instructions or permission to execute. */
@Serializable data class UnresolvedEffectClause(val kind: String, val text: String)
@Serializable data class ExternalEffectProgram(
    val irVersion: Int,
    val trigger: String,
    val instructions: List<ExternalEffectInstruction>,
    val cost: ExternalEffectCost = ExternalEffectCost(),
    val requirements: List<String> = emptyList(),
    val oncePerTurn: Boolean = false,
    val modifiers: List<UnresolvedEffectClause> = emptyList(),
)
@Serializable data class ExternalEffectCost(val kind: String = "HAND_DISCARD", val amount: Int = 0)
@Serializable data class ExternalCardSelector(val kind: String = "ANY", val type: String? = null, val maxHp: Int? = null)
@Serializable data class ExternalEffectInstruction(
    val opcode: String, val amount: Int = 1,
    val selector: ExternalCardSelector = ExternalCardSelector(),
    val destination: String = "HAND", val optional: Boolean = false,
    val targetType: String? = null, val sameTarget: Boolean = false,
)

enum class EffectContext(val trigger: String) {
    TRAINER("PLAY_TRAINER"), ABILITY("ACTIVATE_ABILITY"), ATTACK("ATTACK")
}
enum class EffectDiagnosticCategory { FORMAT, TECHNICAL, SEMANTIC_REVIEW }
enum class EffectDiagnosticCode {
    INVALID_JSON, INVALID_UTF8, INPUT_TOO_LARGE, COMPLEXITY_LIMIT, DUPLICATE_KEY, UNKNOWN_FIELD, INVALID_TYPE,
    VERSION_INCOMPATIBLE, UNKNOWN_OPCODE, CONTEXT_NOT_ALLOWED, INVALID_PARAMETER, UNSUPPORTED_COMBINATION,
    SEQUENCING_UNPROVEN, INCOMPATIBLE_SELECTOR, COST_NOT_REPRESENTABLE, CONDITION_NOT_REPRESENTABLE,
    TEMPORARY_MODIFIER_UNAVAILABLE, TRIGGER_UNSUPPORTED, IDENTITY_AMBIGUOUS, INVALID_REFERENCE,
    INCOMPLETE_TEXT, DIGEST_MISMATCH, MISSING_CAPABILITY, UNRESOLVED_CLAUSE, DUPLICATE_DEFINITION,
    DEFINITION_CONFLICT, REQUEST_MISMATCH, SEMANTIC_MISMATCH, SEMANTIC_REVIEW_REQUIRED,
}
data class EffectDiagnostic(
    val category: EffectDiagnosticCategory, val code: EffectDiagnosticCode,
    val path: String, val message: String, val blocking: Boolean = true, val missingCapability: String? = null,
)
/** A candidate is not a validated card, activation, legal action or permission to mutate a session. */
data class ExecutableEffectCandidate(val definition: ExternalEffectDefinition, val program: EffectProgram)
data class EffectPackageValidation(
    val diagnostics: List<EffectDiagnostic>, val candidates: List<ExecutableEffectCandidate>,
) {
    val technicallyCompatible: Boolean get() = diagnostics.none { it.blocking }
    val semanticReviewRequired: Boolean get() = candidates.isNotEmpty()
}
data class EffectValidationEvidence(
    /** Must come from independently obtained public references, never from the received package itself. */
    val references: List<EffectReference>, val requestId: String? = null, val batchId: String? = null,
)

/** One stable effect identity, shared by persistence, prompts and portable packages. */
object EffectIdentity {
    fun key(reference: EffectReference) = EffectPackageCodec.sha256(listOf(
        br.com.solotrainer.domain.catalogKey(br.com.solotrainer.domain.CardId(reference.card.setCode, reference.card.number)),
        reference.card.provider, reference.card.providerId, reference.card.variant, reference.effect.kind, reference.effect.key).joinToString("|"))
}

object EffectPackageLimits {
    const val MAX_BYTES = 2 * 1024 * 1024
    const val MAX_DEPTH = 16
    const val MAX_NODES = 50_000
    const val MAX_TOKEN_CHARS = 30_000
    const val MAX_ARRAY_ENTRIES = 2_400
    const val MAX_DEFINITIONS = 200
    const val MAX_INSTRUCTIONS = 12
    const val MAX_TEXT_CHARS = 6_000
    const val MAX_CAPABILITIES = 128
}
