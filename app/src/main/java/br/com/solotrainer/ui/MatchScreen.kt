package br.com.solotrainer.ui

import br.com.solotrainer.presentation.PendingResolutionExplanation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MatchScreen(model: TrainerViewModel, session: TrainingSession, guidance: Boolean, busy: Boolean) {
    val cardName = LocalCardNames.current
    val localized = LocalCardText.current
    val state = session.state
    val effect = state.effects.firstOrNull()
    val effectDraws = if (effect?.kind == "draw") effect.count else state.pendingEffectDraws
    val pending by model.decision.collectAsState()
    var confirmedAction by remember(state) { mutableStateOf<LegalAction?>(null) }
    var privateHandVisible by rememberSaveable { mutableStateOf(false) }
    var selectedCard by remember(state) { mutableStateOf<CardId?>(null) }
    var selectedPokemonId by remember(state) { mutableStateOf<String?>(null) }
    var selectedBenchSlot by remember(state) { mutableStateOf<Int?>(null) }
    var vacantBenchOnly by remember(state) { mutableStateOf(false) }
    var note by rememberSaveable(state.id) { mutableStateOf("") }
    var correct by remember { mutableStateOf(false) }
    var correctionState by remember { mutableStateOf<GameState?>(null) }
    var ending by remember { mutableStateOf<PlayerId?>(null) }
    var confusionCoin by remember(state) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(pending, confirmedAction) { confusionCoin = null }
    var conditionsDialog by remember { mutableStateOf(false) }
    var coinDialog by remember(state.id) { mutableStateOf(false) }
    val directHumanChoices = (if (state.realRules) model.engine.reportedHumanActions(state) else emptyList()) +
        (if (state.actingPlayer == PlayerId.HUMAN) model.engine.legalActions(state, state.actingPlayer) else emptyList())
    if (state.realRules && state.board(state.actingPlayer).knownDeckCount == null) InfoCard("Quantidade do deck desconhecida", "Informe a quantidade correta no painel antes de efeitos de compra. Não presuma o conteúdo nem a ordem das cartas.")
    val workspace = LocalMatchWorkspace.current
    // Keep the player's panel open across every state transition; only the player closes it.
    if (workspace == null) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 700.dp) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f)) { PhysicalTablePanel(PlayerId.HUMAN, state, onPokemonTap = if (state.actingPlayer == PlayerId.HUMAN && state.result == null) { pokemon -> selectedPokemonId = pokemon.instanceId } else null) }
            Box(Modifier.weight(1f)) { PhysicalTablePanel(PlayerId.BOT, state) }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PhysicalTablePanel(PlayerId.HUMAN, state, onPokemonTap = if (state.actingPlayer == PlayerId.HUMAN && state.result == null) { pokemon -> selectedPokemonId = pokemon.instanceId } else null); PhysicalTablePanel(PlayerId.BOT, state)
        }
    }
    } else {
        CompositionLocalProvider(LocalEmptyHumanBenchTap provides { slot ->
            selectedPokemonId=null;selectedBenchSlot=slot;vacantBenchOnly=true;workspace.showActions()
        }) {
            CompactBattleTable(state) { pokemon ->
                selectedBenchSlot=null;vacantBenchOnly=false;selectedPokemonId = pokemon.instanceId
                workspace.showActions()
            }
        }
    }
    state.result?.let { result -> InfoCard("Partida encerrada • ${result.winner?.label ?: "Sem vencedor"}", result.reason) }
    if (AutomaticRules.mismatch(state)) InfoCard("Regras automáticas indisponíveis para este estado", "Aguarde o carregamento e reabra a partida. Se a fonte alterou o texto reconhecido, inicie outra partida com os dados atuais; a regra antiga não será substituída durante uma jogada.")
    val focus = LocalMatchScroll.current
    val matchControls: @Composable () -> Unit = {
    AdaptiveMatchSections(primary = { if (workspace == null || workspace.panel == MatchPanel.ACTIONS) MatchActionArea {
    PendingResolutionExplanation.text(session,cardName)?.let { message ->
        Text(message,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary,
            modifier=Modifier.testTag("pending-resolution-reason"))
    }
    Text("Estádio: ${state.stadium?.let { "${cardName(it.cardId)} · ${it.owner.label}" } ?: "nenhum"}", style = MaterialTheme.typography.bodyMedium)
    if (state.virtualBot != null) BotConductionControls(model, session, pending, busy)
    state.ironDefense.forEach { (player, turns) ->
        val active = turns.count { it >= state.turn.number }
        if (active > 0) Text("Defensor Férreo • ${player.label}: redução de ${active * 30} no próximo turno adversário para seus Pokémon Metal.")
    }
    if (state.result == null && session.botAcknowledgement == null) {
        if (state.realRules && !state.humanHandCountKnown) {
            var count by remember { mutableStateOf("") }
            InfoCard("Retomada de partida anterior", "Informe apenas a quantidade atual de cartas na mão do jogador. As identidades continuam privadas; esta contagem será mantida pelos movimentos seguintes.")
            OutlinedTextField(count, { count = it }, label = { Text("Quantidade na mão do jogador") })
            ActionButton("Confirmar contagem pública", !busy && count.toIntOrNull() in 0..60) { model.apply(GameAction.ReportHumanHandCount(count.toInt())) }
        }
        else if (state.pendingManualEffect != null) InfoCard("Efeito pendente de validação", "${state.pendingManualEffect}\nDecisões bloqueadas. Corrija o painel quando necessário e descreva a resolução assistida abaixo.")
        else if (effect != null && effect.kind != "draw") {
            if (effect.kind == "coin" && effect.player == PlayerId.HUMAN && effect.sourceId == "nov:hammer") {
                InfoCard("Martelo Esmagador", "O aplicativo sorteará a moeda e aplicará o resultado automaticamente.")
                Button(onClick = { coinDialog = true }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("hammer-coin-open")) { Text("Jogar moeda do Martelo") }
            } else {
                if (effect.kind == "discard" && effect.player == PlayerId.HUMAN &&
                    !effect.optional && effect.count > 1) {
                    GroupedDiscardControls(state, model.engine, busy, model::discardPhysicalBatch)
                    Text("Também é possível descartar uma carta por vez nas ações disponíveis.",
                        style = MaterialTheme.typography.bodySmall)
                } else EffectControls(model, state, busy, modern = workspace != null)
            }
        }
        else if (state.prizesDue == 0 && state.board(state.actingPlayer).active == null) Text("Escolha e promova um novo Ativo do Banco antes de prosseguir.")
        else if (effect == null && state.betweenTurns && state.checkupPending && state.prizesDue == 0) CheckupControls(state, busy, model::resolveCheckupWithVirtualCoins)
        else if (state.prizesDue > 0 || state.turn.drawPending || effectDraws > 0) {
            val prize = state.prizesDue > 0
            val groupedDrawCount = if (effect?.kind == "draw" && effect.player == PlayerId.HUMAN)
                effect.count else if (state.actingPlayer == PlayerId.HUMAN && !state.turn.drawPending)
                state.pendingEffectDraws else 0
            if (!prize && groupedDrawCount in 2..60 &&
                (state.human.knownDeckCount ?: 0) >= groupedDrawCount) {
                Button(onClick = { model.drawPhysicalBatch(groupedDrawCount) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("grouped-draw")) {
                    Text("Comprei $groupedDrawCount cartas • confirmar uma vez")
                }
            }
            if (prize) Text("Pegue fisicamente ${state.prizesDue} Prêmio(s), registrando um por vez.")
            else Text(if (effectDraws > 0) "Compras por efeito pendentes: $effectDraws. Informe uma por vez; não são compras de início do turno." else "Compre uma carta no início do turno. O app não conhece a ordem do deck.")
            if (state.actingPlayer == PlayerId.BOT && (prize || state.bot.knownDeckCount != 0)) {
                Text("Identifique a carta do BOT após movê-la fisicamente para a mão:")
                CardCatalog.cardsFor(state, PlayerId.BOT).filter { model.engine.availableForBot(state, it.id) }.forEach { card ->
                    FilterChip(selectedCard == card.id, { selectedCard = card.id }, label = { Text(cardName(card.id)) })
                }
            }
            val valid = state.actingPlayer == PlayerId.HUMAN || selectedCard != null || (!prize && state.bot.knownDeckCount == 0)
            ActionButton(if (prize) "Confirmar Prêmio físico" else if (state.board(state.actingPlayer).knownDeckCount == 0) "Confirmar incapacidade de comprar" else "Confirmar compra física", valid && !busy) {
                focus?.afterAction(state)
                model.apply(if (prize) GameAction.TakePrize(if (state.actingPlayer == PlayerId.BOT) selectedCard else null)
                    else GameAction.RecordDraw(if (state.actingPlayer == PlayerId.BOT) selectedCard else null))
            }
        }
        val legal = model.engine.legalActions(state, state.actingPlayer)
        val humanChoices = (if (state.realRules) model.engine.reportedHumanActions(state) else emptyList()) +
            (if (state.actingPlayer == PlayerId.HUMAN) legal else emptyList())
        if (workspace == null && effect?.kind != "coin" && humanChoices.any { it.action !is GameAction.EndTurn } && !(effect?.kind == "counters" && effect.player == PlayerId.HUMAN)) MatchActionPicker(state, humanChoices, busy, selectedPokemonId, { selectedPokemonId = null }, directList = false) { focus?.afterAction(state); model.apply(it.action) }
        if (!state.realRules && state.actingPlayer == PlayerId.HUMAN && !state.turn.drawPending && state.prizesDue == 0 && state.pendingManualEffect == null && state.human.active != null) {
            Text("Cartas do jogador • declare somente ao jogar fisicamente")
            if (state.human.bench.size < 5) DemoCatalog.pokemon.forEach { card ->
                OutlinedButton(onClick = { confirmedAction = LegalAction("reported-basic", GameAction.ReportPlayBasic(card.id),
                    "Confirmo que possuo ${card.originalName} na mão física e a baixei no Banco. O app não conhece as outras cartas da mão.") }, enabled = !busy) { Text("Informar Básico: ${card.originalName}") }
            }
            if (!state.turn.energyAttached) (listOfNotNull(state.human.active) + state.human.bench).forEach { target ->
                OutlinedButton(onClick = { confirmedAction = LegalAction("reported-energy", GameAction.ReportAttachEnergy(target.instanceId),
                    "Confirmo que possuo Energia fictícia na mão e a liguei a ${CardCatalog.find(target.cardId)?.originalName} (${if (target == state.human.active) "Ativo" else "Banco"}).") }, enabled = !busy) { Text("Informar Energia em ${CardCatalog.find(target.cardId)?.originalName}") }
            }
        }
        if (state.actingPlayer == PlayerId.BOT && !session.botAutopilot) {
            ActionButton("Solicitar decisão BOT Offline", legal.isNotEmpty() && !busy && pending == null, model::requestDecision)
        }
        pending?.takeUnless { session.botAutopilot }?.let { decision ->
            BotActionCard(physicalDecisionInstruction(decision,LocalAndroidBenchLayout.current), decision.explanation.reason)
            val needsCoin = decision.action.action is GameAction.Attack && SpecialCondition.CONFUSED in (state.bot.active?.conditions ?: emptySet())
            if (needsCoin) Text("🪙 A moeda da Confusão será sorteada pelo aplicativo ao confirmar.")
            ActionButton(if (needsCoin) "Jogar moeda e confirmar ação" else "Executei fisicamente • confirmar ação",
                !busy, model::confirmDecision)
            TextButton(onClick = model::cancelDecision, enabled = !busy) { Text("Cancelar proposta") }
        }
    }
    } }, secondary = { if (workspace == null || workspace.panel == MatchPanel.TOOLS) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("Ajustes da mesa", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    if (state.result == null) {
        if (state.realRules) OutlinedButton(onClick = { correctionState = state }, enabled = !busy) { Text("Corrigir mesa") }
        OutlinedButton(onClick = { correct = true }, enabled = !busy && effect == null) { Text("Corrigir painel do jogador • com auditoria") }
        if (state.realRules && effect == null && !state.betweenTurns && state.prizesDue == 0) OutlinedButton(onClick = { conditionsDialog = true }, enabled = !busy) { Text("Informar condição especial • com motivo") }
        OutlinedTextField(note, { note = it }, label = { Text("Registro assistido / motivo / resolução") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        if (state.pendingManualEffect != null) ActionButton("Registrar resolução assistida e liberar turno", note.isNotBlank() && !busy) { model.resolveManual(note); note = "" }
        else OutlinedButton(onClick = { model.recordManual(note); note = "" }, enabled = note.isNotBlank() && !busy) { Text("Registrar efeito não suportado • bloquear decisões") }
        Text("Encerramento assistido (exige motivo no campo acima):", style = MaterialTheme.typography.bodySmall)
        PlayerId.entries.forEach { winner -> TextButton(onClick = { ending = winner }, enabled = note.isNotBlank() && !busy) { Text("Encerrar • vitória ${winner.label}") } }
    }
    } })
    if (workspace == null || workspace.panel == MatchPanel.TOOLS) {
    CollapsibleMatchSection("Informações do baralho e assistência") {
    Text("Treino livre • ${session.difficulty.label}. Cobertura limitada às regras implementadas, sem validação de formato competitivo.")
    if (guidance) Text("Execute e confirme os movimentos públicos. Mão e Prêmios do BOT são virtuais no autônomo; sua mão permanece privada.")
    if (state.virtualBot == null) {
        Toggle("Mostrar mão privada do BOT (${state.botPrivateHand.size})", privateHandVisible) { privateHandVisible = it }
        if (privateHandVisible) Text(state.botPrivateHand.groupingBy { it }.eachCount().entries.joinToString("\n") { (id, count) -> "$count ${cardName(id)}" })
    } else InfoCard("Baralho virtual do BOT", "Mão: ${state.botPrivateHand.size} carta(s) ocultas. Compras, buscas e Prêmios são controlados pelo app. " +
        if (session.botVirtual) "O campo é exibido na tela. Não é necessário movimentar um segundo deck físico." else "Mantenha as cartas fora de jogo no organizador; devolva ao organizador as cartas retornadas à mão ou ao baralho virtual.")
    Text(if (state.virtualBot != null) "Mão do jogador desconhecida. O decisor não recebe a ordem virtual nem as identidades dos Prêmios." else "Mão do jogador: desconhecida. Prêmios: apenas quantidades. Ordem dos decks: desconhecida.", style = MaterialTheme.typography.bodySmall)
    }
    MatchRandomControls(state,busy,model::rollD6,model::flipCoin)
    OutlinedButton(onClick = model::undo, enabled = session.undo.isNotEmpty() && !busy) { Text("Desfazer última ação confirmada") }
    Text("Ao desfazer, reverta também o movimento físico. O histórico mantém a auditoria.", style = MaterialTheme.typography.bodySmall)
    CollapsibleMatchSection("Partida e gerenciamento") { SessionActions(model, session, busy) }
    CollapsibleMatchSection("Histórico cronológico") {
    val time = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR")) }
    state.events.forEach { event ->
        val origin = when (event.origin) {
            InformationOrigin.USER_REPORTED -> "Informado pelo usuário"; InformationOrigin.ENGINE_VERIFIED -> if (state.realRules) "Verificado pelo motor selecionado" else "Verificado pelo motor fictício"; InformationOrigin.UNKNOWN -> "Desconhecido"
        }
        Text("${historyHeading(state,event)} · $origin\n${localized(event.description)}${event.correctionReason?.let { "\nMotivo: $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
    }
    }
    }
    }
    if (workspace == null) {
        matchControls()
    } else if (workspace.panel == MatchPanel.ACTIONS || workspace.panel == MatchPanel.TOOLS) {
        ModalBottomSheet(
            onDismissRequest = workspace::close,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            var otherControls by remember(state.id, workspace.panel) { mutableStateOf(false) }
            val modernActions = workspace.panel == MatchPanel.ACTIONS &&
                state.result == null && session.botAcknowledgement == null
            val needsResolution = state.effects.isNotEmpty() || state.pendingManualEffect != null ||
                state.board(state.actingPlayer).active == null ||
                state.prizesDue > 0 || state.turn.drawPending ||
                state.pendingEffectDraws > 0 || state.betweenTurns && state.checkupPending ||
                state.realRules && !state.humanHandCountKnown ||
                state.actingPlayer == PlayerId.BOT
            if (modernActions && !otherControls) {
                Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Minha jogada", style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary)
                    Box(Modifier.weight(1f)) {
                        DirectMatchActions(state, if(vacantBenchOnly && !needsResolution) directHumanChoices.filter{it.action is GameAction.ReportPlayBasic} else directHumanChoices, busy, selectedPokemonId.takeUnless { needsResolution },
                            { selectedPokemonId = null; selectedBenchSlot=null;vacantBenchOnly=false },
                            emptyBenchSlot=selectedBenchSlot.takeUnless { needsResolution },
                            placementOnly=vacantBenchOnly && !needsResolution,
                            selectBenchSlot={selectedBenchSlot=it;selectedPokemonId=null},
                            showResolutionTools = needsResolution,
                            resolutionContent = { matchControls() }
                        ) { chosen ->
                            focus?.afterAction(state)
                            model.apply(chosen.action,selectedBenchSlot.takeIf{chosen.action is GameAction.ReportPlayBasic})
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { otherControls = true },
                            modifier = Modifier.weight(1f).testTag("other-game-controls")) {
                            Text("Outras resoluções e controles")
                        }
                        OutlinedButton(onClick = workspace::close,
                            modifier = Modifier.weight(1f).testTag("return-to-board")) {
                            Text("Voltar à mesa")
                        }
                    }
                    if (state.actingPlayer == PlayerId.HUMAN) {
                        val canFinish = model.engine.legalActions(state, PlayerId.HUMAN)
                            .any { it.action is GameAction.EndTurn }
                        Button(onClick = {
                            workspace.close()
                            model.apply(GameAction.EndTurn)
                        }, enabled = canFinish && !busy,
                            modifier = Modifier.fillMaxWidth().testTag("sheet-end-turn")) {
                            Text("Encerrar turno • voltar à mesa")
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (modernActions) TextButton(onClick = { otherControls = false },
                            modifier = Modifier.weight(1f).testTag("back-fast-actions")) {
                            Text("Ações rápidas")
                        }
                        OutlinedButton(onClick = workspace::close,
                            modifier = Modifier.weight(1f).testTag("return-to-board")) {
                            Text("Voltar à mesa")
                        }
                    }
                    Text(if (workspace.panel == MatchPanel.ACTIONS) "Ações e resoluções" else "Controles e histórico",
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    if (workspace.panel == MatchPanel.TOOLS) matchControls()
                    else {
                        InfoCard("Controles adicionais",
                            "Para executar jogadas, habilidades e resoluções, volte às ações. Ajustes de mesa e histórico permanecem no botão Mais.")
                        MatchRandomControls(state, busy, model::rollD6, model::flipCoin)
                    }
                }
            }
        }
    }
    if (coinDialog) {
        val activeHammer = state.effects.firstOrNull()?.takeIf {
            it.kind == "coin" && it.player == PlayerId.HUMAN && it.sourceId == "nov:hammer"
        }
        val latest = state.events.lastOrNull { it.description.startsWith("Moeda virtual (Martelo Esmagador)") }
        AlertDialog(onDismissRequest = { coinDialog = false },
            title = { Text("Moeda do Martelo Esmagador") },
            text = {
                Text(latest?.description ?: "O aplicativo lançará a moeda. Não é necessário informar Cara ou Coroa.")
            },
            confirmButton = {
                TextButton(onClick = {
                    if (activeHammer != null) model.flipPendingEffectCoin() else coinDialog = false
                }, enabled = !busy, modifier = Modifier.testTag("hammer-coin-flip")) {
                    Text(if (activeHammer != null) "Jogar moeda" else "Concluído")
                }
            },
            dismissButton = { TextButton(onClick = { coinDialog = false }) { Text("Voltar à mesa") } })
    }
    confirmedAction?.let { action ->
        val needsCoin = action.action is GameAction.Attack && SpecialCondition.CONFUSED in (state.board(state.actingPlayer).active?.conditions ?: emptySet())
        AlertDialog(onDismissRequest = { confirmedAction = null }, title = { Text("Confirmar movimento físico") }, text = {
            Column { Text(localized(physicalActionInstruction(state,action.action,action.instruction,LocalAndroidBenchLayout.current))); if (needsCoin) Text("🪙 O aplicativo sorteará a moeda de Confusão ao confirmar.") }
        },
        confirmButton = { TextButton(onClick = {
            model.apply(action.action); confirmedAction = null
        }) { Text(if (needsCoin) "🪙 Jogar moeda e confirmar" else "Executei • confirmar") } },
        dismissButton = { TextButton(onClick = { confirmedAction = null }) { Text("Cancelar") } }) }
    ending?.let { winner -> AlertDialog(onDismissRequest = { ending = null }, title = { Text("Encerrar com vitória ${winner.label}?") }, text = { Text("Registro assistido, sem validação automática. Motivo: $note") },
        confirmButton = { TextButton(onClick = { model.finish(winner, note); ending = null }) { Text("Confirmar encerramento") } },
        dismissButton = { TextButton(onClick = { ending = null }) { Text("Cancelar") } }) }
    correctionState?.let { expected -> TableCorrectionDialog(expected, { correctionState = null }, remove = { player, instance, destination, reason ->
        model.removeTablePokemon(expected, player, instance, destination, reason); correctionState = null
    }) { player, instance, card, damage, reason ->
        model.correctTablePokemon(expected, player, instance, card, damage, reason); correctionState = null
    } }
    if (correct) CorrectionDialog(session, { correct = false }) { damage, energies, prizes, count, hand, reason -> model.correctBoard(damage, energies, prizes, count, reason, hand); correct = false }
    if (conditionsDialog) ConditionsDialog({ conditionsDialog = false }) { action -> model.apply(action); conditionsDialog = false }
}

@Composable
private fun CorrectionDialog(session: TrainingSession, dismiss: () -> Unit, confirm: (Int, Int, Int, Int?, Int, String) -> Unit) {
    val board = session.state.human
    var damage by remember { mutableStateOf((board.active?.damage ?: 0).toString()) }
    var energies by remember { mutableStateOf((board.active?.energies?.size ?: 0).toString()) }
    var prizes by remember { mutableStateOf(board.prizesRemaining.toString()) }
    var count by remember { mutableStateOf(board.knownDeckCount?.toString().orEmpty()) }
    var hand by remember { mutableStateOf(board.handCount.toString()) }
    var reason by remember { mutableStateOf("") }
    val draft = session.state.copy(human = board.copy(prizesRemaining = prizes.toIntOrNull() ?: board.prizesRemaining,
        handCount = hand.toIntOrNull() ?: board.handCount, knownDeckCount = count.toIntOrNull()))
    val total = CardAccounting.count(draft, PlayerId.HUMAN).total
    val valid = damage.toIntOrNull() in 0..1000 && energies.toIntOrNull() in 0..60 && prizes.toIntOrNull() in 0..6 && (count.isBlank() || count.toIntOrNull() in 0..60) && hand.toIntOrNull() in 0..60 && reason.isNotBlank() && (!session.state.realRules || total == null || total == 60)
    AlertDialog(onDismissRequest = dismiss, title = { Text("Correção assistida do jogador") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Não validada pelo motor. Use para reconciliar movimentos físicos do jogador. A mão permanece desconhecida.")
            OutlinedTextField(damage, { damage = it }, label = { Text("Dano no Ativo") })
            OutlinedTextField(energies, { energies = it }, label = { Text(if (session.state.realRules) "Contagem de Energias (tipos preservados)" else "Energias fictícias no Ativo") })
            OutlinedTextField(prizes, { prizes = it }, label = { Text("Prêmios restantes") })
            OutlinedTextField(count, { count = it }, label = { Text("Deck restante (vazio = desconhecido)") })
            OutlinedTextField(hand, { hand = it }, label = { Text("Quantidade na mão • sem identidades") })
            CardAccountingPanel(draft, PlayerId.HUMAN)
            OutlinedTextField(reason, { reason = it }, label = { Text("Motivo obrigatório") })
        }
    }, confirmButton = { TextButton(onClick = { confirm(damage.toInt(), energies.toInt(), prizes.toInt(), count.toIntOrNull(), hand.toInt(), reason) }, enabled = valid) { Text("Salvar correção auditada") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}
