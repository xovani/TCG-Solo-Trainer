package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

/** Printed identifiers remain textual, including leading zeros. */
@Serializable
data class CardId(val setCode: String, val number: String) {
    init { require(setCode.isNotBlank() && number.isNotBlank()) }
}

@Serializable
enum class CardCategory { POKEMON, TRAINER, ENERGY, UNKNOWN }
@Serializable
enum class Difficulty { APPRENTICE, INTERMEDIATE, COMPETITIVE }
@Serializable
enum class BotMode { OFFLINE, AI }
@Serializable
enum class PlayerId { HUMAN, BOT }
@Serializable
enum class SpecialCondition { ASLEEP, BURNED, CONFUSED, PARALYZED, POISONED }
@Serializable
enum class InformationOrigin { USER_REPORTED, ENGINE_VERIFIED, UNKNOWN }

@Serializable
enum class EnergyType { GRASS, FIRE, WATER, LIGHTNING, PSYCHIC, FIGHTING, DARKNESS, METAL, FAIRY, COLORLESS, DRAGON }
@Serializable
enum class TrainerEffect { HEAL_30, SWITCH, DRAW_3 }
@Serializable
data class AttackDefinition(
    val id: String, val name: String, val cost: List<EnergyType>, val damage: Int,
    val recoil: Int = 0, val switchSelf: Boolean = false,
    val effect: String? = null,
    val program: EffectProgram? = null,
)

/** Null metadata means unresolved identity, never an inferred card effect. */
@Serializable
data class CardDefinition(
    val id: CardId,
    val originalName: String,
    val category: CardCategory = CardCategory.UNKNOWN,
    val copyLimit: Int? = null,
    val prizeValue: Int? = null,
    val validated: Boolean = false,
    val basic: Boolean = false,
    val hp: Int? = null,
    val attackCost: Int? = null,
    val attackDamage: Int? = null,
    val retreatCost: Int? = null,
    val identityName: String = originalName,
    val type: EnergyType? = null,
    val energyType: EnergyType? = null,
    val evolvesFrom: String? = null,
    val attacks: List<AttackDefinition> = emptyList(),
    val weakness: EnergyType? = null,
    val weaknessMultiplier: Int = 2,
    val trainerEffect: TrainerEffect? = null,
    val supporter: Boolean = false,
    val source: String? = null,
    val resistance: EnergyType? = null,
    val resistanceAmount: Int = 30,
    val effect: String? = null,
    val ability: String? = null,
    val stage: Int = if (basic) 0 else if (evolvesFrom != null) 1 else -1,
    val trainerKind: String? = null,
    val aceSpec: Boolean = false,
    val tera: Boolean = false,
    val automaticRule: AutomaticRuleMetadata? = null,
    val abilityProgram: EffectProgram? = null,
    val additionalRule: AdditionalCardRule? = null,
    val ancient: Boolean = false,
)
@Serializable
data class DeckEntry(val card: CardDefinition, val quantity: Int) {
    init { require(quantity in 1..60) }
}
@Serializable
data class Deck(val id: String, val name: String, val entries: List<DeckEntry>, val demonstration: Boolean = false) {
    val total: Int get() = entries.sumOf { it.quantity }
}
@Serializable
data class AttachedEnergy(val instanceId: String, val cardId: CardId)
@Serializable
data class PokemonInPlay(
    val instanceId: String,
    val cardId: CardId,
    val enteredOnTurn: Int,
    val damage: Int = 0,
    val energies: List<AttachedEnergy> = emptyList(),
    val conditions: Set<SpecialCondition> = emptySet(),
    val evolutionStack: List<CardId> = emptyList(),
    val lastEvolvedOnTurn: Int? = null,
    val paralyzedOnTurn: Int? = null,
    val tool: CardId? = null,
    val blockedAttack: String? = null,
    val blockedAttackTurn: Int? = null,
    val retreatBlockedTurn: Int? = null,
    val basicProtectionTurn: Int? = null,
)
@Serializable
data class PlayerBoard(
    val active: PokemonInPlay? = null,
    val bench: List<PokemonInPlay> = emptyList(),
    val prizesRemaining: Int = 6,
    val knownDeckCount: Int? = null,
    val discard: List<CardId> = emptyList(),
    val lostZone: List<CardId> = emptyList(),
    /** Human public count only; BOT authoritative count is botPrivateHand.size. */
    val handCount: Int = 6,
)
@Serializable
data class TurnState(
    val number: Int = 1,
    val actor: PlayerId = PlayerId.HUMAN,
    val startingPlayer: PlayerId = PlayerId.HUMAN,
    val energyAttached: Boolean = false,
    val supporterPlayed: Boolean = false,
    val stadiumPlayed: Boolean = false,
    val retreated: Boolean = false,
    val drawPending: Boolean = true,
    val rocketSupporterPlayed: Boolean = false,
)
@Serializable
data class KnownInformation(val origin: InformationOrigin, val note: String)
@Serializable
data class GameEvent(
    val id: String,
    val turn: Int,
    val timestampMillis: Long,
    val origin: InformationOrigin,
    val description: String,
    val correctionReason: String? = null,
    val actor: PlayerId? = null,
)
@Serializable
data class GameResult(val winner: PlayerId?, val reason: String, val abandoned: Boolean = false)
@Serializable
data class GameState(
    val id: String,
    val human: PlayerBoard,
    val bot: PlayerBoard,
    val botPrivateHand: List<CardId>,
    val turn: TurnState,
    val events: List<GameEvent> = emptyList(),
    val knownInformation: List<KnownInformation> = emptyList(),
    val result: GameResult? = null,
    val botDeckEntries: List<DeckEntry> = emptyList(),
    val humanDeckEntries: List<DeckEntry> = emptyList(),
    val demonstrated: Boolean = false,
    val pendingPrizes: Int = 0,
    val pendingManualEffect: String? = null,
    val ruleset: String = if (demonstrated) "demo-v1" else "unsupported",
    val pendingEffectDraws: Int = 0,
    val pendingPrizeClaims: Map<PlayerId, Int> = emptyMap(),
    val betweenTurns: Boolean = false,
    val checkupPending: Boolean = false,
    val effects: List<EffectStep> = emptyList(),
    val usedAbilities: Set<String> = emptySet(),
    val lastKnockoutTurn: Map<PlayerId, Int> = emptyMap(),
    val powerBonus: Int = 0,
    val stadium: StadiumCard? = null,
    val humanHandCountKnown: Boolean = false,
    val physicalBot: PhysicalBotState? = null,
    val botDecisionHistory: List<BotDecisionRecord> = emptyList(),
    val virtualBot: VirtualBotZones? = null,
    val ironDefense: Map<PlayerId, List<Int>> = emptyMap(),
    val lastRocketKnockoutTurn: Map<PlayerId, Int> = emptyMap(),
    val effectKnowledge: SessionEffectKnowledge? = null,
    val itemLocks: Map<PlayerId, Int> = emptyMap(),
    val attackShields: Map<String, Int> = emptyMap(),
    val benchToActiveTurn: Map<String, Int> = emptyMap(),
    val prizeGains: Map<String, Int> = emptyMap(),
    val prizeClaimsDuringTurn: Map<PlayerId, Int> = emptyMap(),
    val publicItemPlays: List<PublicItemPlay> = emptyList(),
    /** Once-per-game Legacy Energy Prize reduction for each side. */
    val legacyPrizeUsed: Set<PlayerId> = emptySet(),
    /** Public presentation only, restored with the same state snapshot on undo. */
    val publicTrainerPlays: List<PublicItemPlay> = emptyList(),
    val attackReductions: Map<String,Int> = emptyMap(),
    val repeatAttackPokemon: String? = null,
)

@Serializable
data class StadiumCard(val cardId: CardId, val owner: PlayerId, val otherHalf: CardId? = null)

/** Typed continuation. Human card identities appear only when explicitly revealed by a card effect. */
@Serializable
data class EffectStep(
    val kind: String, val player: PlayerId, val count: Int = 1, val filter: String = "any",
    val destination: String = "hand", val optional: Boolean = false, val sourceId: String? = null,
    val chosen: List<CardId> = emptyList(), val amount: Int = 0, val targets: List<String> = emptyList(),
    val minimum: Int = 0,
    val candidatesReady: Boolean = false,
    val targetEnergyType: EnergyType? = null,
    val sameTarget: Boolean = false,
    val ordered: List<CardId> = emptyList(),
)

sealed interface GameAction {
    data object EndTurn : GameAction
    data class RecordDraw(val cardId: CardId?) : GameAction
    data class Promote(val pokemonId: String) : GameAction
    data class TakePrize(val revealedCard: CardId?) : GameAction
    data class ReportPlayBasic(val revealedCard: CardId) : GameAction
    data class ReportAttachEnergy(val pokemonId: String) : GameAction
    data class ReportEnergy(val pokemonId: String, val cardId: CardId) : GameAction
    data class Retreat(val pokemonId: String, val energyIds: List<String> = emptyList()) : GameAction
    data class Evolve(val pokemonId: String, val cardId: CardId, val handIndex: Int? = null) : GameAction
    data class PlayTrainer(val cardId: CardId, val targetId: String? = null, val handIndex: Int? = null) : GameAction
    data class ResolveCheckup(val heads: Map<String, Boolean>) : GameAction
    data class SetCondition(val player: PlayerId, val condition: SpecialCondition?, val reason: String) : GameAction
    data class AttachEnergy(val handInstanceId: String, val pokemonId: String) : GameAction
    data class PlayBasic(val handInstanceId: String) : GameAction
    data class Attack(val pokemonId: String, val attackId: String, val switchTo: String? = null, val confusionHeads: Boolean? = null, val targetId: String? = null, val programChoice: Boolean = false) : GameAction
    data class UseAbility(val pokemonId: String) : GameAction
    data object UseStadium : GameAction
    data class ResolveEffect(val cardId: CardId? = null, val targetId: String? = null, val option: String = "pick") : GameAction
    data class RecordPeek(val cardId: CardId) : GameAction
    data class ReportSearch(val cardId: CardId? = null, val complete: Boolean = false) : GameAction
    data class ReportHumanHandCount(val count: Int) : GameAction
}
data class LegalAction(val id: String, val action: GameAction, val instruction: String)
@Serializable
data class DecisionExplanation(val actionId: String, val reason: String, val diceRolls: List<Int> = emptyList(),
    val score: Int? = null, val searchedNodes: Int = 0, val projectedOwnTurns: Int = 0, val budgetLimited: Boolean = false)

/** Deliberately excludes event free text, unknown zones and the human private hand. */
@Serializable
data class BotView(
    val humanPublic: PlayerBoard,
    val botPublic: PlayerBoard,
    val botPrivateHand: List<CardId>,
    val turn: TurnState,
    val demonstrated: Boolean = false,
    val ruleset: String = if (demonstrated) "demo-v1" else "unsupported",
    val effectKind: String? = null,
    val stadium: StadiumCard? = null,
    val powerBonus: Int = 0,
    val usedAbilities: Set<String> = emptySet(),
    val lastKnockoutTurn: Map<PlayerId, Int> = emptyMap(),
    val ironDefense: Map<PlayerId, List<Int>> = emptyMap(),
    val lastRocketKnockoutTurn: Map<PlayerId, Int> = emptyMap(),
    val effectAmount: Int = 0,
    val effectSourceId: String? = null,
    val effectKnowledge: SessionEffectKnowledge? = null,
    val itemLocks: Map<PlayerId, Int> = emptyMap(),
    val attackShields: Map<String, Int> = emptyMap(),
    val benchToActiveTurn: Map<String, Int> = emptyMap(),
    val prizeGains: Map<String, Int> = emptyMap(),
    val attackReductions: Map<String,Int> = emptyMap(),
    val repeatAttackPokemon: String? = null,
    val tacticalEffects: List<EffectStep>? = null,
    val pendingPrizeClaims: Map<PlayerId,Int> = emptyMap(),
    val legacyPrizeUsed: Set<PlayerId> = emptySet(),
)
object BotViewProjector {
    fun project(state: GameState): BotView = BotView(
        state.human, state.bot.copy(handCount = state.botPrivateHand.size), state.botPrivateHand.toList(), state.turn.copy(actor = state.actingPlayer), state.demonstrated, state.ruleset, state.effects.firstOrNull()?.kind,
        state.stadium, state.powerBonus, state.usedAbilities.toSet(), state.lastKnockoutTurn.toMap(), state.ironDefense.toMap(), state.lastRocketKnockoutTurn.toMap(),
        state.effects.firstOrNull()?.amount ?: 0, state.effects.firstOrNull()?.sourceId,
        state.effectKnowledge?.forBot(RulesSupport.knownCards(state.human) + RulesSupport.knownCards(state.bot) +
            state.botPrivateHand + listOfNotNull(state.stadium?.cardId, state.stadium?.otherHalf) +
            state.effects.firstOrNull()?.takeIf { it.kind in setOf("training-eri", "training-thieving", "nov-swatter", "nov-emma") }?.chosen.orEmpty()),
        state.itemLocks.toMap(), state.attackShields.toMap(), state.benchToActiveTurn.toMap(), state.prizeGains.toMap(), state.attackReductions.toMap(),state.repeatAttackPokemon,
        TacticalBotProjection.effects(state),state.pendingPrizeClaims.toMap(),state.legacyPrizeUsed.toSet(),
    )
}
interface BotDecisionPolicy {
    fun choose(view: BotView, legalActions: List<LegalAction>, difficulty: Difficulty): DecisionExplanation
}
sealed interface ApplyResult {
    data class Applied(val state: GameState, val events: List<GameEvent>) : ApplyResult
    data class Rejected(val reason: String) : ApplyResult
    data class PendingValidation(val reason: String) : ApplyResult
}
interface RulesEngine {
    fun legalActions(state: GameState, actor: PlayerId): List<LegalAction>
    fun apply(state: GameState, action: GameAction): ApplyResult
}
interface GameRepository {
    suspend fun save(state: GameState)
    suspend fun find(id: String): GameState?
}
