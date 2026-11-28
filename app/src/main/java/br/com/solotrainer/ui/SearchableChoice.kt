package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Selecting and speaking never executes anything; the caller supplies the confirmation control. */
@Composable
internal fun SearchableChoice(label: String, options: List<ActionSearchOption>, selected: String?,
    contextKey: Any, enabled: Boolean, voice: Boolean = true, clear: () -> Unit = {}, choose: (String) -> Unit) {
    var query by remember(contextKey) { mutableStateOf("") }
    var expanded by remember(contextKey) { mutableStateOf(false) }
    val ranked = remember(query, options) { if (query.isBlank()) options.map { ActionSearchMatch(it.id, 1.0) } else ActionSearch.rank(query, options) }
    val byId = remember(options) { options.associateBy { it.id } }
    OutlinedTextField(query, { query = it; clear(); expanded = false }, label = { Text("Buscar • $label") }, singleLine = true,
        enabled = enabled, modifier = Modifier.fillMaxWidth().testTag("choice-query"))
    if (voice) VoiceInputButton(contextKey, enabled) { texts ->
        clear()
        // Keep the recognized sentence visible. Alternative transcripts rank only existing choices.
        val best = texts.map { it to ActionSearch.rank(it, options) }.maxByOrNull { it.second.firstOrNull()?.score ?: 0.0 }
        query = best?.first ?: texts.first()
        best?.second?.let(ActionSearch::uniqueSuggestion)?.takeIf { it in byId }?.let(choose)
        expanded = true
    }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled && options.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("choice-open")) {
            Text(byId[selected]?.label ?: "$label • selecionar ▾")
        }
        DropdownMenu(expanded && enabled, { expanded = false }, modifier = Modifier.heightIn(max = 340.dp).widthIn(max = 600.dp)) {
            if (ranked.isEmpty()) DropdownMenuItem(text = { Text("Nenhuma opção correspondente. Refine a busca.") }, onClick = {}, enabled = false)
            ranked.take(200).forEach { result -> byId[result.id]?.let { option ->
                DropdownMenuItem(text = { Text(option.label, style = MaterialTheme.typography.bodyLarge) },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier.heightIn(min = 72.dp).testTag("choice-option:${option.id}"),
                    onClick = { choose(option.id); expanded = false })
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            } }
            if (ranked.size > 200) DropdownMenuItem(text = { Text("Refine a busca para encontrar outras opções.") }, onClick = {}, enabled = false)
        }
    }
    if (query.isNotBlank() && selected == null) Text("A busca sugere opções. Confira a seleção antes de confirmar.", style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun MatchActionPicker(state: GameState, actions: List<LegalAction>, busy: Boolean, targetPokemonId: String? = null, clearPokemon: () -> Unit = {}, directList: Boolean = false, select: (LegalAction) -> Unit) {
    val localize = LocalCardText.current
    val name = LocalCardNames.current
    val choices = actions.distinctBy { it.id }.filter { choice ->
        if (choice.action is GameAction.EndTurn) return@filter false
        targetPokemonId == null || when (val action = choice.action) {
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
    if (directList) {
        DirectMatchActions(state, choices, busy, targetPokemonId, clearPokemon, submit = select)
        return
    }
    var selected by remember(state, targetPokemonId) { mutableStateOf<String?>(null) }
    var selectionGeneration by remember(state) { mutableIntStateOf(0) }
    var confusionCoin by remember(state, selected) { mutableStateOf<Boolean?>(null) }
    Text("Minha ação", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    if (targetPokemonId != null) {
        Text("Ações do Pokémon selecionado na mesa", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = clearPokemon) { Text("Mostrar todas as ações") }
        if (choices.isEmpty()) Text("Não há ações legais disponíveis para este Pokémon agora.")
    }
    fun category(action: GameAction): String = when (action) {
        is GameAction.ReportPlayBasic, is GameAction.PlayBasic, is GameAction.Evolve -> "Pokémon"
        is GameAction.ReportAttachEnergy, is GameAction.ReportEnergy, is GameAction.AttachEnergy -> "Energia"
        is GameAction.PlayTrainer, GameAction.UseStadium -> "Treinador"
        is GameAction.UseAbility -> "Habilidade"
        is GameAction.Attack -> "Atacar"
        is GameAction.Retreat -> "Recuar"
        else -> "Outras"
    }
    var group by remember(state) { mutableStateOf("Todas") }
    val groups = choices.map { category(it.action) }.distinct()
    if (groups.size > 1) {
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Todas") + groups) { label ->
                FilterChip(group == label, {
                    group = label
                    selected = null
                    selectionGeneration++
                }, label = { Text(label) }, enabled = !busy)
            }
        }
    }
    val visible = choices.filter { group == "Todas" || category(it.action) == group }
    val labels = visible.associate { it.id to actionChoiceLabel(state, it.action, name, localize, LocalAndroidBenchLayout.current) }
    val duplicates = labels.values.groupingBy { it }.eachCount()
    SearchableChoice("Ação disponível", visible.map { choice ->
        val label = labels.getValue(choice.id)
        val ordinal = if (duplicates.getValue(label) > 1) " • opção ${visible.filter { labels[it.id] == label }.indexOf(choice) + 1}" else ""
        ActionSearchOption(choice.id, label + ordinal, listOf(choice.instruction, localize(choice.instruction)))
    }, selected, state to selectionGeneration, !busy, clear = { selected = null }) { selected = it }
    visible.singleOrNull { it.id == selected }?.let { choice ->
        val needsCoin = choice.action is GameAction.Attack &&
            SpecialCondition.CONFUSED in state.board(state.actingPlayer).active?.conditions.orEmpty()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { selected = null; selectionGeneration++ }, enabled = !busy,
                modifier = Modifier.weight(1f).testTag("action-cancel")) { Text("Cancelar") }
            Button(onClick = {
                if (!busy && selected == choice.id && true) {
                    val action = choice.action
                    selected = null; selectionGeneration++
                    select(choice.copy(action = action))
                }
            }, enabled = !busy && true, modifier = Modifier.weight(1f).testTag("action-confirm")) { Text("Confirmar") }
        }
        if (needsCoin) Text("🪙 A moeda será sorteada automaticamente ao confirmar.")
        SelectedActionDetails(physicalActionInstruction(state,choice.action,choice.instruction,LocalAndroidBenchLayout.current), actionCard(state, choice.action))
    }
}
