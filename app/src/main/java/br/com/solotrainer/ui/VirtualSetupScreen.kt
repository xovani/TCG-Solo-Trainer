package br.com.solotrainer.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.solotrainer.data.TrainerPreferences
import br.com.solotrainer.domain.*

@Composable
internal fun SetupScreen(model: TrainerViewModel, decks: List<Deck>, preferences: TrainerPreferences, busy: Boolean) {
    val form by model.setup.collectAsStateWithLifecycle()
    val available=(listOfNotNull(form.seriesSource?.humanDeck,form.seriesSource?.botDeck)+decks).distinctBy{it.id}
    Text("Modo de partida", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupModeOptions(form.trainingMode,!busy && form.seriesSource==null,model::selectTrainingMode)
    SetupFormatOptions(form.matchFormat,!busy && form.seriesSource==null){model.updateSetup(form.copy(matchFormat=it))}
    DifficultyOptions(form.seriesSource?.difficulty ?: preferences.difficulty) {if(form.seriesSource==null)model.setDifficulty(it)}
    form.seriesSource?.let{Text("Próxima partida da MD3 · ${it.matchSeries!!.score}. Decks e dificuldade mantidos.") }
    if (form.trainingMode == TrainingMode.SOLO_GUIDED) SoloGuidedSetupScreen(model, available, preferences, busy)
    else AutonomousSetupScreen(model, available, preferences, busy)
}

@Composable
private fun AutonomousSetupScreen(model: TrainerViewModel, decks: List<Deck>, preferences: TrainerPreferences, busy: Boolean) {
    val name = LocalCardNames.current
    val form by model.setup.collectAsStateWithLifecycle()
    val human = decks.firstOrNull { it.id == form.humanDeckId }
    val random=form.botDeckId==RandomOpponent.OPTION_ID
    val bot = decks.firstOrNull { it.id == (if(random)form.preparedBotDeckId else form.botDeckId) }
    val opening = form.virtualOpening
    val virtual = form.trainingMode == TrainingMode.VIRTUAL
    InfoCard(if (virtual) "BOT Virtual" else "BOT com baralho virtual", if (virtual)
        "Use apenas seu deck físico. O aplicativo movimenta as cartas do BOT e mostra a mesa. Após cada ação, toque Ciente para continuar. Informe seus movimentos e resultados de moedas quando solicitados. Sem validação de formato competitivo."
        else "Organize as 60 cartas físicas do BOT por identidade. O app controla o embaralhamento, a mão e os Prêmios; você executa somente as instruções públicas na mesa. Seu próprio deck continua físico. Sem validação de formato competitivo.")
    if (preferences.mode != BotMode.OFFLINE) ActionButton("Usar BOT estratégico local") { model.setMode(BotMode.OFFLINE) }
    Toggle("Assistência pedagógica", preferences.guidance, model::setGuidance)
    if (!virtual) Toggle("Condução automática do BOT", form.botAutopilot) { model.updateSetup(form.copy(botAutopilot = it)) }
    Text(if (virtual) "O BOT executa as jogadas no aplicativo e aguarda Ciente. Seu deck permanece físico e sua mão continua privada. Informe moedas e escolhas físicas quando a regra solicitar."
        else "O app administra o baralho, a mão e os Prêmios virtuais. Com a condução automática, basta executar a instrução pública e confirmar: a próxima jogada é preparada sem pedir outra decisão. Moedas e movimentos do jogador continuam sendo informados.")
    Text("Deck do jogador", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupDeckDropdown("deck do jogador","setup-deck-human",decks.filterNot{it.demonstration},form.humanDeckId,!busy && form.seriesSource==null,CardCatalog::supports) { deck ->
        model.updateSetup(form.copy(humanDeckId=deck.id,humanActive=null,humanBench=emptyList(),checked=emptySet()))
    }
    Text("Deck do BOT", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupDeckDropdown("deck do BOT","setup-deck-bot",decks.filterNot{it.demonstration},form.botDeckId,!busy && opening==null && form.seriesSource==null,CardCatalog::supports,randomSelect=model::selectRandomBot) { deck ->
        model.updateSetup(form.copy(botDeckId=deck.id,virtualOpening=null,checked=emptySet(),humanExtraDraws=0))
    }
    bot?.takeUnless{random}?.let { deck -> val coverage=RulesCoverage.forDeck(deck)
        if(!coverage.ready) Text("${coverage.implemented}/${coverage.total} cartas com efeitos implementados. Consulte as pendências em Meus Decks.")
    }
    Text("As regras são reconhecidas automaticamente quando o texto e os dados são integralmente suportados. Mecânicas desconhecidas continuam pendentes e bloqueiam a partida automatizada.")
    if (opening == null) ActionButton("Preparar baralho virtual do BOT", !busy && bot != null) { model.prepareVirtualBot() }
    else {
        if(random)InfoCard("Adversário surpresa","Baralho preparado. O campo inicial será revelado ao iniciar. Mulligans do BOT: ${opening.zones.mulligans}.")
        else InfoCard("Campo inicial do BOT", "Ativo: ${name(opening.active)}\nBanco: ${opening.bench.joinToString { name(it) }.ifBlank { "vazio" }}\nMulligans do BOT: ${opening.zones.mulligans}. " +
            if (virtual) "Confira a mesa virtual; não é necessário um segundo deck físico." else "Coloque somente esses Pokémon na mesa; mantenha as demais cartas organizadas.")
        Text("O sorteio não muda com a dificuldade. Para trocar o deck ou refazer toda a preparação, descarte esta preparação.")
        TextButton(onClick = { model.updateSetup(SetupForm()) }, enabled = !busy) { Text("Descartar preparação e recomeçar") }
    }
    Text("Quem começa?", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupFirstPlayerOptions(form.first,!busy) { model.updateSetup(form.copy(first=it)) }
    Counter("Meus mulligans", form.humanMulligans) { model.updateSetup(form.copy(humanMulligans = it, humanExtraDraws = 0)) }
    val maxExtra = ((opening?.zones?.mulligans ?: 0) - form.humanMulligans).coerceAtLeast(0)
    Text("Você pode comprar até $maxExtra carta(s) por compensação. O BOT comprará ${(form.humanMulligans - (opening?.zones?.mulligans ?: 0)).coerceAtLeast(0)} virtualmente.")
    Counter("Compras extras que fiz", form.humanExtraDraws) { if (it <= maxExtra) model.updateSetup(form.copy(humanExtraDraws = it)) }
    Text("Meu Ativo • público", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    human?.entries?.map { it.card }?.filter { it.basic }?.forEach { card ->
        FilterChip(form.humanActive == card.id, { model.updateSetup(form.copy(humanActive = card.id)) }, label = { Text(name(card.id)) }, enabled = !busy)
    }
    Text("Meu Banco inicial: ${form.humanBench.size}/5")
    human?.entries?.map { it.card }?.filter { it.basic }?.forEach { card ->
        OutlinedButton(onClick = { model.updateSetup(form.copy(humanBench = form.humanBench + card.id)) }, enabled = !busy && form.humanBench.size < 5) { Text("Banco: ${name(card.id)} · ${form.humanBench.count { it == card.id }}") }
    }
    TextButton(onClick = { model.updateSetup(form.copy(humanBench = emptyList())) }, enabled = !busy) { Text("Limpar meu Banco") }
    (if (virtual) listOf(if(random)"O adversário surpresa foi preparado pelo aplicativo." else "Conferi o deck virtual do BOT selecionado.", VirtualSessionSetup.checklist[1], if(random)"O campo do adversário será revelado ao iniciar a partida." else "Conferi o campo inicial do BOT na tela.", VirtualSessionSetup.checklist[3]) else VirtualSessionSetup.checklist).forEachIndexed { index, label ->
        Toggle(label, index in form.checked) { checked -> model.updateSetup(form.copy(checked = if (checked) form.checked + index else form.checked - index)) }
    }
    ActionButton("Confirmar preparação e iniciar", !busy && preferences.mode == BotMode.OFFLINE && opening != null &&
        form.checked.size == VirtualSessionSetup.checklist.size && human != null && bot != null && form.humanActive != null, model::startGame)
}
