package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Show legal moves immediately beside the chosen category, without a dropdown. */
@Composable
internal fun DirectMatchActions(
    state: GameState, choices: List<LegalAction>, busy: Boolean,
    targetPokemonId: String?, clearPokemon: () -> Unit,
    emptyBenchSlot: Int? = null,
    placementOnly: Boolean = false,
    selectBenchSlot: ((Int?)->Unit)? = null,
    showResolutionTools: Boolean = false,
    resolutionContent: @Composable ColumnScope.() -> Unit = {},
    submit: (LegalAction) -> Unit
) {
    val names = LocalCardNames.current
    val localize = LocalCardText.current
    val layout=LocalAndroidBenchLayout.current
    val candidates = choices.distinctBy { it.id }.filter { choice ->
        if (choice.action is GameAction.EndTurn) return@filter false
        targetPokemonId == null || showResolutionTools || when (val action = choice.action) {
            is GameAction.Evolve -> action.pokemonId == targetPokemonId
            is GameAction.ReportAttachEnergy -> action.pokemonId == targetPokemonId
            is GameAction.ReportEnergy -> action.pokemonId == targetPokemonId
            is GameAction.AttachEnergy -> action.pokemonId == targetPokemonId
            is GameAction.UseAbility -> action.pokemonId == targetPokemonId
            is GameAction.Attack -> action.pokemonId == targetPokemonId
            is GameAction.Retreat -> action.pokemonId == targetPokemonId
            is GameAction.PlayTrainer -> action.targetId == targetPokemonId
            else -> false
        }
    }
    var group by remember(state.id, targetPokemonId, showResolutionTools, state.effects.firstOrNull()?.kind) { mutableStateOf("Todas") }
    var trainerGroup by remember(state.id,targetPokemonId,showResolutionTools){mutableStateOf("Todas")}
    var details by remember(state, targetPokemonId) { mutableStateOf<String?>(null) }
    val groups = (candidates.map { directCategory(it.action, state) } +
        if (showResolutionTools) listOf("Resolver") else emptyList()).distinct()
    val active = group.takeIf { it == "Todas" || it in groups }
        ?: groups.singleOrNull() ?: "Todas"
    val visible = candidates.filter {
        (active == "Todas" || directCategory(it.action, state) == active) &&
            (active!="Treinador" || trainerGroup=="Todas" || directTrainerGroup(state,it.action)==trainerGroup)
    }
    val showExtra = showResolutionTools && (active == "Resolver" || active == "Todas" ||
        active == "Habilidade" && state.effects.firstOrNull()?.kind in setOf(
            "training-reveal-hand", "four-slowking-top", "four-explorers-look"))
    val labels = visible.associate { choice ->
        val short = actionChoiceLabel(state, choice.action, names, localize, LocalAndroidBenchLayout.current)
        val contextual = (choice.action is GameAction.ResolveEffect &&
            (short == "Confirmar escolha do efeito" || short == "Concluir escolhas do efeito")) ||
            (choice.action is GameAction.UseAbility && actionCard(state, choice.action) == null)
        val destination=emptyBenchSlot ?: (0 until RulesSupport.benchLimit(state,PlayerId.HUMAN)).firstOrNull{it !in effectiveBenchLayout(state,layout).human.values}
        choice.id to if(choice.action is GameAction.ReportPlayBasic && destination!=null) short.removeSuffix(" no Banco")+" · Banco ${destination+1}"
            else if (contextual) localize(physicalActionInstruction(state,choice.action,choice.instruction,layout)).trim().take(160) else short
    }
    val repeated = labels.values.groupingBy { it }.eachCount()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(if(placementOnly && emptyBenchSlot!=null) "Baixar Pokémon · Banco ${emptyBenchSlot+1}" else "Minha ação", style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("modern-actions-title"))
    if(selectBenchSlot!=null && candidates.any{it.action is GameAction.ReportPlayBasic} && (active=="Todas" || active=="Pokémon")) {
        Text("Posição para baixar Pokémon",style=MaterialTheme.typography.labelMedium)
        val occupied=effectiveBenchLayout(state,layout).human.values
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            FilterChip(emptyBenchSlot==null,{selectBenchSlot(null)},enabled=!busy,label={Text("Primeira vaga")},modifier=Modifier.testTag("basic-slot-auto"))
            (0 until RulesSupport.benchLimit(state,PlayerId.HUMAN)).filter{it !in occupied}.forEach { slot ->
                FilterChip(emptyBenchSlot==slot,{selectBenchSlot(slot)},enabled=!busy,label={Text("Banco ${slot+1}")},modifier=Modifier.testTag("basic-slot-$slot"))
            }
        }
    }
    if (targetPokemonId != null || placementOnly) TextButton(onClick = clearPokemon) { Text("Mostrar todos os Pokémon") }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().testTag("fixed-action-columns")) {
        val wide = maxWidth >= 620.dp
        val narrow = maxWidth < 320.dp
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 6.dp)) {
                Column(Modifier.width(if (wide) 176.dp else if (narrow) 94.dp else 108.dp).fillMaxHeight().verticalScroll(rememberScrollState()).testTag("fixed-action-categories"), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    (listOf("Todas") + groups).forEach { label ->
                        FilterChip(active == label, { group = label; trainerGroup="Todas"; details = null },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.fillMaxWidth().testTag("direct-group-" + label), enabled = !busy)
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if(active=="Treinador")Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        (listOf("Todas","Item","Apoiador","Estádios","Ferramentas")+
                            if(candidates.any{directTrainerGroup(state,it.action)=="Outros"})listOf("Outros") else emptyList()).forEach{label->
                            FilterChip(selected=trainerGroup==label,onClick={trainerGroup=label;details=null},enabled=!busy,
                                label={Text(label,style=MaterialTheme.typography.labelSmall)},modifier=Modifier.testTag("direct-trainer-$label"))
                        }
                    }
                    Text(visible.size.toString() + " ações", style = MaterialTheme.typography.labelMedium)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("action-right-scroll"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (showExtra) {
                            resolutionContent()
                            if (visible.isNotEmpty()) HorizontalDivider()
                        }
                        DirectActionRows(visible, labels, repeated, busy,
                            showEmptyMessage = !showExtra,
                            showDetails = { details = it.id },
                            choose = { if (!busy) submit(it) })
                    }
                }
            }
    }
    }
    visible.singleOrNull { it.id == details }?.let { choice ->
        val needsCoin = choice.action is GameAction.Attack &&
            SpecialCondition.CONFUSED in state.board(state.actingPlayer).active?.conditions.orEmpty()
        AlertDialog(onDismissRequest = { details = null },
            title = { Text("Detalhes da ação") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectedActionDetails(physicalActionInstruction(state,choice.action,choice.instruction,layout), actionCard(state, choice.action))
                    if (needsCoin) Text("🪙 Ao executar o ataque, a moeda de Confusão será sorteada automaticamente.")
                }
            },
            confirmButton = {
                TextButton(onClick = { details = null }, modifier = Modifier.testTag("action-details-close")) { Text("Fechar") }
            })
    }
}

internal fun directTrainerGroup(state:GameState,action:GameAction):String? = when(action) {
    GameAction.UseStadium->"Estádios"
    is GameAction.PlayTrainer->state.cardLookup.find(action.cardId)?.let{card->
        when(card.trainerKind ?: if(card.supporter)"Supporter" else "Item") {
            "Item"->"Item";"Supporter"->"Apoiador";"Stadium"->"Estádios";"Tool"->"Ferramentas";else->"Outros"
        }
    } ?: "Outros"
    else->null
}

internal fun directCategory(action: GameAction, state: GameState? = null): String = when (action) {
    is GameAction.ReportPlayBasic, is GameAction.PlayBasic, is GameAction.Evolve, is GameAction.Promote -> "Pokémon"
    is GameAction.ReportAttachEnergy, is GameAction.ReportEnergy, is GameAction.AttachEnergy -> "Energia"
    is GameAction.PlayTrainer, GameAction.UseStadium -> "Treinador"
    is GameAction.UseAbility -> "Habilidade"
    is GameAction.Attack -> "Atacar"
    is GameAction.Retreat -> "Recuar"
    is GameAction.ResolveEffect, is GameAction.RecordPeek -> when (state?.effects?.firstOrNull()?.kind) {
        "training-last-ditch", "training-evolve-draw", "four-slowking-top",
        "training-reveal-hand", "recon", "training-chains" -> "Habilidade"
        else -> "Resolver"
    }
    is GameAction.RecordDraw, is GameAction.ReportSearch, is GameAction.TakePrize,
    is GameAction.ResolveCheckup -> "Resolver"
    else -> "Outras"
}

@Composable
private fun DirectActionRows(
    choices: List<LegalAction>, labels: Map<String, String>, repeated: Map<String, Int>,
    busy: Boolean, showEmptyMessage: Boolean = true,
    showDetails: (LegalAction) -> Unit, choose: (LegalAction) -> Unit
) {
    if (choices.isEmpty() && showEmptyMessage)
        Text("Nenhuma ação disponível neste grupo.")
    choices.forEach { choice ->
        val title = labels.getValue(choice.id)
        val suffix = if ((repeated[title] ?: 0) > 1)
            " • opção " + (choices.filter { labels[it.id] == title }.indexOf(choice) + 1) else ""
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { choose(choice) }, enabled = !busy,
                modifier = Modifier.weight(1f).testTag("direct-action-" + choice.id),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                Text(title + suffix, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = { showDetails(choice) }, enabled = !busy,
                modifier = Modifier.testTag("direct-action-details-" + choice.id)) { Text("Detalhes",style=MaterialTheme.typography.labelSmall) }
        }
    }
}
