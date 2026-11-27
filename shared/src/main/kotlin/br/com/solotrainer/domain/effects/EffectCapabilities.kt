package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*

data class EffectOperationCapability(
    val opcode: EffectOpcode, val contexts: Set<EffectContext>, val amounts: IntRange,
    val amountMultiple: Int, val selectors: Set<SelectorKind>, val destinations: Set<EffectDestination>,
    val optional: Set<Boolean>, val typedTargetRequired: Boolean = false,
) {
    fun id(context: EffectContext) = "${context.name}.${opcode.name}"
}

/** Registry for the EXTERNAL subset. Native handler symbols are intentionally not capabilities. */
object EffectCapabilities {
    const val IR_CAPABILITY = "EffectProgram.v1"
    const val DISCARD_CAPABILITY = "cost.HAND_DISCARD"
    const val ABILITY_LIMIT_CAPABILITY = "limit.ONCE_PER_POKEMON_TURN"
    private val trainer = setOf(EffectContext.TRAINER)
    private val plain = setOf(SelectorKind.ANY)
    private val hand = setOf(EffectDestination.HAND)
    val operations: List<EffectOperationCapability> = EffectOpcode.entries.map { opcode ->
        when (opcode) {
            EffectOpcode.DRAW -> EffectOperationCapability(opcode, EffectContext.entries.toSet(), 1..10, 1, plain, hand, setOf(false))
            EffectOpcode.DRAW_TO -> EffectOperationCapability(opcode, trainer, 1..10, 1, plain, hand, setOf(false))
            EffectOpcode.SEARCH -> EffectOperationCapability(opcode, trainer, 1..3, 1, SelectorKind.entries.toSet() - SelectorKind.ANY,
                setOf(EffectDestination.HAND, EffectDestination.BENCH), setOf(false, true))
            EffectOpcode.RECOVER -> EffectOperationCapability(opcode, trainer, 1..3, 1,
                setOf(SelectorKind.POKEMON, SelectorKind.BASIC_ENERGY, SelectorKind.POKEMON_OR_ENERGY),
                setOf(EffectDestination.HAND, EffectDestination.DECK), setOf(false, true))
            EffectOpcode.SWITCH, EffectOpcode.GUST -> EffectOperationCapability(opcode, trainer, 1..1, 1, plain, hand, setOf(false))
            EffectOpcode.HEAL -> EffectOperationCapability(opcode, trainer, 10..500, 10, plain, hand, setOf(false))
            EffectOpcode.ATTACH_DISCARD -> EffectOperationCapability(opcode, trainer, 1..3, 1, setOf(SelectorKind.BASIC_ENERGY),
                setOf(EffectDestination.FIELD), setOf(false, true), typedTargetRequired = true)
            EffectOpcode.RETURN_ENERGY_BONUS -> EffectOperationCapability(opcode, setOf(EffectContext.ATTACK), 10..500, 10, plain, hand, setOf(true))
            EffectOpcode.SELF_DAMAGE -> EffectOperationCapability(opcode, setOf(EffectContext.ATTACK), 10..500, 10, plain, hand, setOf(false))
        }
    }
    fun requirementId(value: ProgramRequirement) = "requirement.${value.name}"
    val knownCapabilities: Set<String> get() = operations.flatMap { op -> op.contexts.map(op::id) }.toSet() +
        IR_CAPABILITY + DISCARD_CAPABILITY + ABILITY_LIMIT_CAPABILITY + ProgramRequirement.entries.map(::requirementId)

    fun requiredFor(program: EffectProgram, context: EffectContext): Set<String> = buildSet {
        add(IR_CAPABILITY)
        program.instructions.forEach { add(operations.single { row -> row.opcode == it.opcode }.id(context)) }
        if (program.discardCost > 0) add(DISCARD_CAPABILITY)
        if (program.oncePerTurn) add(ABILITY_LIMIT_CAPABILITY)
        program.requirements.forEach { add(requirementId(it)) }
    }

    /** Machine-readable catalog is built from the same entries used by compile(), not a second opcode list. */
    fun catalog(): JsonObject = buildJsonObject {
        put("effectSchemaVersion", 1); put("irVersion", 1)
        put("maxInstructions", EffectPackageLimits.MAX_INSTRUCTIONS)
        put("maxDiscardCost", 3)
        put("requirements", JsonArray(ProgramRequirement.entries.map { JsonPrimitive(it.name) }))
        put("knownCapabilities", JsonArray(knownCapabilities.sorted().map(::JsonPrimitive)))
        put("selectorParameters", buildJsonObject {
            put("energyTypes", JsonArray(EnergyType.entries.map { JsonPrimitive(it.name) }))
            put("typeAllowedFor", JsonArray(listOf("BASIC_POKEMON", "BASIC_ENERGY").map(::JsonPrimitive)))
            put("maxHpAllowedFor", "BASIC_POKEMON"); put("minimumMaxHp", 10); put("maximumMaxHp", 500)
            put("typeAndMaxHpTogether", false)
        })
        put("cost", buildJsonObject {
            put("kind", "HAND_DISCARD"); put("minimumAmount", 0); put("maximumAmount", 3)
            put("positiveCostOnlyWith", JsonArray(listOf(EffectOpcode.DRAW, EffectOpcode.DRAW_TO, EffectOpcode.SEARCH).map { JsonPrimitive(it.name) }))
            put("order", "BEFORE_INSTRUCTIONS")
        })
        put("contexts", JsonArray(EffectContext.entries.map { context -> buildJsonObject {
            put("context", context.name); put("trigger", context.trigger)
            put("costsAllowed", context == EffectContext.TRAINER)
            put("requirementsAllowed", context == EffectContext.TRAINER)
            put("oncePerTurn", context == EffectContext.ABILITY)
            put("sequence", if (context == EffectContext.ATTACK) "SINGLE_INSTRUCTION_ONLY" else "ORDERED_CONTINUATIONS")
        } }))
        put("restrictions", JsonArray(listOf(
            "Tipo e PV no mesmo seletor são bloqueados: a tradução interna não preserva ambos.",
            "BENCH em SEARCH exige BASIC_POKEMON; ATTACH_DISCARD exige alvo tipado e sameTarget=true.",
            "Custo de descarte só com DRAW, DRAW_TO e SEARCH; antes do benefício.",
            "Ataque externo tem uma instrução: sequências de compra/dano próprio não foram comprovadas.",
            "Habilidade: somente compra, uma vez por Pokémon por turno, sem custo ou requisito.",
            "Sem modificadores, gatilhos passivos, fórmulas ou handlers específicos externos."
        ).map(::JsonPrimitive)))
        put("operations", JsonArray(operations.map { op -> buildJsonObject {
            put("opcode", op.opcode.name)
            put("contexts", JsonArray(op.contexts.map { JsonPrimitive(it.name) }))
            put("minimumAmount", op.amounts.first); put("maximumAmount", op.amounts.last); put("amountMultiple", op.amountMultiple)
            put("selectors", JsonArray(op.selectors.map { JsonPrimitive(it.name) }))
            put("destinations", JsonArray(op.destinations.map { JsonPrimitive(it.name) }))
            put("optional", JsonArray(op.optional.map(::JsonPrimitive)))
            put("typedTargetRequired", op.typedTargetRequired)
            put("sameTarget", op.typedTargetRequired)
            put("parameters", JsonArray(listOf("opcode", "amount", "selector", "destination", "optional", "targetType", "sameTarget").map(::JsonPrimitive)))
        } }))
    }

    fun compile(external: ExternalEffectProgram, context: EffectContext, source: String, path: String): Pair<EffectProgram?, List<EffectDiagnostic>> {
        val issues = mutableListOf<EffectDiagnostic>()
        fun issue(code: EffectDiagnosticCode, field: String, message: String, capability: String? = null) {
            issues += EffectDiagnostic(EffectDiagnosticCategory.TECHNICAL, code, "$path.$field", message, missingCapability = capability)
        }
        if (external.irVersion != 1) issue(EffectDiagnosticCode.VERSION_INCOMPATIBLE, "irVersion", "IR ${external.irVersion} não suportada; esperada 1.")
        if (external.trigger != context.trigger) issue(EffectDiagnosticCode.TRIGGER_UNSUPPORTED, "trigger", "Gatilho permitido neste contexto: ${context.trigger}.", "trigger.${external.trigger}")
        if (external.instructions.size !in 1..EffectPackageLimits.MAX_INSTRUCTIONS)
            issue(EffectDiagnosticCode.INVALID_PARAMETER, "instructions", "Use de 1 a 12 instruções.")
        if (context == EffectContext.ATTACK && external.instructions.size > 1)
            issue(EffectDiagnosticCode.SEQUENCING_UNPROVEN, "instructions", "Ataques externos aceitam uma instrução; ordem composta não comprovada.")
        if (external.cost.kind != "HAND_DISCARD" || external.cost.amount !in 0..3 || context != EffectContext.TRAINER && external.cost.amount != 0)
            issue(EffectDiagnosticCode.COST_NOT_REPRESENTABLE, "cost", "Só descarte de 0–3 outras cartas da mão em Treinador é representável.", "cost.${external.cost.kind}")
        if (external.oncePerTurn != (context == EffectContext.ABILITY))
            issue(EffectDiagnosticCode.UNSUPPORTED_COMBINATION, "oncePerTurn", "Limite por Pokémon por turno é obrigatório apenas para habilidade.")
        val requirements = external.requirements.mapNotNull { value ->
            ProgramRequirement.entries.firstOrNull { it.name == value }?.takeIf { context == EffectContext.TRAINER }.also {
                if (it == null) issue(EffectDiagnosticCode.CONDITION_NOT_REPRESENTABLE, "requirements", "Condição não disponível neste contexto: ${value.take(80)}.", "requirement.$value")
            }
        }
        if (external.requirements.size > 2 || requirements.distinct().size != requirements.size)
            issue(EffectDiagnosticCode.UNSUPPORTED_COMBINATION, "requirements", "Requisitos duplicados ou excessivos.")
        if (external.modifiers.isNotEmpty())
            issue(EffectDiagnosticCode.TEMPORARY_MODIFIER_UNAVAILABLE, "modifiers", "O programa externo não dispõe de modificadores/duração genéricos.")
        val instructions = external.instructions.take(EffectPackageLimits.MAX_INSTRUCTIONS).mapIndexedNotNull { index, i ->
            val field = "instructions[$index]"
            val op = operations.firstOrNull { it.opcode.name == i.opcode }
            if (op == null) {
                issue(EffectDiagnosticCode.UNKNOWN_OPCODE, "$field.opcode", "Operação inexistente: ${i.opcode.take(80)}.", "${context.name}.${i.opcode}")
                return@mapIndexedNotNull null
            }
            if (context !in op.contexts) issue(EffectDiagnosticCode.CONTEXT_NOT_ALLOWED, "$field.opcode", "${i.opcode} não está disponível em ${context.name}.", op.id(context))
            val selectorKind = SelectorKind.entries.firstOrNull { it.name == i.selector.kind }
            val type = i.selector.type?.let { raw -> EnergyType.entries.firstOrNull { it.name == raw } }
            val target = i.targetType?.let { raw -> EnergyType.entries.firstOrNull { it.name == raw } }
            val destination = EffectDestination.entries.firstOrNull { it.name == i.destination }
            if (selectorKind == null || selectorKind !in op.selectors || i.selector.type != null && type == null ||
                i.selector.type != null && i.selector.maxHp != null)
                issue(EffectDiagnosticCode.INCOMPATIBLE_SELECTOR, "$field.selector", "Seletor desconhecido, incompatível ou combina tipo e PV.")
            if (i.amount !in op.amounts || i.amount % op.amountMultiple != 0 || destination !in op.destinations || i.optional !in op.optional ||
                (i.targetType != null && target == null) || (i.targetType != null) != op.typedTargetRequired || i.sameTarget != op.typedTargetRequired)
                issue(EffectDiagnosticCode.INVALID_PARAMETER, field, "Quantidade, destino, opcionalidade ou alvo não permitido para ${i.opcode}.")
            if (selectorKind == null || destination == null) return@mapIndexedNotNull null
            val selector = CardSelector(selectorKind, type, i.selector.maxHp)
            if (!selector.valid() || i.destination == "BENCH" && selectorKind != SelectorKind.BASIC_POKEMON)
                issue(EffectDiagnosticCode.INCOMPATIBLE_SELECTOR, "$field.selector", "Tipo/PV/destino incompatíveis com o seletor.")
            val instruction = EffectInstruction(op.opcode, i.amount, selector, destination, i.optional, target, i.sameTarget)
            // Authority remains the actual IR validator, including parameter relationships.
            if (!EffectProgram(listOf(instruction)).valid())
                issue(EffectDiagnosticCode.INVALID_PARAMETER, field, "Parâmetros recusados pelo validador nativo de EffectProgram.")
            instruction
        }
        if (external.cost.amount > 0 && instructions.any { it.opcode !in setOf(EffectOpcode.DRAW, EffectOpcode.DRAW_TO, EffectOpcode.SEARCH) })
            issue(EffectDiagnosticCode.UNSUPPORTED_COMBINATION, "cost", "Custo de descarte só combina com compra ou busca.")
        val program = EffectProgram(instructions, external.cost.amount, requirements.toSet(), external.oncePerTurn, AutomaticRules.normalized(source), external.irVersion)
        val nativeValid = when (context) {
            EffectContext.TRAINER -> program.trainerValid()
            EffectContext.ABILITY -> program.abilityValid()
            EffectContext.ATTACK -> program.attackValid()
        }
        if (!nativeValid && issues.isEmpty()) issue(EffectDiagnosticCode.UNSUPPORTED_COMBINATION, "instructions", "Programa recusado pelo validador contextual nativo.")
        return (program.takeIf { issues.isEmpty() && nativeValid }) to issues
    }
}
