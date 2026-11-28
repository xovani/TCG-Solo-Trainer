package br.com.solotrainer.domain

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** System-owned hidden zones. NEVER pass this object, its seed or its order to a decision provider. */
@Serializable
data class VirtualBotZones(
    val deck: List<CardId>, val prizes: List<CardId>, val seed: Long,
    val shuffles: Int = 0, val algorithm: Int = 1, val mulligans: Int = 0,
)

object VirtualBot {
    fun shuffled(z: VirtualBotZones, cards: List<CardId>): VirtualBotZones {
        require(z.algorithm == 1) { "Versão de embaralhamento não suportada." }
        return z.copy(deck = cards.shuffled(Random(z.seed + z.shuffles.toLong())), shuffles = z.shuffles + 1)
    }
    fun remove(cards: List<CardId>, id: CardId): List<CardId> {
        val index = cards.indexOfFirst { catalogKey(it) == catalogKey(id) }
        require(index >= 0) { "Carta ausente da zona virtual; operação rejeitada." }
        return cards.toMutableList().also { it.removeAt(index) }
    }
    fun draw(s: GameState, id: CardId?): GameState {
        val z = s.virtualBot ?: return s
        require(id != null && z.deck.firstOrNull() == id) { "A compra deve usar o topo virtual." }
        return s.copy(virtualBot = z.copy(deck = z.deck.drop(1)))
    }
    fun prize(s: GameState, id: CardId?): GameState {
        val z = s.virtualBot ?: return s
        require(id != null && z.prizes.firstOrNull() == id) { "O Prêmio deve usar a posição virtual pendente." }
        return s.copy(virtualBot = z.copy(prizes = z.prizes.drop(1)))
    }
    fun returnHand(s: GameState, bottom: Boolean): GameState {
        val z = s.virtualBot ?: return s
        val mixed = shuffled(z, if (bottom) s.botPrivateHand else z.deck + s.botPrivateHand)
        return s.copy(virtualBot = if (bottom) mixed.copy(deck = z.deck + mixed.deck) else mixed)
    }
    fun deckChoice(s: GameState, step: EffectStep, a: GameAction.ResolveEffect): GameState {
        var z = s.virtualBot ?: return s
        if (step.player != PlayerId.BOT) return s
        val selected = a.cardId
        when (step.kind) {
            "search", "evolve-deck" -> {
                if (selected != null) z = z.copy(deck = remove(z.deck, selected))
                if (a.option == "finish" || step.count == 1) z = shuffled(z, z.deck)
            }
            "pick-top" -> {
                if (selected != null) z = z.copy(deck = remove(z.deck, selected))
                if (step.sourceId == "recon") {
                    var rest = step.chosen
                    if (selected != null) rest = remove(rest, selected)
                    var deck = z.deck
                    rest.forEach { deck = remove(deck, it) }
                    z = z.copy(deck = deck + rest)
                } else z = shuffled(z, z.deck)
            }
            "recover" -> if (step.destination == "deck" && selected != null) z = shuffled(z, z.deck + selected)
        }
        return s.copy(virtualBot = z)
    }
    /** Fail closed if a transition loses, duplicates or miscounts a physical copy. */
    fun validate(s: GameState) {
        val z = s.virtualBot ?: return
        require(z.algorithm == 1 && s.realRules && s.physicalBot == null)
        require((s.botDeckEntries + s.humanDeckEntries).all { RulesCoverage.implemented(it.card) }) { "Há efeitos sem implementação nesta versão do motor." }
        require(z.deck.size == s.bot.knownDeckCount && z.prizes.size == s.bot.prizesRemaining) { "Contagens virtuais inconsistentes." }
        val actual = z.deck + z.prizes + s.botPrivateHand + RulesSupport.knownCards(s.bot) +
            listOfNotNull(s.stadium?.takeIf { it.owner == PlayerId.BOT }?.cardId, s.stadium?.takeIf { it.owner == PlayerId.BOT }?.otherHalf)
        val expected = s.botDeckEntries.flatMap { e -> List(e.quantity) { e.card.id } }
        require(actual.groupingBy(::catalogKey).eachCount() == expected.groupingBy(::catalogKey).eachCount()) { "Conservação das 60 cartas do BOT violada." }
    }
}

/** Preparation is independent of difficulty and never examines the human hand. */
object VirtualSessionSetup {
    val checklist = listOf(
        "Organizei as 60 cartas físicas do BOT por identidade para retirá-las quando o app mandar.",
        "Preparei meu deck físico: sete cartas, mulligans e seis Prêmios; não revelei minha mão.",
        "Coloquei os Pokémon iniciais do BOT indicados pelo aplicativo na mesa.",
        "Resolvi o sorteio e confirmei o jogador inicial. Os Prêmios do BOT serão virtuais.",
    )
    data class Opening(val zones: VirtualBotZones, val hand: List<CardId>, val active: CardId, val bench: List<CardId>, val knowledge: SessionEffectKnowledge? = null)
    fun opening(deck: Deck, seed: Long, knowledge: SessionEffectKnowledge? = null): Opening {
        require(knowledge == null || knowledge.usable)
        val catalog = knowledge?.lookup ?: LiveCardLookup
        require(!deck.demonstration && catalog.supports(deck)) { "Deck exige identidades e efeitos implementados." }
        val cards = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        var z = VirtualBotZones(cards, emptyList(), seed)
        var hand: List<CardId>
        do {
            z = VirtualBot.shuffled(z, cards)
            hand = z.deck.take(7)
            if (hand.none { catalog.find(it)?.basic == true }) z = z.copy(mulligans = z.mulligans + 1)
            require(z.mulligans < 10000) { "Limite de preparação atingido." }
        } while (hand.none { catalog.find(it)?.basic == true })
        val basics = hand.filter { catalog.find(it)?.basic == true }
        val active = basics.maxBy { id ->
            val c = catalog.find(id)!!
            // Prefer a low-cost opening attacker, preserving valuable multi-Prize Pokémon.
            (if (c.prizeValue == 1) 1000 else 0) + (c.hp ?: 0) - (c.retreatCost ?: 0) * 20
        }
        val bench = VirtualBot.remove(basics, active).take(5)
        hand = VirtualBot.remove(hand, active)
        bench.forEach { hand = VirtualBot.remove(hand, it) }
        z = z.copy(deck = z.deck.drop(13), prizes = z.deck.drop(7).take(6))
        return Opening(z, hand, active, bench, knowledge)
    }
    fun create(id: String, human: Deck, bot: Deck, difficulty: Difficulty, first: PlayerId,
        humanActive: CardId, humanBench: List<CardId>, opening: Opening, checked: Set<Int>, now: Long,
        humanMulligans: Int = 0, humanExtraDraws: Int = 0, knowledge: SessionEffectKnowledge? = opening.knowledge): TrainingSession {
        require(checked == checklist.indices.toSet()) { "Confirme a preparação virtual e física." }
        require(humanMulligans in 0..47 && humanExtraDraws in 0..(opening.zones.mulligans - humanMulligans).coerceAtLeast(0)) { "Compensação de mulligans inválida." }
        require(opening.copy(knowledge = null) == opening(bot, opening.zones.seed, knowledge).copy(knowledge = null)) { "Preparação virtual alterada ou deck diferente." }
        val extra = (humanMulligans - opening.zones.mulligans).coerceAtLeast(0)
        require(extra <= opening.zones.deck.size)
        val hand = opening.hand + opening.zones.deck.take(extra)
        val session = SessionSetup.create(id, human, bot, difficulty, first, humanActive, opening.active,
            hand, SessionSetup.checklist.indices.toSet(), now, humanExtraDraws, extra, humanBench, opening.bench, knowledge)
        val event = GameEvent("$id-virtual", 1, now, InformationOrigin.ENGINE_VERIFIED,
            "BOT virtual preparado: ${opening.zones.mulligans} mulligan(s); $extra compra(s) de compensação do BOT. Baralho e seis Prêmios virtuais; nenhuma identidade oculta do jogador registrada.", actor=PlayerId.BOT)
        val state = session.state.copy(virtualBot = opening.zones.copy(deck = opening.zones.deck.drop(extra)),
            events = listOf(event))
        VirtualBot.validate(state)
        return session.copy(state = state)
    }
}
