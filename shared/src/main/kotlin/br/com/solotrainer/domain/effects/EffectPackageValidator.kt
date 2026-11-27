package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.CardTextCompiler
import br.com.solotrainer.domain.catalogNumber
import java.net.URI
import java.time.Instant
import kotlinx.serialization.SerializationException

/** Pure validation only: no Room, catalog installation, sessions, network or Android dependencies. */
object EffectPackageValidator {
    fun validate(input: ByteArray, evidence: EffectValidationEvidence): EffectPackageValidation = try {
        validateDecoded(EffectPackageCodec.decode(input), evidence)
    } catch (e: EffectInputException) {
        EffectPackageValidation(listOf(e.diagnostic), emptyList())
    } catch (_: SerializationException) {
        EffectPackageValidation(listOf(EffectDiagnostic(EffectDiagnosticCategory.FORMAT, EffectDiagnosticCode.INVALID_JSON, "$", "JSON inválido para o contrato externo.")), emptyList())
    } catch (_: IllegalArgumentException) {
        EffectPackageValidation(listOf(EffectDiagnostic(EffectDiagnosticCategory.FORMAT, EffectDiagnosticCode.INVALID_JSON, "$", "Estrutura JSON inválida.")), emptyList())
    }

    private fun validateDecoded(pkg: SoloEffectPackage, evidence: EffectValidationEvidence): EffectPackageValidation {
        val diagnostics = mutableListOf<EffectDiagnostic>()
        val candidates = mutableListOf<ExecutableEffectCandidate>()
        fun issue(code: EffectDiagnosticCode, path: String, message: String, capability: String? = null) {
            diagnostics += EffectDiagnostic(EffectDiagnosticCategory.TECHNICAL, code, path, message, missingCapability = capability)
        }
        if (pkg.packageFormatVersion != 1 || pkg.effectSchemaVersion != 1)
            issue(EffectDiagnosticCode.VERSION_INCOMPATIBLE, "$", "Esperados packageFormatVersion=1 e effectSchemaVersion=1.")
        if (pkg.definitions.size !in 1..EffectPackageLimits.MAX_DEFINITIONS || pkg.requiredCapabilities.size > EffectPackageLimits.MAX_CAPABILITIES)
            issue(EffectDiagnosticCode.INVALID_PARAMETER, "$", "Limite: 1–200 definições e até 128 capacidades.")
        if (pkg.requiredCapabilities.distinct().size != pkg.requiredCapabilities.size)
            issue(EffectDiagnosticCode.INVALID_PARAMETER, "$.requiredCapabilities", "Capacidades duplicadas.")
        pkg.requiredCapabilities.filter { it !in EffectCapabilities.knownCapabilities }.forEach {
            issue(EffectDiagnosticCode.MISSING_CAPABILITY, "$.requiredCapabilities", "Capacidade ausente: ${it.take(100)}.", it.take(100))
        }
        if (pkg.requestId != evidence.requestId || pkg.batchId != evidence.batchId)
            issue(EffectDiagnosticCode.REQUEST_MISMATCH, "$", "Solicitação/lote divergem da evidência local esperada.")
        if (listOfNotNull(pkg.requestId, pkg.batchId).any { !it.matches(Regex("[A-Za-z0-9._-]{1,80}")) } || pkg.batchId != null && pkg.requestId == null)
            issue(EffectDiagnosticCode.INVALID_PARAMETER, "$", "Identificador de solicitação/lote inválido.")
        if (pkg.provenance.origin.isBlank() || pkg.provenance.origin.length > 120 || pkg.provenance.createdAt.length > 40 ||
            runCatching { Instant.parse(pkg.provenance.createdAt) }.isFailure)
            issue(EffectDiagnosticCode.INVALID_PARAMETER, "$.provenance", "Informe origem (até 120 caracteres) e data ISO-8601 UTC válidas.")
        val seen = mutableMapOf<String, String>()
        pkg.definitions.take(EffectPackageLimits.MAX_DEFINITIONS).forEachIndexed { index, definition ->
            val path = "$.definitions[$index]"
            val reference = definition.reference
            val card = reference.card
            val context = EffectContext.entries.firstOrNull { it.name == reference.effect.kind }
            val identifiersValid = card.setCode.matches(Regex("[A-Z0-9-]{1,20}")) &&
                card.number.matches(Regex("[A-Za-z0-9/-]{1,20}")) && card.provider.matches(Regex("[A-Z0-9_-]{1,40}")) &&
                card.providerId.matches(Regex("[A-Za-z0-9._-]{1,80}")) && reference.effect.key.matches(Regex("[A-Za-z0-9:._-]{1,80}")) &&
                reference.effect.name.isNotBlank() && reference.effect.name.length <= 200
            if (!identifiersValid || context == null) issue(EffectDiagnosticCode.INVALID_REFERENCE, "$path.reference", "Identidade da carta/componente inválida.")
            if (!card.variant.matches(Regex("[A-Za-z0-9._-]{1,40}")))
                issue(EffectDiagnosticCode.IDENTITY_AMBIGUOUS, "$path.reference.card.variant", "Variante explícita e verificável é obrigatória; não inferir por nome.")
            if (reference.text.isBlank() || reference.text.length > EffectPackageLimits.MAX_TEXT_CHARS || reference.language !in setOf("en", "pt"))
                issue(EffectDiagnosticCode.INCOMPLETE_TEXT, "$path.reference", "Texto integral de até 6.000 caracteres em en/pt é obrigatório.")
            val uri = runCatching { URI(reference.source) }.getOrNull()
            if (reference.source.length > 400 || uri?.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null ||
                !reference.mechanicsDigest.matches(Regex("sha256:[0-9a-f]{64}")))
                issue(EffectDiagnosticCode.INVALID_REFERENCE, "$path.reference", "Fonte HTTPS pública e digest mecânico SHA-256 são obrigatórios; a fonte não será acessada.")
            if (definition.definitionVersion !in 1..1_000_000)
                issue(EffectDiagnosticCode.INVALID_PARAMETER, "$path.definitionVersion", "Revisão deve estar entre 1 e 1.000.000.")
            if (definition.referenceDigest != EffectPackageCodec.referenceDigest(reference))
                issue(EffectDiagnosticCode.DIGEST_MISMATCH, "$path.referenceDigest", "Digest canônico v1 diverge da referência recebida.")
            // The evidence is an independent public snapshot. No self-issued digest establishes trust.
            val matches = evidence.references.filter { it.card == card && it.effect == reference.effect }
            when {
                matches.size > 1 -> issue(EffectDiagnosticCode.IDENTITY_AMBIGUOUS, "$path.reference", "Há mais de uma evidência local para esta identidade.")
                matches.isEmpty() -> issue(EffectDiagnosticCode.INVALID_REFERENCE, "$path.reference", "Carta/componente/variante não consta da evidência local esperada.")
                matches.single() != reference -> issue(EffectDiagnosticCode.DIGEST_MISMATCH, "$path.reference", "Texto, idioma, fonte ou metadados diferem da referência local.")
            }
            val identity = listOf(card.setCode, catalogNumber(card.number), card.provider, card.providerId, card.variant,
                reference.effect.kind, reference.effect.key).joinToString("|")
            // Same effect cannot silently appear twice, even under another revision or spelling of its number.
            val content = EffectPackageCodec.json.encodeToString(ExternalEffectDefinition.serializer(), definition)
            seen.putIfAbsent(identity, content)?.let { previous ->
                issue(if (previous == content) EffectDiagnosticCode.DUPLICATE_DEFINITION else EffectDiagnosticCode.DEFINITION_CONFLICT,
                    path, "Definição repetida/conflitante para o mesmo componente; nenhuma mesclagem automática nesta etapa.")
            }
            definition.diagnostics.forEach { clause ->
                val code = when (clause.kind) {
                    "COST" -> EffectDiagnosticCode.COST_NOT_REPRESENTABLE
                    "CONDITION" -> EffectDiagnosticCode.CONDITION_NOT_REPRESENTABLE
                    "MODIFIER" -> EffectDiagnosticCode.TEMPORARY_MODIFIER_UNAVAILABLE
                    "TRIGGER" -> EffectDiagnosticCode.TRIGGER_UNSUPPORTED
                    "TEXT" -> EffectDiagnosticCode.INCOMPLETE_TEXT
                    else -> EffectDiagnosticCode.UNRESOLVED_CLAUSE
                }
                issue(code, "$path.diagnostics", "Cláusula ainda não resolvida (${clause.kind.take(40)}): ${clause.text.take(160)}")
            }
            val external = definition.program
            if (external == null) issue(EffectDiagnosticCode.UNRESOLVED_CLAUSE, "$path.program", "Definição sem programa executável integral.")
            else if (context != null) {
                val (program, problems) = EffectCapabilities.compile(external, context, reference.text, "$path.program")
                diagnostics += problems
                if (program != null) {
                    (EffectCapabilities.requiredFor(program, context) - pkg.requiredCapabilities.toSet()).forEach {
                        issue(EffectDiagnosticCode.MISSING_CAPABILITY, "$.requiredCapabilities", "Capacidade usada mas não declarada: $it.", it)
                    }
                    val compiledText = if (reference.language != "en") null else when (context) {
                        EffectContext.TRAINER -> CardTextCompiler.trainer(reference.text).program
                        EffectContext.ABILITY -> CardTextCompiler.ability(reference.text).program
                        EffectContext.ATTACK -> CardTextCompiler.attack(reference.text).program
                    }
                    if (compiledText != null && compiledText != program)
                        diagnostics += EffectDiagnostic(EffectDiagnosticCategory.SEMANTIC_REVIEW, EffectDiagnosticCode.SEMANTIC_MISMATCH,
                            path, "A interpretação difere do programa produzido pelo compilador local; bloqueada para revisão.")
                    candidates += ExecutableEffectCandidate(definition, program)
                }
            }
        }
        if (diagnostics.none { it.blocking }) diagnostics += EffectDiagnostic(EffectDiagnosticCategory.SEMANTIC_REVIEW,
            EffectDiagnosticCode.SEMANTIC_REVIEW_REQUIRED, "$", "Compatibilidade técnica somente: interpretação requer revisão. Isto não habilita carta nem altera o motor.", blocking = false)
        return EffectPackageValidation(diagnostics.toList(), if (diagnostics.any { it.blocking }) emptyList() else candidates.toList())
    }
}
