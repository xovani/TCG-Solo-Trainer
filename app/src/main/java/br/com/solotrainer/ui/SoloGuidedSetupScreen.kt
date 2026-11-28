package br.com.solotrainer.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.solotrainer.data.TrainerPreferences
import br.com.solotrainer.domain.*

@Composable
internal fun SoloGuidedSetupScreen(model: TrainerViewModel, decks: List<Deck>, preferences: TrainerPreferences, busy: Boolean) {
    val form by model.setup.collectAsStateWithLifecycle()
    val identities by model.identities.collectAsStateWithLifecycle()
    val human = decks.firstOrNull { it.id == form.humanDeckId }
    val bot = decks.firstOrNull { it.id == form.botDeckId }
    InfoCard("Solo Guiado • dois decks físicos", "Use os decks cadastrados completos, sem separar tipos de carta. Você embaralha, compra e mantém mãos e Prêmios na mesa. O app orienta as decisões com prioridades, D6 e cara/coroa; custos e efeitos são conferidos nas cartas.")
    Text(when (form.seriesSource?.difficulty ?: preferences.difficulty) {
        Difficulty.APPRENTICE -> "Aprendiz: desenvolvimento simples e sorteio entre opções conferidas."
        Difficulty.INTERMEDIATE -> "Intermediário: entre vantagens claras, prioriza preparação e possíveis nocautes pelo dano impresso."
        Difficulty.COMPETITIVE -> "Competitivo: entre vantagens claras, considera também Prêmios e preservação. É uma prioridade caseira, sem planejamento automático dos efeitos físicos."
    })
    if (preferences.mode != BotMode.OFFLINE) ActionButton("Usar BOT estratégico local") { model.setMode(BotMode.OFFLINE) }
    Toggle("Assistência pedagógica", preferences.guidance, model::setGuidance)
    Text("Deck do jogador", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupDeckDropdown("deck do jogador","setup-deck-human",decks.filterNot{it.demonstration},form.humanDeckId,!busy && form.seriesSource==null,{SoloGuidedTraining.ready(it,identities)}) { deck ->
        model.updateSetup(form.copy(humanDeckId=deck.id,humanActive=null,humanBench=emptyList(),checked=emptySet()))
    }
    Text("Deck do BOT", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupDeckDropdown("deck do BOT","setup-deck-bot",decks.filterNot{it.demonstration},form.botDeckId,!busy && form.seriesSource==null,{SoloGuidedTraining.ready(it,identities)}) { deck ->
        model.updateSetup(form.copy(botDeckId=deck.id,botActive=null,botBench=emptyList(),botHand=emptyList(),checked=emptySet()))
    }
    Text("Cartas precisam estar identificadas no catálogo offline. Efeitos sem automação podem ser resolvidos fisicamente neste modo; nenhum efeito é inventado ou certificado pelo app.")
    Text("Quem começa?", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    SetupFirstPlayerOptions(form.first,!busy) { model.updateSetup(form.copy(first=it,checked=emptySet())) }
    GuidedMulligans(model)
    GuidedInitialField("Jogador", human, form.humanActive, form.humanBench, identities, busy) { active, bench ->
        model.updateSetup(form.copy(humanActive = active, humanBench = bench, checked = emptySet()))
    }
    GuidedInitialField("BOT", bot, form.botActive, form.botBench, identities, busy) { active, bench ->
        model.updateSetup(form.copy(botActive = active, botBench = bench, checked = emptySet()))
    }
    GuidedInitialHand(model, bot, busy)
    val expected = 6 + form.botExtraDraws - form.botBench.size
    SoloGuidedTraining.checklist.forEachIndexed { index, label ->
        Toggle(label, index in form.checked) { checked -> model.updateSetup(form.copy(checked = if (checked) form.checked + index else form.checked - index)) }
    }
    ActionButton("Confirmar preparação e iniciar", !busy && preferences.mode == BotMode.OFFLINE &&
        human != null && bot != null && form.humanActive != null && form.botActive != null &&
        form.botHand.size == expected && form.checked == SoloGuidedTraining.checklist.indices.toSet(), model::startGame)
}

@Composable
private fun GuidedInitialField(label: String, deck: Deck?, active: CardId?, bench: List<CardId>,
    identities: Map<String, CardIdentity>, busy: Boolean, update: (CardId?, List<CardId>) -> Unit) {
    Text("Campo inicial • $label", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    val basics = deck?.entries.orEmpty().map { it.card }.filter { PhysicalCard.from(it, identities).basic }
    PhysicalCardPicker("Ativo • $label", basics, active) { update(it, bench) }
    var reserve by remember(deck?.id) { mutableStateOf<CardId?>(null) }
    PhysicalCardPicker("Básico para o Banco • $label", basics, reserve) { reserve = it }
    OutlinedButton(onClick = { update(active, bench + reserve!!) }, enabled = !busy && bench.size < 5 && reserve != null &&
        (bench + listOfNotNull(active)).count { it == reserve } < (deck?.entries?.firstOrNull { it.card.id == reserve }?.quantity ?: 0)) { Text("Adicionar ao Banco • $label") }
    val name = LocalCardNames.current
    Text("Banco • $label: ${bench.size}/5")
    bench.forEachIndexed { index, card -> TextButton(onClick = { update(active, bench.filterIndexed { i, _ -> i != index }) }, enabled = !busy) { Text("Remover Banco ${index + 1} • ${name(card)}") } }
}

@Composable
private fun GuidedMulligans(model: TrainerViewModel) {
    val form by model.setup.collectAsStateWithLifecycle()
    Counter("Meus mulligans", form.humanMulligans) { model.updateSetup(form.copy(humanMulligans = it, humanExtraDraws = 0, botExtraDraws = 0, checked = emptySet())) }
    Counter("Mulligans do BOT", form.botMulligans) { model.updateSetup(form.copy(botMulligans = it, humanExtraDraws = 0, botExtraDraws = 0, checked = emptySet())) }
    val humanMax = (form.botMulligans - form.humanMulligans).coerceAtLeast(0)
    val botMax = (form.humanMulligans - form.botMulligans).coerceAtLeast(0)
    Text("Compensações físicas: você pode comprar até $humanMax; BOT até $botMax. Informe somente as compras realizadas.")
    Counter("Compras extras que fiz", form.humanExtraDraws) { if (it <= humanMax) model.updateSetup(form.copy(humanExtraDraws = it, checked = emptySet())) }
    Counter("Compras extras do BOT", form.botExtraDraws) { if (it <= botMax) model.updateSetup(form.copy(botExtraDraws = it, checked = emptySet())) }
}

@Composable
private fun GuidedInitialHand(model: TrainerViewModel, bot: Deck?, busy: Boolean) {
    val form by model.setup.collectAsStateWithLifecycle()
    val expected = 6 + form.botExtraDraws - form.botBench.size
    Text("Mão restante do BOT: ${form.botHand.size}/$expected", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    Text("Informe apenas as cartas que ficaram na mão física do BOT após baixar Ativo/Banco. Não informe sua mão nem as identidades dos Prêmios.")
    var selected by remember(form.botDeckId) { mutableStateOf<CardId?>(null) }
    val available = bot?.entries.orEmpty().filter { entry ->
        (form.botHand + form.botBench + listOfNotNull(form.botActive)).count { catalogKey(it) == catalogKey(entry.card.id) } < entry.quantity
    }.map { it.card }
    PhysicalCardPicker("Carta da mão inicial do BOT", available, selected) { selected = it }
    OutlinedButton(onClick = { model.updateSetup(form.copy(botHand = form.botHand + selected!!, checked = emptySet())) },
        enabled = !busy && form.botHand.size < expected && available.any { it.id == selected }) { Text("Adicionar à mão inicial do BOT") }
    val name = LocalCardNames.current
    form.botHand.distinct().forEach { card -> TextButton(onClick = {
        val index = form.botHand.indexOf(card)
        model.updateSetup(form.copy(botHand = form.botHand.filterIndexed { i, _ -> i != index }, checked = emptySet()))
    }, enabled = !busy) { Text("Remover 1 • ${form.botHand.count { it == card }} ${name(card)}") } }
}
