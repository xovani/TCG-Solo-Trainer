package br.com.solotrainer.domain.effects

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

class EffectInputException(val diagnostic: EffectDiagnostic) : IllegalArgumentException(diagnostic.message)
fun formatError(code: EffectDiagnosticCode, path: String, message: String): Nothing =
    throw EffectInputException(EffectDiagnostic(EffectDiagnosticCategory.FORMAT, code, path, message))

/** Bounded lexical pass BEFORE constructing a JSON tree. Also rejects escaped duplicate keys. */
private class ExternalJsonGuard(private val input: String) {
    private var position = 0
    private var nodes = 0
    fun check() {
        value(0)
        whitespace()
        if (position != input.length) invalid()
    }
    private fun whitespace() { while (position < input.length && input[position] in " \t\r\n") position++ }
    private fun invalid(): Nothing = formatError(EffectDiagnosticCode.INVALID_JSON, "$", "JSON inválido na posição $position.")
    private fun take(c: Char): Boolean {
        whitespace()
        return if (position < input.length && input[position] == c) { position++; true } else false
    }
    private fun value(depth: Int) {
        whitespace()
        if (++nodes > EffectPackageLimits.MAX_NODES || depth > EffectPackageLimits.MAX_DEPTH)
            formatError(EffectDiagnosticCode.COMPLEXITY_LIMIT, "$", "Estrutura excede o limite de profundidade ou elementos.")
        if (position >= input.length) invalid()
        when (input[position]) {
            '{' -> {
                position++; val keys = mutableSetOf<String>()
                if (take('}')) return
                do {
                    whitespace()
                    val key = string()
                    if (!keys.add(key)) formatError(EffectDiagnosticCode.DUPLICATE_KEY, "$", "Chave duplicada: ${key.take(80)}.")
                    if (keys.size > 64) formatError(EffectDiagnosticCode.COMPLEXITY_LIMIT, "$", "Objeto com campos em excesso.")
                    if (!take(':')) invalid()
                    value(depth + 1)
                } while (take(','))
                if (!take('}')) invalid()
            }
            '[' -> {
                position++; var count = 0
                if (take(']')) return
                do {
                    if (++count > EffectPackageLimits.MAX_ARRAY_ENTRIES)
                        formatError(EffectDiagnosticCode.COMPLEXITY_LIMIT, "$", "Lista excede o limite de elementos.")
                    value(depth + 1)
                } while (take(','))
                if (!take(']')) invalid()
            }
            '"' -> string()
            't' -> literal("true")
            'f' -> literal("false")
            'n' -> literal("null")
            else -> number()
        }
    }
    private fun literal(text: String) { if (!input.startsWith(text, position)) invalid(); position += text.length }
    private fun number() {
        val start = position
        if (position < input.length && input[position] == '-') position++
        if (position >= input.length) invalid()
        if (input[position] == '0') position++ else {
            if (input[position] !in '1'..'9') invalid()
            while (position < input.length && input[position] in '0'..'9') position++
        }
        if (position < input.length && input[position] == '.') {
            position++; val first = position
            while (position < input.length && input[position] in '0'..'9') position++
            if (first == position) invalid()
        }
        if (position < input.length && input[position] in "eE") {
            position++
            if (position < input.length && input[position] in "+-") position++
            val first = position
            while (position < input.length && input[position] in '0'..'9') position++
            if (first == position) invalid()
        }
        if (position - start > 32) formatError(EffectDiagnosticCode.COMPLEXITY_LIMIT, "$", "Número excessivamente longo.")
    }
    private fun string(): String {
        if (position >= input.length || input[position] != '"') invalid()
        val start = position++
        while (position < input.length) {
            val c = input[position++]
            if (c == '"') {
                val result = EffectPackageCodec.json.decodeFromString<String>(input.substring(start, position))
                var i = 0
                while (i < result.length) {
                    if (result[i].isHighSurrogate()) {
                        if (i + 1 >= result.length || !result[++i].isLowSurrogate()) invalid()
                    } else if (result[i].isLowSurrogate()) invalid()
                    i++
                }
                return result
            }
            if (c < ' ') invalid()
            if (c == '\\') {
                if (position >= input.length) invalid()
                when (input[position++]) {
                    '"', '\\', '/', 'b', 'f', 'n', 'r', 't' -> Unit
                    'u' -> repeat(4) { if (position >= input.length || input[position++].digitToIntOrNull(16) == null) invalid() }
                    else -> invalid()
                }
            }
            if (position - start > EffectPackageLimits.MAX_TOKEN_CHARS)
                formatError(EffectDiagnosticCode.COMPLEXITY_LIMIT, "$", "Texto individual excessivamente longo.")
        }
        invalid()
    }
}

/** One shape table drives type/unknown-field checks and the published JSON Schema. */
sealed interface EffectJsonShape {
    data class ObjectShape(val fields: Map<String, EffectJsonShape>, val required: Set<String> = fields.keys) : EffectJsonShape
    data class ArrayShape(val item: EffectJsonShape) : EffectJsonShape
    data class Nullable(val shape: EffectJsonShape) : EffectJsonShape
    data object Text : EffectJsonShape
    data object Integer : EffectJsonShape
    data object Flag : EffectJsonShape
}

object EffectPackageCodec {
    val json = Json { ignoreUnknownKeys = false; isLenient = false; coerceInputValues = false; encodeDefaults = true }
    private fun obj(vararg fields: Pair<String, EffectJsonShape>, required: Set<String>? = null) =
        EffectJsonShape.ObjectShape(linkedMapOf(*fields), required ?: fields.map { it.first }.toSet())
    private val text = EffectJsonShape.Text
    private val integer = EffectJsonShape.Integer
    private val flag = EffectJsonShape.Flag
    private fun array(item: EffectJsonShape) = EffectJsonShape.ArrayShape(item)
    private fun nullable(item: EffectJsonShape) = EffectJsonShape.Nullable(item)
    private val clause = obj("kind" to text, "text" to text)
    private val selector = obj("kind" to text, "type" to nullable(text), "maxHp" to nullable(integer), required = emptySet())
    private val instruction = obj("opcode" to text, "amount" to integer, "selector" to selector, "destination" to text,
        "optional" to flag, "targetType" to nullable(text), "sameTarget" to flag, required = setOf("opcode"))
    private val program = obj("irVersion" to integer, "trigger" to text, "instructions" to array(instruction),
        "cost" to obj("kind" to text, "amount" to integer, required = emptySet()), "requirements" to array(text),
        "oncePerTurn" to flag, "modifiers" to array(clause), required = setOf("irVersion", "trigger", "instructions"))
    private val reference = obj("card" to obj("setCode" to text, "number" to text, "provider" to text, "providerId" to text, "variant" to text),
        "effect" to obj("kind" to text, "key" to text, "name" to text), "language" to text,
        "text" to text, "source" to text, "mechanicsDigest" to text)
    private val definition = obj("reference" to reference, "referenceDigest" to text, "definitionVersion" to integer,
        "program" to nullable(program), "diagnostics" to array(clause), required = setOf("reference", "referenceDigest", "definitionVersion", "program"))
    private val shape = obj("packageFormatVersion" to integer, "effectSchemaVersion" to integer,
        "requiredCapabilities" to array(text), "definitions" to array(definition),
        "provenance" to obj("origin" to text, "createdAt" to text), "requestId" to nullable(text), "batchId" to nullable(text),
        required = setOf("packageFormatVersion", "effectSchemaVersion", "requiredCapabilities", "definitions", "provenance"))

    /** Same bounded lexical guard for independently cached mechanical references; no package decoding. */
    fun referenceObject(source: String): JsonObject {
        require(source.length <= EffectPackageLimits.MAX_TOKEN_CHARS) { "Referência excede 30 mil caracteres." }
        ExternalJsonGuard(source).check()
        return json.parseToJsonElement(source).jsonObject
    }
    fun guardedElement(bytes: ByteArray): JsonElement {
        if (bytes.size > EffectPackageLimits.MAX_BYTES) formatError(EffectDiagnosticCode.INPUT_TOO_LARGE, "$", "Pacote excede 2 MiB.")
        val source = try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            formatError(EffectDiagnosticCode.INVALID_UTF8, "$", "Arquivo não é UTF-8 válido.")
        }
        ExternalJsonGuard(source).check()
        return json.parseToJsonElement(source)
    }
    fun decode(bytes: ByteArray): SoloEffectPackage {
        val element = guardedElement(bytes)
        checkShape(shape, element, "$")
        return json.decodeFromJsonElement(element)
    }
    fun encode(value: SoloEffectPackage): String = json.encodeToString(value)
    fun schema(): JsonObject = schemaOf(shape).jsonObject.let {
        JsonObject(mapOf("\$schema" to JsonPrimitive("https://json-schema.org/draft/2020-12/schema"),
            "title" to JsonPrimitive("Solo Trainer Effect Package 1 / Effect Schema 1")) + it)
    }
    private fun checkShape(shape: EffectJsonShape, value: JsonElement, path: String) {
        if (shape is EffectJsonShape.Nullable) { if (value != JsonNull) checkShape(shape.shape, value, path); return }
        fun invalid(): Nothing = formatError(EffectDiagnosticCode.INVALID_TYPE, path, "Tipo inválido ou campo obrigatório ausente: $path.")
        when (shape) {
            is EffectJsonShape.ObjectShape -> {
                val o = value as? JsonObject ?: invalid()
                o.keys.firstOrNull { it !in shape.fields }?.let { formatError(EffectDiagnosticCode.UNKNOWN_FIELD, "$path.${it.take(80)}", "Campo não permitido: ${it.take(80)}.") }
                if (!o.keys.containsAll(shape.required)) invalid()
                o.forEach { (key, v) -> checkShape(shape.fields.getValue(key), v, "$path.$key") }
            }
            is EffectJsonShape.ArrayShape -> (value as? JsonArray ?: invalid()).forEachIndexed { i, item -> checkShape(shape.item, item, "$path[$i]") }
            EffectJsonShape.Text -> if ((value as? JsonPrimitive)?.isString != true) invalid()
            EffectJsonShape.Integer -> if (value !is JsonPrimitive || value.isString || !value.content.matches(Regex("-?(0|[1-9][0-9]*)")) || value.intOrNull == null) invalid()
            EffectJsonShape.Flag -> if (value !is JsonPrimitive || value.isString || value.booleanOrNull == null) invalid()
            is EffectJsonShape.Nullable -> error("Handled above")
        }
    }
    private fun schemaOf(shape: EffectJsonShape): JsonElement = buildJsonObject {
        when (shape) {
            is EffectJsonShape.ObjectShape -> {
                put("type", "object"); put("additionalProperties", false)
                put("properties", JsonObject(shape.fields.mapValues { schemaOf(it.value) }))
                put("required", JsonArray(shape.required.map(::JsonPrimitive)))
            }
            is EffectJsonShape.ArrayShape -> { put("type", "array"); put("maxItems", EffectPackageLimits.MAX_ARRAY_ENTRIES); put("items", schemaOf(shape.item)) }
            is EffectJsonShape.Nullable -> put("anyOf", JsonArray(listOf(schemaOf(shape.shape), buildJsonObject { put("type", "null") })))
            EffectJsonShape.Text -> { put("type", "string"); put("maxLength", EffectPackageLimits.MAX_TOKEN_CHARS) }
            EffectJsonShape.Integer -> { put("type", "integer"); put("minimum", Int.MIN_VALUE); put("maximum", Int.MAX_VALUE) }
            EffectJsonShape.Flag -> put("type", "boolean")
        }
    }
    /** Recursive key sorting; arrays retain order; exact Unicode/text is retained, no whitespace normalization. */
    fun referenceDigest(reference: EffectReference): String = "sha256-json-v1:" + sha256(canonical(json.encodeToJsonElement(reference)).toString())
    fun contentDigest(value: JsonElement): String = "sha256-json-v1:" + sha256(canonical(value).toString())
    fun sha256(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    private fun canonical(value: JsonElement): JsonElement = when (value) {
        is JsonObject -> JsonObject(value.toSortedMap().mapValues { canonical(it.value) })
        is JsonArray -> JsonArray(value.map(::canonical))
        else -> value
    }
}
