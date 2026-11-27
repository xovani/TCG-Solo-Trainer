package br.com.solotrainer.domain

import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class TrainingMode(val label: String) { AUTONOMOUS("BOT Autônomo"), VIRTUAL("BOT Virtual"), SOLO_GUIDED("Solo Guiado") }

@Serializable
enum class CoinFace(val label: String) { HEADS("Cara"), TAILS("Coroa") }

class VirtualCoin(private val random: Random = Random.Default) {
    fun flip(): CoinFace = if (random.nextBoolean()) CoinFace.HEADS else CoinFace.TAILS
}

@Serializable
data class SoloGuidedTurn(val declined: Set<String> = emptySet())

/** House strategy for two physical decks. Eligibility is explicitly supplied by the human,
 * never inferred as certified card legality. No physical cards are moved here. */
class SoloGuidedPolicy(private val dice: D6 = D6(), private val coin: VirtualCoin = VirtualCoin()) {
    fun choose(options: List<PhysicalProposal>, obvious: Set<String>, level: Difficulty,
        activeId: String?, declined: Set<String>): Pair<PhysicalProposal, Set<String>> {
        require(options.isNotEmpty()) { "Não há opções conferidas para decidir." }
        require(options.map { it.id }.distinct().size == options.size)
        require(obvious.all { id -> options.any { it.id == id } })
        val rejected = declined.toMutableSet()
        val audit = mutableListOf<String>()
        val allRolls = mutableListOf<Int>()
        val remaining = options.filter { it.move != PhysicalMove.END && key(it) !in rejected }.toMutableList()
        fun select(size: Int): Int {
            val (index, rolls) = dice.select(size)
            allRolls += rolls
            if (rolls.isNotEmpty()) audit += "D6: ${rolls.joinToString()}; alternativa ${index + 1}/$size."
            return index
        }
        fun priority(p: PhysicalProposal) = when (p.move) {
            PhysicalMove.PROMOTE -> 1000
            PhysicalMove.BASIC, PhysicalMove.EVOLVE -> 800
            PhysicalMove.ENERGY -> if (p.targetId == activeId) 750 else 700
            PhysicalMove.TRAINER, PhysicalMove.ABILITY -> 600
            PhysicalMove.RETREAT -> 500
            PhysicalMove.ATTACK -> 100
            PhysicalMove.END -> 0
        }
        while (remaining.isNotEmpty()) {
            val highestPriority = remaining.maxOf(::priority)
            var best = remaining.filter { priority(it) == highestPriority }
            val direct = best.filter { it.id in obvious || it.move in setOf(PhysicalMove.PROMOTE, PhysicalMove.ENERGY) }
            if (direct.isNotEmpty()) {
                best = direct
                if (level != Difficulty.APPRENTICE) {
                    val bestScore = best.maxOf { it.score }
                    best = best.filter { it.score == bestScore }
                }
            }
            // First choose a card, then a target: many targets must not make one card more likely.
            val groups = best.groupBy(::key).values.toList()
            val group = groups[select(groups.size)]
            val selected = group[select(group.size)]
            val clear = selected.id in obvious || selected.move in setOf(PhysicalMove.PROMOTE, PhysicalMove.ENERGY)
            if (!clear) {
                val face = coin.flip()
                val label = selected.cardId?.let { "${it.setCode} ${it.number}" } ?: when (selected.move) {
                    PhysicalMove.RETREAT -> "Recuo"; PhysicalMove.ATTACK -> "Ataque"; else -> "Opção selecionada"
                }
                audit += "$label: ${face.label} = ${if (face == CoinFace.HEADS) "executar" else "guardar/passar nesta vez"}."
                if (face == CoinFace.TAILS) {
                    rejected += key(selected)
                    remaining.removeAll { key(it) == key(selected) }
                    continue
                }
            }
            val reason = if (clear) "Opção conferida como útil e possível; sem moeda." +
                (if (selected.move == PhysicalMove.ENERGY) " Energia necessária prioriza o Ativo, depois o Banco." else "")
                else "Decisão opcional: Cara = executar; Coroa = guardar/passar."
            return selected.copy(reason = "$reason ${selected.reason} ${audit.joinToString(" ")}".trim(), rolls = allRolls.toList()) to rejected
        }
        val end = options.firstOrNull { it.move == PhysicalMove.END }
            ?: error("Encerramento não disponível entre as opções conferidas.")
        return end.copy(reason = "Nenhuma outra opção conferida permaneceu disponível. ${audit.joinToString(" ")}".trim(), rolls = allRolls.toList()) to rejected
    }

    companion object {
        fun key(p: PhysicalProposal): String = when (p.move) {
            PhysicalMove.TRAINER, PhysicalMove.BASIC, PhysicalMove.EVOLVE, PhysicalMove.ENERGY -> "${p.move}:${p.cardId?.let(::catalogKey)}"
            PhysicalMove.ATTACK -> "ATTACK:${p.targetId ?: p.cardId?.let(::catalogKey)}"
            PhysicalMove.RETREAT -> "RETREAT"
            else -> p.id
        }
    }
}

object SoloGuidedTraining {
    const val RULESET = "solo-guided-v1"
    val checklist = listOf(
        "Embaralhei os dois decks físicos cadastrados, com 60 cartas cada.",
        "Comprei sete cartas por lado e resolvi mulligans e compensações fisicamente.",
        "Informei os Ativos, o Banco e a mão restante do BOT; minha mão continua privada.",
        "Separei seis Prêmios físicos por lado, sem olhar ou informar suas identidades.",
        "Resolvi o sorteio inicial e confirmei quem começa.",
    )
    fun ready(deck: Deck, identities: Map<String, CardIdentity>) = PhysicalTraining.ready(deck, identities) &&
        DeckValidator.validate(deck, identities).errors.isEmpty()

    fun create(id: String, human: Deck, bot: Deck, identities: Map<String, CardIdentity>, level: Difficulty,
        first: PlayerId, humanActive: CardId, botActive: CardId, botHand: List<CardId>, checked: Set<Int>, now: Long,
        humanMulligans: Int, botMulligans: Int, humanExtra: Int, botExtra: Int,
        humanBench: List<CardId>, botBench: List<CardId>): TrainingSession {
        require(ready(human, identities) && ready(bot, identities)) { "Escolha dois decks identificados de 60 cartas. Efeitos serão conferidos fisicamente." }
        require(checked == checklist.indices.toSet()) { "Confirme o checklist Solo Guiado." }
        require(humanMulligans in 0..47 && botMulligans in 0..47)
        require(humanExtra in 0..(botMulligans - humanMulligans).coerceAtLeast(0) &&
            botExtra in 0..(humanMulligans - botMulligans).coerceAtLeast(0)) { "Compras extras excedem a compensação de mulligans." }
        val base = PhysicalTraining.create(id, human, bot, identities, level, first, humanActive, botActive, botHand,
            SessionSetup.checklist.indices.toSet(), now, humanExtra, botExtra, humanBench, botBench)
        return base.copy(state = base.state.copy(ruleset = RULESET, physicalBot = PhysicalBotState(soloGuided = SoloGuidedTurn()),
            events = base.state.events.map { it.copy(description = "Solo Guiado iniciado com dois decks físicos cadastrados. Decisões claras por prioridades; opções incertas por moeda e alvos por D6. Custos e efeitos conferidos nas cartas. Mão e Prêmios humanos não revelados.") }))
    }

    fun candidates(state: GameState, identities: Map<String, CardIdentity>, level: Difficulty): List<PhysicalProposal> {
        require(state.ruleset == RULESET && state.physicalBot?.soloGuided != null && state.result == null)
        if (state.physicalBot.proposal != null) return emptyList()
        return PhysicalBotPolicy().candidates(PhysicalBotView.project(state, identities), level)
            .filter { SoloGuidedPolicy.key(it) !in state.physicalBot.soloGuided.declined }
    }

    fun propose(state: GameState, identities: Map<String, CardIdentity>, level: Difficulty,
        approved: Set<String>, obvious: Set<String>, policy: SoloGuidedPolicy): GameState {
        val candidates = candidates(state, identities, level)
        require(candidates.isNotEmpty()) { "Conclua a compra ou resolução pendente antes de decidir." }
        require(approved.all { id -> candidates.any { it.id == id } } && obvious.all { it in approved }) { "As opções mudaram. Confira novamente." }
        val options = candidates.filter { it.id in approved || it.move == PhysicalMove.END }
        require(options.isNotEmpty()) { "Confira uma opção de promoção antes de decidir." }
        val (proposal, declined) = policy.choose(options, obvious, level, state.bot.active?.instanceId, state.physicalBot!!.soloGuided!!.declined)
        return state.copy(physicalBot = state.physicalBot.copy(proposal = proposal, soloGuided = SoloGuidedTurn(declined)))
    }
}
