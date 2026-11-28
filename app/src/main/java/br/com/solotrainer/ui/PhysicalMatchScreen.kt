package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import java.util.UUID

@Composable
internal fun PhysicalMatchScreen(model: TrainerViewModel, session: TrainingSession,
    identities: Map<String, CardIdentity>, language: CardLanguage, busy: Boolean) {
    val state = session.state
    val progress = state.physicalBot!!
    val guided = state.ruleset == SoloGuidedTraining.RULESET
    val name = LocalCardNames.current
    var editing by remember { mutableStateOf<PlayerId?>(null) }
    var correcting by remember { mutableStateOf(false) }
    var note by rememberSaveable(state.id) { mutableStateOf("") }
    var checked by remember(state) { mutableStateOf(false) }
    var drawn by remember(state) { mutableStateOf<CardId?>(null) }
    var showHand by rememberSaveable { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var historyLimit by rememberSaveable(state.id) { mutableStateOf(100) }
    var winner by remember { mutableStateOf<PlayerId?>(null) }
    var drawResult by remember { mutableStateOf(false) }
    var editStadium by remember { mutableStateOf(false) }
    if (correcting) AlertDialog(onDismissRequest = { correcting = false }, title = { Text("Qual mesa deseja corrigir?") },
        text = { Text("Edite o Ativo, o Banco ou a carta informada na mão do BOT. A correção exige motivo e fica no histórico.") },
        confirmButton = { TextButton(onClick = { editing = PlayerId.HUMAN; correcting = false }) { Text("Jogador") } },
        dismissButton = { TextButton(onClick = { editing = PlayerId.BOT; correcting = false }) { Text("BOT") }
            TextButton(onClick = { correcting = false }) { Text("Cancelar") } })
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 700.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { PhysicalTablePanel(PlayerId.HUMAN, state) }
            Box(Modifier.weight(1f)) { PhysicalTablePanel(PlayerId.BOT, state) }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PhysicalTablePanel(PlayerId.HUMAN, state); PhysicalTablePanel(PlayerId.BOT, state)
        }
    }
    val actionFocus = LocalMatchScroll.current
    AdaptiveMatchSections(primary = { MatchActionArea {
    Text("Estádio: ${state.stadium?.let { "${name(it.cardId)} • ${it.owner.label}" } ?: "nenhum"}")
    if (state.result == null) TextButton(onClick = { editStadium = true }, enabled = !busy) { Text("Atualizar Estádio físico") }
    state.result?.let { InfoCard("Partida encerrada • ${if (it.abandoned) "sem resultado" else it.winner?.label ?: "empate"}", it.reason) }
    if (state.result == null) {
        Text("Limites usados neste turno: Energia ${state.turn.energyAttached} • Apoiador ${state.turn.supporterPlayed} • Estádio ${state.turn.stadiumPlayed} • recuo ${state.turn.retreated}", style = MaterialTheme.typography.bodySmall)
        PhysicalNote(note) { note = it }
        when {
            progress.pendingResolution != null -> {
                InfoCard("Resolver movimento físico", progress.pendingResolution.orEmpty())
                Text("Atualize Ativo/Banco, dano, Energias, ferramentas, mão do BOT, descarte, Zona Perdida, contagens e Prêmios conforme o resultado real. Resolva moedas, buscas e embaralhamento quando exigidos. Não use D6 para substituir moedas de cartas.")
                Toggle("Conferi os painéis e a mão do BOT após o efeito", checked) { checked = it }
                ActionButton("Registrar resolução física", !busy && checked && (guided || note.isNotBlank())) { actionFocus?.afterAction(state); model.acknowledgePhysical(note.ifBlank { "Painéis e mão do BOT conferidos após o efeito físico" }); note = "" }
            }
            progress.phase == PhysicalPhase.DRAW -> {
                Text("Compre uma carta fisicamente no início do turno. Não informe a mão ou os Prêmios desconhecidos do jogador.")
                if (state.turn.actor == PlayerId.BOT && state.bot.knownDeckCount != 0) {
                    PhysicalCardPicker("Carta comprada pelo BOT", session.botDeck.entries.filter { RulesSupport.remaining(state, PlayerId.BOT, it.card.id) > 0 }.map { it.card }, drawn) { drawn = it }
                }
                ActionButton(if (state.board(state.turn.actor).knownDeckCount == 0) "Confirmar incapacidade de comprar" else "Confirmar compra física",
                    !busy && (state.turn.actor == PlayerId.HUMAN || drawn != null || state.bot.knownDeckCount == 0)) { actionFocus?.afterAction(state); model.physicalDraw(if (state.turn.actor == PlayerId.BOT) drawn else null) }
            }
            progress.phase == PhysicalPhase.CHECKUP -> {
                InfoCard("Checape e fim do turno", "Resolva condições especiais com moedas físicas, nocautes, Prêmios e promoções. Atualize os painéis antes do próximo turno. Se houve vitória, registre o encerramento abaixo.")
                Toggle("Conferi Checape, Prêmios e promoções nas cartas físicas", checked) { checked = it }
                ActionButton("Confirmar Checape e próximo turno", !busy && checked && (guided || note.isNotBlank())) { actionFocus?.afterAction(state); model.nextPhysicalTurn(note.ifBlank { "Checape, Prêmios e promoções conferidos fisicamente" }); note = "" }
            }
            state.turn.actor == PlayerId.HUMAN -> {
                Text("Jogue seu turno nas cartas físicas. Atualize os movimentos públicos; informe apenas a quantidade da sua mão. Nenhuma decisão sua é tomada pelo BOT.")
                PhysicalHumanItemControls(session,identities,busy,model::recordPhysicalHumanItem)
                ActionButton("Encerrei meu turno físico", !busy && (guided || note.isNotBlank())) { actionFocus?.afterAction(state); model.endPhysicalHumanTurn(note.ifBlank { "Jogador encerrou seu turno e conferiu a mesa física" }); note = "" }
            }
            else -> {
                val proposal = progress.proposal
                if (proposal == null) {
                    if (guided) SoloGuidedDecisionControls(model, session, identities, busy)
                    else {
                    Text("O BOT avalia as cartas informadas na sua mão e o campo público. Evoluções e Energias preparam o atacante; Treinadores seguem prioridades e requisitos físicos. Atualize a mesa sempre que jogar ou comprar cartas.")
                    ActionButton("Solicitar decisão BOT • prioridades", !busy, { actionFocus?.afterAction(state); model.requestPhysicalDecision() })
                    }
                } else {
                    BotActionCard(physicalTargetInstruction(state,proposal.targetId,proposal.instruction,LocalAndroidBenchLayout.current), proposal.reason)
                    proposal.cardId?.let { id -> (session.botDeck.entries + session.humanDeck.entries).firstOrNull { it.card.id == id }?.let { CardReference(it.copy(quantity = 1), identities, language) } }
                    Text(if (guided) "Execute a opção sorteada/conferida, sem refazer o sorteio para buscar outro resultado. Em buscas, use cartas realmente encontradas. Confira custos e efeitos contínuos." else "A pontuação orienta escolhas; não prova legalidade nem calcula todos os modificadores. Em buscas, use somente cartas realmente encontradas. Respeite custos, restrições e efeitos contínuos.")
                    Toggle("Conferi os requisitos e executei o movimento físico", checked) { checked = it }
                    ActionButton("Confirmar movimento do BOT", !busy && checked, { actionFocus?.afterAction(state); model.confirmPhysicalDecision() })
                    OutlinedButton(onClick = { model.skipPhysicalDecision(note); note = "" }, enabled = !busy && note.isNotBlank()) { Text("Não é possível • descartar proposta") }
                }
                TextButton(onClick = { model.reconsiderPhysical(note); note = "" }, enabled = !busy && note.isNotBlank()) { Text("Reconsiderar opções após mudança física") }
            }
        }
        Text("Exceções das cartas prevalecem sobre as prioridades. Se uma ação excepcional não for proposta, execute-a fisicamente, atualize a mesa e descreva o motivo. O histórico distingue estes registros da validação automática.", style = MaterialTheme.typography.bodySmall)
        PlayerId.entries.forEach { player -> TextButton(onClick = { winner = player }, enabled = !busy && note.isNotBlank()) { Text("Registrar vitória • ${player.label}") } }
        TextButton(onClick = { drawResult = true }, enabled = !busy && note.isNotBlank()) { Text("Registrar empate ou interrupção por acordo") }
    }
    } }, secondary = { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("Ajustes da mesa", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    if (state.result == null) OutlinedButton(onClick = { correcting = true }, enabled = !busy) { Text("Corrigir mesa") }
    PlayerId.entries.forEach { player -> OutlinedButton(onClick = { editing = player }, enabled = !busy && state.result == null) { Text("Atualizar mesa • ${player.label}") } }
    SessionActions(model, session, busy)
    Toggle("Mostrar mão privada do BOT (${state.botPrivateHand.size})", showHand) { showHand = it }
    if (showHand) Text(state.botPrivateHand.groupingBy(::catalogKey).eachCount().entries.joinToString("\n") { (key, count) -> "$count ${state.botPrivateHand.first { catalogKey(it) == key }.let(name)}" })
    MatchRandomControls(state,busy,model::rollD6,model::flipCoin)
    OutlinedButton(onClick = model::undo, enabled = !busy && session.undo.isNotEmpty()) { Text("Desfazer último registro • reverta as cartas físicas") }
    Toggle(if (guided) "Como jogar no Solo Guiado" else "Guia de prioridades • itens 1 a 11", showGuide) { showGuide = it }
    if (showGuide) { if (guided) SoloGuidedGuide() else PhysicalGuide() }
    Toggle("Histórico da mesa física", showHistory) { showHistory = it }
    if (showHistory) {
        if (state.events.size > historyLimit) TextButton(onClick = { historyLimit += 100 }) { Text("Mostrar registros anteriores") }
        state.events.takeLast(historyLimit).forEach { Text("${historyHeading(state,it)}\n"+LocalCardText.current(it.description), style = MaterialTheme.typography.bodySmall) }
    }
    } })
    editing?.let { player -> PhysicalBoardDialog(state, player, identities, { editing = null }) { board, hand, reason ->
        model.updatePhysicalBoard(player, board, hand, reason); editing = null
    } }
    winner?.let { player -> AlertDialog(onDismissRequest = { winner = null }, title = { Text("Registrar vitória ${player.label}?") },
        text = { Text("Resultado físico informado pelo usuário: $note") },
        confirmButton = { TextButton(onClick = { model.finish(player, note); winner = null }) { Text("Confirmar resultado") } },
        dismissButton = { TextButton(onClick = { winner = null }) { Text("Cancelar") } }) }
    if (drawResult) AlertDialog(onDismissRequest = { drawResult = false }, title = { Text("Interromper treino por acordo?") },
        text = { Text("Será registrado como empate/interrupção, sem inferir uma condição oficial de vitória. Motivo: $note") },
        confirmButton = { TextButton(onClick = { model.finishPhysicalDraw(note); drawResult = false }) { Text("Confirmar interrupção") } },
        dismissButton = { TextButton(onClick = { drawResult = false }) { Text("Cancelar") } })
    if (editStadium) PhysicalStadiumDialog(state, identities, { editStadium = false }) { card, owner, reason ->
        model.updatePhysicalStadium(card, owner, reason); editStadium = false
    }
}

@Composable
private fun PhysicalStadiumDialog(state: GameState, identities: Map<String, CardIdentity>, dismiss: () -> Unit,
    confirm: (CardId?, PlayerId, String) -> Unit) {
    var selected by remember { mutableStateOf(state.stadium?.cardId) }
    var owner by remember { mutableStateOf(state.stadium?.owner ?: state.turn.actor) }
    var reason by remember { mutableStateOf(if (state.ruleset == SoloGuidedTraining.RULESET) "Estádio físico conferido" else "") }
    val cards = (state.botDeckEntries + state.humanDeckEntries).map { it.card }.filter { PhysicalCard.from(it, identities).trainerKind == "Stadium" }
    AlertDialog(onDismissRequest = dismiss, title = { Text("Estádio físico") }, text = {
        Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState())) {
            PhysicalCardPicker("Estádio em jogo", cards, selected) { selected = it }
            TextButton(onClick = { selected = null }) { Text("Sem Estádio") }
            PlayerId.entries.forEach { player -> FilterChip(owner == player, { owner = player }, label = { Text("Proprietário: ${player.label}") }) }
            Text("O novo Estádio sai da mão indicada e o anterior vai ao descarte de seu dono. Essas contagens serão atualizadas juntas; não desconte novamente. Confira dano, PV e outros efeitos nas cartas físicas.")
            PhysicalNote(reason) { reason = it }
        }
    }, confirmButton = { TextButton(onClick = { confirm(selected, owner, reason) }, enabled = reason.isNotBlank()) { Text("Salvar Estádio físico") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}

@Composable
private fun PhysicalNote(value: String, update: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(value, update, label = { Text("Movimento, resolução ou motivo") }, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
}

@Composable
internal fun PhysicalCardPicker(label: String, cards: List<CardDefinition>, selected: CardId?, select: (CardId) -> Unit) {
    val name = LocalCardNames.current
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { expanded = true }, enabled = cards.isNotEmpty()) { Text("$label: ${selected?.let(name) ?: "selecionar"}") }
        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 350.dp)) {
            cards.distinctBy { catalogKey(it.id) }.forEach { card -> DropdownMenuItem(text = { Text("${name(card.id)} ${card.id.setCode} ${card.id.number}") }, onClick = { select(card.id); expanded = false }) }
        }
    }
}

@Composable
private fun PhysicalBoardDialog(state: GameState, player: PlayerId, identities: Map<String, CardIdentity>, dismiss: () -> Unit,
    confirm: (PlayerBoard, List<CardId>?, String) -> Unit) {
    val name = LocalCardNames.current
    var board by remember { mutableStateOf(state.board(player)) }
    val editedState=state.withBoard(player,board)
    val editedLayout=br.com.solotrainer.data.nextAndroidBenchLayout(state,editedState,effectiveBenchLayout(state,LocalAndroidBenchLayout.current))
    var hand by remember { mutableStateOf(state.botPrivateHand) }
    var prizes by remember { mutableStateOf(board.prizesRemaining.toString()) }
    var deck by remember { mutableStateOf(board.knownDeckCount?.toString().orEmpty()) }
    var humanHand by remember { mutableStateOf(board.handCount.toString()) }
    var reason by remember { mutableStateOf(if (state.ruleset == SoloGuidedTraining.RULESET) "Mesa física conferida após o movimento" else "") }
    var pokemonIndex by remember { mutableStateOf<Int?>(null) }
    val cards = (state.humanDeckEntries + state.botDeckEntries).map { it.card }.distinctBy { catalogKey(it.id) }
    val ownCards = (if (player == PlayerId.BOT) state.botDeckEntries else state.humanDeckEntries).map { it.card }
    var addPokemon by remember { mutableStateOf<CardId?>(null) }
    val draftState = state.copy(human = if (player == PlayerId.HUMAN) board.copy(prizesRemaining = prizes.toIntOrNull() ?: board.prizesRemaining,
        knownDeckCount = deck.toIntOrNull(), handCount = humanHand.toIntOrNull() ?: board.handCount) else state.human,
        bot = if (player == PlayerId.BOT) board.copy(prizesRemaining = prizes.toIntOrNull() ?: board.prizesRemaining, knownDeckCount = deck.toIntOrNull()) else state.bot,
        botPrivateHand = if (player == PlayerId.BOT) hand else state.botPrivateHand)
    val total = CardAccounting.count(draftState, player).total
    val valid = prizes.toIntOrNull() in 0..6 && (deck.isBlank() || deck.toIntOrNull() in 0..60) &&
        (player == PlayerId.BOT || humanHand.toIntOrNull() in 0..60) && reason.isNotBlank() && (total == null || total == 60)
    AlertDialog(onDismissRequest = dismiss, title = { Text("Mesa física • ${player.label}") },
        text = { Column(Modifier.heightIn(max = 570.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Registre o resultado real do movimento. O app não executa o texto da carta neste modo; quantidades e efeitos são informados por você.")
            CardAccountingPanel(draftState, player)
            OutlinedTextField(prizes, { prizes = it }, label = { Text("Prêmios restantes (0 a 6)") })
            OutlinedTextField(deck, { deck = it }, label = { Text("Quantidade do deck (vazio = desconhecida)") })
            if (player == PlayerId.HUMAN) OutlinedTextField(humanHand, { humanHand = it }, label = { Text("Quantidade da mão • sem identidades") })
            Text("Ativo: ${board.active?.cardId?.let(name) ?: "nenhum"}")
            if (board.active != null) {
                TextButton(onClick = { pokemonIndex = -1 }) { Text("Editar Ativo • dano, anexos e condições") }
                TextButton(onClick = { board = board.copy(active = null) }) { Text("Remover Ativo • registrar destino abaixo") }
            }
            board.bench.forEachIndexed { i, p ->
                Text("${editedLayout.position(editedState,player,p.instanceId)}: ${name(p.cardId)} • dano ${p.damage}")
                TextButton(onClick = { pokemonIndex = i }) { Text("Editar ${editedLayout.position(editedState,player,p.instanceId)}") }
                TextButton(onClick = {
                    val previous = board.active?.copy(conditions = emptySet(), blockedAttack = null, blockedAttackTurn = null)
                    board = board.swapActiveWithBench(p.instanceId, previous)
                }) { Text("Promover ${editedLayout.position(editedState,player,p.instanceId)} • conferir troca física") }
                TextButton(onClick = { board = board.copy(bench = board.bench.filterIndexed { index, _ -> index != i }) }) { Text("Remover ${editedLayout.position(editedState,player,p.instanceId)} • registrar destino abaixo") }
            }
            PhysicalCardPicker("Pokémon para o campo", cards.filter { it.referenceCategory(identities) == CardCategory.POKEMON }, addPokemon) { addPokemon = it }
            OutlinedButton(onClick = { board = board.copy(active = PokemonInPlay(UUID.randomUUID().toString(), addPokemon!!, state.turn.number)) }, enabled = addPokemon != null && board.active == null) { Text("Adicionar como Ativo") }
            OutlinedButton(onClick = { board = board.copy(bench = board.bench + PokemonInPlay(UUID.randomUUID().toString(), addPokemon!!, state.turn.number)) }, enabled = addPokemon != null && board.bench.size < 60) { Text("Adicionar ao Banco • conferir limite físico") }
            if (player == PlayerId.BOT) PhysicalZoneEditor("Mão do BOT", hand, ownCards) { hand = it }
            PhysicalZoneEditor("Descarte", board.discard, cards) { board = board.copy(discard = it) }
            PhysicalZoneEditor("Zona Perdida", board.lostZone, cards) { board = board.copy(lostZone = it) }
            PhysicalNote(reason) { reason = it }
            if (!valid) Text("Informe contagens válidas e descreva a atualização.")
        } },
        confirmButton = { TextButton(onClick = { confirm(board.copy(prizesRemaining = prizes.toInt(), knownDeckCount = deck.toIntOrNull(), handCount = if (player == PlayerId.BOT) hand.size else humanHand.toInt()), if (player == PlayerId.BOT) hand else null, reason) }, enabled = valid) { Text("Salvar mesa física") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
    pokemonIndex?.let { index ->
        val pokemon = if (index == -1) board.active!! else board.bench[index]
        PhysicalPokemonDialog(pokemon, state.turn.number, cards, identities, { pokemonIndex = null }) { updated ->
            board = if (index == -1) board.copy(active = updated) else board.copy(bench = board.bench.mapIndexed { i, p -> if (i == index) updated else p })
            pokemonIndex = null
        }
    }
}

@Composable
private fun PhysicalZoneEditor(label: String, values: List<CardId>, cards: List<CardDefinition>, update: (List<CardId>) -> Unit) {
    val name = LocalCardNames.current
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<CardId?>(null) }
    Toggle("$label (${values.size})", expanded) { expanded = it }
    if (expanded) {
        PhysicalCardPicker("Carta • $label", cards, selected) { selected = it }
        OutlinedButton(onClick = { update(values + selected!!) }, enabled = selected != null && values.size < 60) { Text("Adicionar • $label") }
        values.groupingBy(::catalogKey).eachCount().forEach { (key, count) ->
            val card = values.first { catalogKey(it) == key }
            TextButton(onClick = { val i = values.indexOf(card); update(values.filterIndexed { index, _ -> index != i }) }) { Text("Remover 1 • $count ${name(card)}") }
        }
    }
}

@Composable
private fun PhysicalPokemonDialog(pokemon: PokemonInPlay, turn: Int, cards: List<CardDefinition>, identities: Map<String, CardIdentity>, dismiss: () -> Unit, confirm: (PokemonInPlay) -> Unit) {
    var draft by remember { mutableStateOf(pokemon) }
    var damage by remember { mutableStateOf(pokemon.damage.toString()) }
    var energy by remember { mutableStateOf<CardId?>(null) }
    val name = LocalCardNames.current
    AlertDialog(onDismissRequest = dismiss, title = { Text("Pokémon no campo físico") },
        text = { Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PhysicalCardPicker("Carta atual", cards.filter { it.referenceCategory(identities) == CardCategory.POKEMON }, draft.cardId) { id ->
                if (id != draft.cardId) draft = draft.copy(cardId = id, evolutionStack = draft.evolutionStack + draft.cardId, lastEvolvedOnTurn = turn, conditions = emptySet(), paralyzedOnTurn = null)
            }
            Text("Ao evoluir, a carta anterior entra na pilha; para devolver ou descartar, atualize a pilha e o destino.")
            OutlinedTextField(damage, { damage = it }, label = { Text("Dano físico (0 a 10000)") })
            PhysicalCardPicker("Energia para anexar", cards.filter { it.referenceCategory(identities) == CardCategory.ENERGY }, energy) { energy = it }
            OutlinedButton(onClick = { draft = draft.copy(energies = draft.energies + AttachedEnergy(UUID.randomUUID().toString(), energy!!)) }, enabled = energy != null && draft.energies.size < 60) { Text("Anexar Energia física") }
            draft.energies.forEach { e -> TextButton(onClick = { draft = draft.copy(energies = draft.energies.filterNot { it.instanceId == e.instanceId }) }) { Text("Remover Energia • ${name(e.cardId)}") } }
            PhysicalCardPicker("Ferramenta", cards.filter { PhysicalCard.from(it, identities).trainerKind == "Tool" }, draft.tool) { draft = draft.copy(tool = it) }
            TextButton(onClick = { draft = draft.copy(tool = null) }) { Text("Remover Ferramenta") }
            PhysicalZoneEditor("Pilha de evolução", draft.evolutionStack, cards.filter { it.referenceCategory(identities) == CardCategory.POKEMON }) { draft = draft.copy(evolutionStack = it) }
            SpecialCondition.entries.forEach { condition -> Toggle(RulesSupport.conditionName(condition), condition in draft.conditions) { selected ->
                val rotations = setOf(SpecialCondition.ASLEEP, SpecialCondition.CONFUSED, SpecialCondition.PARALYZED)
                draft = draft.copy(conditions = if (!selected) draft.conditions - condition else (if (condition in rotations) draft.conditions - rotations else draft.conditions) + condition)
            } }
        } }, confirmButton = { TextButton(onClick = { confirm(draft.copy(damage = damage.toInt())) }, enabled = damage.toIntOrNull() in 0..10000) { Text("Confirmar Pokémon físico") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}

@Composable
internal fun PhysicalGuide() {
    val items = listOf(
        "1. Material necessário" to "Dois decks físicos de 60 cartas, D6, moeda, marcadores de dano e condições. O app fornece prioridades, D6 e registro.",
        "2. Três níveis" to "Aprendiz: Banco, evolução, Energia e dano útil. Intermediário: nocautes, buscas e reservas. Competitivo: Prêmios, recursos e preservação. A dificuldade não muda as regras.",
        "3. Preparação" to "Sete cartas, mulligans e compensações reais; Ativo e até cinco no Banco; seis Prêmios desconhecidos; sorteio inicial. Entre Básicos equivalentes, priorize o atacante, depois PV, depois D6.",
        "4. Turno do BOT" to "Compre; consulte possibilidades de Banco/evolução, Energia, Treinadores/habilidades, recuo e ataque. A ordem é flexível: reavalie após cada efeito. Confira requisitos antes de executar.",
        "5. Prioridades" to "Aprendiz: Ativo primeiro e jogadas simples. Intermediário: atacante mais próximo de ficar pronto e nocaute. Competitivo: evolução de maior impacto, Prêmios e preservar Pokémon importantes.",
        "6. D6" to "Resolve apenas empates entre opções equivalentes. O app registra todas as rolagens e usa rejeição para evitar viés. Nunca substitui moedas, embaralhamento ou o texto das cartas.",
        "7. Tipos de carta" to "Básico útil no Banco; evolução elegível do atacante; Energia necessária; busca da peça disponível prioritária; compra que melhora a mão; um Apoiador; ferramenta no melhor alvo; Estádio favorável; troca útil; recuperação de recursos importantes. Revele e embaralhe quando exigidos.",
        "8. Competitivo" to "Priorize vitória, nocaute, Prêmios, próximo ataque e reserva pronta. Preserve recursos e evite expor Pokémon importantes. A pontuação é estratégia caseira; dano impresso é estimativa e não substitui modificadores ou efeitos.",
        "9. Regras preservadas" to "60 cartas, seis Prêmios, uma Energia manual, um Apoiador, um Estádio e um recuo normal por turno. Quem começa não ataca nem joga Apoiador no primeiro turno. Confira evolução, custos e exceções. Vitória por Prêmios, ausência de Pokémon ou falta de compra inicial.",
        "10. Registro" to "Histórico, resultado, dificuldade e desfazer ficam salvos. Reverta as cartas ao desfazer. Sugestão: subir após três vitórias nas últimas cinco; descer se perder quatro nas últimas cinco do nível atual.",
        "11. Perfil do deck" to "Defina o atacante principal na preparação. O BOT dá prioridade a prepará-lo. Fichas avançadas e combinações específicas podem ser acrescentadas depois, sem alterar as regras ou exigir IA."
    )
    items.forEach { (title, text) -> InfoCard(title, text) }
}
