package br.com.solotrainer.domain

import kotlin.random.Random

/** Rejection sampling through D6 rolls avoids bias when a tie has more than six choices. */
class D6(private val random: Random = Random.Default) {
    fun roll(): Int = random.nextInt(1, 7)
    fun select(size: Int): Pair<Int, List<Int>> {
        require(size > 0)
        if (size == 1) return 0 to emptyList()
        val rolls = mutableListOf<Int>()
        var range = 6L
        var digits = 1
        while (range < size) { range *= 6; digits++ }
        while (true) {
            var number = 0L
            repeat(digits) { val die = roll(); rolls += die; number = number * 6 + die - 1 }
            val accepted = range - range % size
            if (number < accepted) return (number % size).toInt() to rolls.toList()
        }
    }
}

class OfflinePolicy(private val dice: D6 = D6()) : BotDecisionPolicy {
    override fun choose(view: BotView, legalActions: List<LegalAction>, difficulty: Difficulty): DecisionExplanation {
        require((view.demonstrated || view.ruleset == CardCatalog.REAL_RULESET) && legalActions.isNotEmpty()) { "Informe os dados pendentes antes de solicitar a decisão." }
        fun score(action: LegalAction): Int = when (val move = action.action) {
            is GameAction.Promote -> 1000
            is GameAction.Attack -> {
                val card = CardCatalog.find(view.botPublic.active!!.cardId)!!
                val attack = (CardCatalog.attacks(card) + view.botPublic.active.tool?.let(CardCatalog::find)?.attacks.orEmpty()).first { it.id == move.attackId }
                val target = if (move.targetId != null) (listOfNotNull(view.humanPublic.active) + view.humanPublic.bench).firstOrNull { it.instanceId == move.targetId } else view.humanPublic.active
                val damage = target?.let { RulesSupport.damage(attack, card, CardCatalog.find(it.cardId)!!) } ?: attack.damage
                val ko = target != null && target.damage + damage >= CardCatalog.find(target.cardId)!!.hp!!
                val selfKo = view.botPublic.active.damage + attack.recoil >= card.hp!!
                val immune = target != view.humanPublic.active && target?.let { CardCatalog.find(it.cardId)?.tera } == true
                val noMoon = attack.effect == "cosmic" && view.botPublic.bench.none { CardCatalog.find(it.cardId)?.identityName == "Lunatone" }
                val losesLast = selfKo && view.botPublic.bench.isEmpty() && (!ko || view.humanPublic.bench.isNotEmpty()) && !(ko && view.botPublic.prizesRemaining <= (target?.let { CardCatalog.find(it.cardId)?.prizeValue } ?: 1))
                if (difficulty == Difficulty.COMPETITIVE && (immune || noMoon || losesLast || selfKo && !ko)) -5 else
                    when (difficulty) { Difficulty.APPRENTICE -> 70; Difficulty.INTERMEDIATE -> 90; Difficulty.COMPETITIVE -> if (ko) 230 else 90 + damage / 10 }
            }
            is GameAction.AttachEnergy -> {
                val target = (listOfNotNull(view.botPublic.active) + view.botPublic.bench).first { it.instanceId == move.pokemonId }
                val targetCard = CardCatalog.find(target.cardId)!!
                val energy = view.botPrivateHand.getOrNull(move.handInstanceId.toIntOrNull() ?: -1)?.let(CardCatalog::find)?.energyType
                val needs = CardCatalog.attacks(targetCard).any { attack ->
                    !RulesSupport.pays(target.energies, attack.cost) &&
                        (attack.cost.any { it == EnergyType.COLORLESS || it == energy } || view.demonstrated)
                }
                if (target == view.botPublic.active && needs) 100 else if (needs && difficulty != Difficulty.APPRENTICE) 80 else 30
            }
            is GameAction.PlayBasic -> if (view.botPublic.bench.isEmpty()) 110 else if (difficulty == Difficulty.APPRENTICE) 60 else 75
            is GameAction.Evolve -> if (difficulty == Difficulty.APPRENTICE) 85 else 105
            is GameAction.PlayTrainer -> when (CardCatalog.find(move.cardId)?.trainerEffect) {
                TrainerEffect.DRAW_3 -> 95
                TrainerEffect.HEAL_30 -> 85
                TrainerEffect.SWITCH -> if (view.botPublic.active!!.conditions.isNotEmpty()) 115 else 15
                null -> when (CardCatalog.find(move.cardId)?.effect) {
                    "gust", "catcher" -> 60
                    "power" -> if (view.botPublic.active?.let { CardCatalog.find(it.cardId)?.type } == EnergyType.FIGHTING) 115 else 5
                    "lillie", "iris", "iono", "stamp" -> if (view.botPrivateHand.size < 4) 110 else 50
                    "ultra", "gong", "poffin", "arven", "box", "vessel", "candy" -> 100
                    "gravity" -> if (view.humanPublic.active?.let { CardCatalog.find(it.cardId)?.stage } == 2) 105 else 10
                    "turo" -> if (view.botPublic.bench.isEmpty()) -20 else if (view.botPublic.active?.damage ?: 0 > 100) 120 else 5
                    "surfer", "switch" -> if (view.botPublic.active!!.conditions.isNotEmpty()) 115 else 30
                    else -> 80
                }
            }
            is GameAction.Retreat -> {
                val reserve = view.botPublic.bench.first { it.instanceId == move.pokemonId }
                val active = view.botPublic.active!!
                val opponentDamage = view.humanPublic.active?.let { CardCatalog.find(it.cardId)?.let(CardCatalog::attacks)?.maxOfOrNull { a -> a.damage } } ?: 0
                if (difficulty == Difficulty.COMPETITIVE && active.damage + opponentDamage >= CardCatalog.find(active.cardId)!!.hp!! &&
                    CardCatalog.attacks(CardCatalog.find(reserve.cardId)!!).any { RulesSupport.pays(reserve.energies, it.cost) }) 150 else 10
            }
            GameAction.EndTurn -> 0
            is GameAction.UseAbility -> 108
            is GameAction.ResolveEffect -> if (move.option == "finish") -10 else when (view.effectKind) {
                "discard" -> when (CardCatalog.find(move.cardId!!)?.category) { CardCategory.ENERGY -> 35; CardCategory.TRAINER -> 40; else -> 10 }
                "counters" -> view.humanPublic.bench.firstOrNull { it.instanceId == move.targetId }?.let { 100 + it.damage - (CardCatalog.find(it.cardId)?.hp ?: 0) } ?: 0
                "gust" -> view.humanPublic.bench.firstOrNull { it.instanceId == move.targetId }?.let { 300 - (CardCatalog.find(it.cardId)?.hp ?: 0) + it.damage } ?: 0
                else -> 80 + (move.cardId?.let(CardCatalog::find)?.let { if (it.category == CardCategory.POKEMON) it.hp ?: 0 else 30 } ?: 0)
            }
            else -> -1
        }
        val best = legalActions.maxOf(::score)
        val tied = legalActions.filter { score(it) == best }
        val (index, rolls) = dice.select(tied.size)
        val chosen = tied[index]
        return DecisionExplanation(chosen.id,
            "${difficultyLabel(difficulty)}: ${chosen.instruction} Escolha entre as ações legais disponíveis." +
                if (rolls.isEmpty()) "" else " Desempate D6: ${rolls.joinToString()}.", rolls)
    }
    private fun difficultyLabel(difficulty: Difficulty): String = when (difficulty) {
        Difficulty.APPRENTICE -> "Aprendiz"; Difficulty.INTERMEDIATE -> "Intermediário"; Difficulty.COMPETITIVE -> "Competitivo"
    }
}
