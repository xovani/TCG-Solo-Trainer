package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.EffectRevisionPin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable enum class DeckReferenceStatus {
    SUPPORTED_NATIVE, SUPPORTED_LOCAL, SUPPORTED_IMPORTED, PENDING, MISSING_REFERENCE, INCOMPATIBLE;
    val supported: Boolean get() = this in setOf(SUPPORTED_NATIVE, SUPPORTED_LOCAL, SUPPORTED_IMPORTED)
}
@Serializable enum class ComponentCoverage { NATIVE, LOCAL, IMPORTED, PENDING, MISSING_REFERENCE }
@Serializable data class CoverageDiagnostic(val code: String, val path: String, val message: String, val missingCapability: String? = null)
@Serializable data class DeckReferenceKey(val setCode: String, val number: String, val variant: String?, val providerId: String?)
@Serializable data class EffectComponentCoverage(
    val component: EffectComponentKey,
    val status: ComponentCoverage,
    val reference: EffectReference? = null,
    val referenceDigest: String? = null,
    val requiredCapabilities: List<String> = emptyList(),
    val revisions: List<EffectRevisionPin> = emptyList(),
    val diagnostics: List<CoverageDiagnostic> = emptyList(),
)
@Serializable data class DeckReferenceCoverage(
    val identity: DeckReferenceKey, val names: List<String>, val copies: Int,
    val status: DeckReferenceStatus, val components: List<EffectComponentCoverage>,
    val diagnostics: List<CoverageDiagnostic>, val mechanicsDigest: String? = null,
)
/** Only public card evidence. No GameState, quantities of hidden zones, actions or session snapshots. */
@Serializable data class PendingEffectEvidence(
    val reference: EffectReference, val referenceDigest: String, val mechanics: JsonObject,
    val diagnostics: List<CoverageDiagnostic>, val availableCapabilities: List<String>,
    val packageFormatVersion: Int = 1, val effectSchemaVersion: Int = 1,
)
@Serializable data class DeckEffectReport(
    val deckId: String, val deckName: String, val totalCards: Int, val distinctReferences: Int,
    val counts: Map<DeckReferenceStatus, Int>, val cards: List<DeckReferenceCoverage>,
    val pendingComponents: List<PendingEffectEvidence>, val diagnostics: List<CoverageDiagnostic>,
    val coverageComplete: Boolean, val libraryDigest: String, val capabilityCatalogDigest: String,
    val compilerVersion: Int, val coverageVersion: String,
    val packageFormatVersion: Int = 1, val effectSchemaVersion: Int = 1, val reportVersion: Int = 1,
)
