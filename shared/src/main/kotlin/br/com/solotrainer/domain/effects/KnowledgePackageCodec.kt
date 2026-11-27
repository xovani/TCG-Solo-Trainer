package br.com.solotrainer.domain.effects

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.time.Instant

@Serializable data class KnowledgeManifest(val kind: String = "Solo Trainer Knowledge Package", val effectSchemaVersion: Int = 1,
    val createdAt: String, val definitionCount: Int, val requiredCapabilities: List<String>)
@Serializable data class PortableEffect(val definition: ExternalEffectDefinition, val definitionDigest: String,
    val effectKey: String, val revisionId: String, val provenance: EffectProvenance)
@Serializable data class SoloKnowledgePackage(val knowledgeFormatVersion: Int, val manifest: KnowledgeManifest,
    val definitions: List<PortableEffect>, val contentDigest: String)

/** Strict UTF-8 single JSON, 2 MiB, <=200 records. Integrity is not authenticity or semantic approval. */
object KnowledgePackageCodec {
    private val json = Json { encodeDefaults = true }
    fun create(definitions: List<PortableEffect>, createdAt: String): SoloKnowledgePackage {
        val caps = definitions.flatMap { row ->
            val context = EffectContext.valueOf(row.definition.reference.effect.kind)
            val program = requireNotNull(row.definition.program)
            val (compiled, diagnostics) = EffectCapabilities.compile(program, context, row.definition.reference.text, "program")
            require(diagnostics.isEmpty() && compiled != null) { "Programa exportado incompatível." }
            EffectCapabilities.requiredFor(compiled, context)
        }.distinct().sorted()
        val base = SoloKnowledgePackage(1, KnowledgeManifest(createdAt = createdAt, definitionCount = definitions.size, requiredCapabilities = caps),
            definitions.sortedBy { it.revisionId }, "")
        val complete = base.copy(contentDigest = digest(base))
        return decode(encode(complete))
    }
    fun encode(value: SoloKnowledgePackage): ByteArray = json.encodeToString(value).toByteArray(Charsets.UTF_8).also {
        require(it.size <= EffectPackageLimits.MAX_BYTES) { "Conhecimento excede 2 MiB; não foi exportado parcialmente." }
    }
    fun decode(bytes: ByteArray): SoloKnowledgePackage {
        val o = EffectPackageCodec.guardedElement(bytes) as? JsonObject ?: errorFormat("Objeto JSON obrigatório.")
        fun obj(value: JsonElement?, keys: Set<String>): JsonObject {
            val result = value as? JsonObject ?: errorFormat("Objeto inválido.")
            require(result.keys == keys) { "Campos ausentes ou desconhecidos no pacote de conhecimento." }
            return result
        }
        fun text(value: JsonElement?): String = (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: errorFormat("Texto obrigatório.")
        fun integer(value: JsonElement?): Int = (value as? JsonPrimitive)?.takeIf { !it.isString && it.content.matches(Regex("0|[1-9][0-9]*")) }?.intOrNull ?: errorFormat("Inteiro obrigatório.")
        obj(o, setOf("knowledgeFormatVersion", "manifest", "definitions", "contentDigest"))
        require(integer(o["knowledgeFormatVersion"]) == 1) { "Versão futura ou incompatível de .stknowledge." }
        val m = obj(o["manifest"], setOf("kind", "effectSchemaVersion", "createdAt", "definitionCount", "requiredCapabilities"))
        require(text(m["kind"]) == "Solo Trainer Knowledge Package" && integer(m["effectSchemaVersion"]) == 1) { "Manifesto/esquema incompatível." }
        val date = text(m["createdAt"]); require(date.length <= 40); Instant.parse(date)
        val caps = (m["requiredCapabilities"] as? JsonArray)?.map(::text) ?: errorFormat("Capacidades inválidas.")
        require(caps.size <= EffectPackageLimits.MAX_CAPABILITIES && caps.distinct().size == caps.size && caps.all { it in EffectCapabilities.knownCapabilities }) { "Capacidade desconhecida ou repetida." }
        val rows = o["definitions"] as? JsonArray ?: errorFormat("Definições inválidas.")
        require(rows.size in 1..EffectPackageLimits.MAX_DEFINITIONS && rows.size == integer(m["definitionCount"])) { "Use 1–200 definições com contagem íntegra." }
        val definitions = rows.map { row ->
            val r = obj(row, setOf("definition", "definitionDigest", "effectKey", "revisionId", "provenance"))
            listOf("definitionDigest", "effectKey", "revisionId").forEach { text(r[it]) }
            val origin = obj(r["provenance"], setOf("origin", "createdAt"))
            text(origin["origin"]); text(origin["createdAt"])
            // Validate exact external DTO fields/types with the existing strict parser, BEFORE Kotlin decoding/coercion.
            val raw = buildJsonObject {
                put("packageFormatVersion", 1); put("effectSchemaVersion", 1)
                put("requiredCapabilities", m.getValue("requiredCapabilities")); put("definitions", JsonArray(listOf(r.getValue("definition"))))
                put("provenance", origin)
            }.toString().toByteArray(Charsets.UTF_8)
            val parsed = EffectPackageCodec.decode(raw)
            val def = parsed.definitions.single()
            val candidate = EffectPackageValidator.validate(raw, EffectValidationEvidence(listOf(def.reference)))
            // Self-consistency ONLY. Activation separately requires independent cached references on the destination.
            require(candidate.technicallyCompatible) { "Definição incompleta ou incompatível: ${candidate.diagnostics.filter { it.blocking }.joinToString { it.code.name }}" }
            PortableEffect(def, text(r["definitionDigest"]), text(r["effectKey"]), text(r["revisionId"]), parsed.provenance).also {
                require(it.definitionDigest == definitionDigest(def) && it.effectKey == EffectIdentity.key(def.reference) && it.revisionId == "${it.effectKey}:${def.definitionVersion}") { "Digest/revisão da definição divergente." }
            }
        }
        require(definitions.map { it.effectKey }.distinct().size == definitions.size) { "Referências/revisões duplicadas ou conflitantes no arquivo." }
        val result = SoloKnowledgePackage(1, KnowledgeManifest(createdAt = date, definitionCount = rows.size, requiredCapabilities = caps), definitions, text(o["contentDigest"]))
        require(result.contentDigest == digest(result)) { "Integridade SHA-256 do conteúdo divergente." }
        return result
    }
    fun asEffectPackage(value: SoloKnowledgePackage, requestId: String): SoloEffectPackage = SoloEffectPackage(1, 1,
        value.manifest.requiredCapabilities, value.definitions.map { it.definition },
        EffectProvenance("PORTABLE_KNOWLEDGE", value.manifest.createdAt), requestId)
    fun definitionDigest(def: ExternalEffectDefinition) = EffectPackageCodec.sha256(EffectPackageCodec.json.encodeToString(def))
    private fun digest(value: SoloKnowledgePackage): String = EffectPackageCodec.contentDigest(JsonObject(
        json.encodeToJsonElement(value).jsonObject.filterKeys { it != "contentDigest" }))
    private fun errorFormat(message: String): Nothing = throw IllegalArgumentException(message)
}
