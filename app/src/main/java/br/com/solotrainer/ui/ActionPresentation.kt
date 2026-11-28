package br.com.solotrainer.ui

import androidx.compose.runtime.Composable
import br.com.solotrainer.domain.*

/** Display labels are independent of instructions, rule identifiers and execution. */
internal fun actionCard(state: GameState, action: GameAction): CardId? {
    fun pokemon(id: String) = PlayerId.entries.asSequence().flatMap { RulesSupport.inPlay(state.board(it)).asSequence() }
        .firstOrNull { it.instanceId == id }?.cardId
    return when (action) {
        is GameAction.ReportPlayBasic -> action.revealedCard
        is GameAction.ReportEnergy -> action.cardId
        is GameAction.Evolve -> action.cardId
        is GameAction.PlayTrainer -> action.cardId
        is GameAction.ResolveEffect -> action.cardId
        is GameAction.RecordDraw -> action.cardId
        is GameAction.RecordPeek -> action.cardId
        is GameAction.ReportSearch -> action.cardId
        is GameAction.TakePrize -> action.revealedCard
        is GameAction.Attack -> pokemon(action.pokemonId)
        is GameAction.UseAbility -> pokemon(action.pokemonId)
        is GameAction.Promote -> pokemon(action.pokemonId)
        is GameAction.Retreat -> pokemon(action.pokemonId)
        is GameAction.PlayBasic -> action.handInstanceId.toIntOrNull()?.let { state.botPrivateHand.getOrNull(it) }
        is GameAction.AttachEnergy -> action.handInstanceId.toIntOrNull()?.let { state.botPrivateHand.getOrNull(it) }
        GameAction.UseStadium -> state.stadium?.cardId
        else -> null
    }
}

internal fun shortActionLabel(state: GameState, action: GameAction, name: (CardId) -> String,
    localize: (String) -> String): String {
    val card = actionCard(state, action)
    val title = card?.let(name) ?: "carta"
    return when (action) {
        is GameAction.ReportPlayBasic -> "Jogar $title no Banco"
        is GameAction.PlayTrainer -> "Jogar $title"
        is GameAction.Evolve -> "Evoluir para $title"
        is GameAction.ReportEnergy, is GameAction.AttachEnergy -> "Ligar $title"
        is GameAction.ReportAttachEnergy -> "Ligar Energia"
        is GameAction.PlayBasic -> "Jogar $title no Banco"
        is GameAction.Attack -> {
            val attack = card?.let { RulesSupport.definition(state, it) }?.attacks?.find { it.id == action.attackId }
            "Atacar com $title" + (attack?.name?.let { " • ${localize(it)}" } ?: "")
        }
        is GameAction.UseAbility -> "Usar habilidade de $title"
        is GameAction.Promote -> "Promover $title"
        is GameAction.Retreat -> "Recuar para $title"
        is GameAction.ResolveEffect -> when (action.option) {
            "discard-fossil" -> "Descartar $title"
            "finish" -> "Concluir escolhas do efeito"
            "heads" -> "Informar Cara"
            "tails" -> "Informar Coroa"
            else -> if (card != null) "Escolher $title" else "Confirmar escolha do efeito"
        }
        is GameAction.RecordDraw -> if (card != null) "Informar compra: $title" else "Confirmar compra"
        is GameAction.TakePrize -> if (card != null) "Informar Prêmio: $title" else "Confirmar Prêmio"
        is GameAction.RecordPeek -> "Informar carta olhada: $title"
        is GameAction.ReportSearch -> if (action.complete) "Concluir opções da busca" else "Informar carta encontrada: $title"
        is GameAction.ResolveCheckup -> "Resolver Checape"
        is GameAction.SetCondition -> "Informar condição especial"
        is GameAction.ReportHumanHandCount -> "Informar quantidade da mão"
        GameAction.UseStadium -> "Usar $title"
        GameAction.EndTurn -> "Encerrar turno"
    }
}

internal fun pokemonTargetLabel(state: GameState, targetId: String, name: (CardId) -> String,
    alreadyNamed: String = "", includeSide: Boolean = true, layout: br.com.solotrainer.data.AndroidBenchLayout? = null): String? {
    PlayerId.entries.forEach { side ->
        val board = state.board(side)
        val pokemon = RulesSupport.inPlay(board).firstOrNull { it.instanceId == targetId } ?: return@forEach
        val title = name(pokemon.cardId)
        val position = effectiveBenchLayout(state,layout).position(state,side,targetId)
        return listOfNotNull(title.takeUnless { alreadyNamed.contains(it, ignoreCase = true) },
            side.label.takeIf { includeSide }, position).joinToString(" • ")
    }
    return null
}

internal fun actionChoiceLabel(state: GameState, action: GameAction, name: (CardId) -> String,
    localize: (String) -> String, layout: br.com.solotrainer.data.AndroidBenchLayout? = null): String {
    val label = shortActionLabel(state, action, name, localize)
    val target = when (action) {
        is GameAction.ReportEnergy -> action.pokemonId
        is GameAction.ReportAttachEnergy -> action.pokemonId
        is GameAction.AttachEnergy -> action.pokemonId
        is GameAction.Evolve -> action.pokemonId
        is GameAction.Promote -> action.pokemonId
        is GameAction.Retreat -> action.pokemonId
        is GameAction.Attack -> action.targetId ?: action.pokemonId
        is GameAction.UseAbility -> action.pokemonId
        is GameAction.PlayTrainer -> action.targetId
        is GameAction.ResolveEffect -> action.targetId
        else -> null
    }
    val energy = action is GameAction.ReportEnergy || action is GameAction.ReportAttachEnergy || action is GameAction.AttachEnergy
    val position = target?.let { pokemonTargetLabel(state, it, name, label, includeSide = !energy, layout = layout) }
    return listOfNotNull(label, position).joinToString(" • ")
}

@Composable
internal fun SelectedActionDetails(instruction: String, card: CardId?) {
    val localize = LocalCardText.current
    val lines = card?.let(LocalCardDetails.current).orEmpty()
    InfoCard("Efeito e detalhes da seleção", (listOf(localize(instruction)) + lines).filter { it.isNotBlank() }.distinct().joinToString("\n\n"))
}
