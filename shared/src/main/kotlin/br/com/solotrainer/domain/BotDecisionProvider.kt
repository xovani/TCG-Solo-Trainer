package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

/** Per-deck preferences, never a change to legal actions or information access. */
@Serializable
data class BotStrategyConfig(
    val primaryAttackerName: String? = null,
    val preserveResources: Boolean = true,
    val riskAversion: Int = 100,
    val deckPlan: String? = null,
) {
    init { require(riskAversion in 0..200) }
    companion object {
        fun forDeck(deck: Deck): BotStrategyConfig = BotStrategyConfig(deck.entries.map { it.card }
            .filter { it.validated && it.category == CardCategory.POKEMON }
            .maxByOrNull { it.attacks.maxOfOrNull { a -> a.damage } ?: 0 }?.identityName, deckPlan=StrategicDeckPlan.identify(deck.entries.map { it.card }))
    }
}

/** Typed BOT-only history. Human free-text events and hidden zones cannot enter it. */
@Serializable
data class BotDecisionRecord(val turn: Int, val kind: String, val cardId: CardId? = null, val targetId: String? = null) {
    companion object {
        fun from(turn: Int, action: GameAction): BotDecisionRecord = when (action) {
            is GameAction.Attack -> BotDecisionRecord(turn, "attack", targetId = action.targetId)
            is GameAction.Retreat -> BotDecisionRecord(turn, "retreat", targetId = action.pokemonId)
            is GameAction.PlayTrainer -> BotDecisionRecord(turn, "trainer", action.cardId, action.targetId)
            is GameAction.AttachEnergy -> BotDecisionRecord(turn, "energy", targetId = action.pokemonId)
            is GameAction.PlayBasic -> BotDecisionRecord(turn, "basic")
            is GameAction.Evolve -> BotDecisionRecord(turn, "evolve", action.cardId, action.pokemonId)
            is GameAction.UseAbility -> BotDecisionRecord(turn, "ability", targetId = action.pokemonId)
            GameAction.UseStadium -> BotDecisionRecord(turn, "stadium")
            is GameAction.ResolveEffect -> BotDecisionRecord(turn, "effect", action.cardId, action.targetId)
            is GameAction.Promote -> BotDecisionRecord(turn, "promote", targetId = action.pokemonId)
            else -> BotDecisionRecord(turn, "other")
        }
    }
}

data class BotSearchBudget(val maxNodes: Int = 240, val maxMillis: Long = 100, val beamWidth: Int = 4) {
    init { require(maxNodes in 1..2048 && maxMillis in 1..500 && beamWidth in 1..8) }
}

data class BotDecisionRequest(
    val view: BotView,
    val legalActions: List<LegalAction>,
    val difficulty: Difficulty,
    val history: List<BotDecisionRecord> = emptyList(),
    val strategy: BotStrategyConfig = BotStrategyConfig(),
    val budget: BotSearchBudget = BotSearchBudget(),
    val policyVersion: Int = 1,
)

sealed interface BotDecisionResult {
    data class Selected(val explanation: DecisionExplanation) : BotDecisionResult
    data class Unavailable(val reason: String) : BotDecisionResult
}

/** Future providers share this contract; every result must still be checked by the caller's rules engine. */
fun interface BotDecisionProvider {
    suspend fun decide(request: BotDecisionRequest): BotDecisionResult
}
