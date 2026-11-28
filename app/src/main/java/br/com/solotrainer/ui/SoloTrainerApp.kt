package br.com.solotrainer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.solotrainer.data.TrainerPreferences
import br.com.solotrainer.BuildConfig
import br.com.solotrainer.domain.*
import kotlinx.coroutines.launch

internal val PlayerId.label: String get() = if (this == PlayerId.HUMAN) "Jogador" else "BOT"
internal val Difficulty.label: String get() = when (this) {
    Difficulty.APPRENTICE -> "Aprendiz"; Difficulty.INTERMEDIATE -> "Intermediário"; Difficulty.COMPETITIVE -> "Competitivo"
}
private val Screen.title: String get() = when (this) {
    Screen.HOME -> "Solo Trainer"; Screen.SETUP -> "Preparar treino"; Screen.DECKS -> "Meus decks"
    Screen.MATCH -> "Mesa física"; Screen.HISTORY -> "Histórico"; Screen.SETTINGS -> "Configurações"; Screen.RULES -> "Sobre e regras"
}

@Composable
fun SoloTrainerApp(model: TrainerViewModel) {
    val screen by model.screen.collectAsStateWithLifecycle()
    val preferences by model.preferences.collectAsStateWithLifecycle()
    val identities by model.identities.collectAsStateWithLifecycle()
    val decks by model.decks.collectAsStateWithLifecycle()
    val sessions by model.sessions.collectAsStateWithLifecycle()
    val active by model.active.collectAsStateWithLifecycle()
    val benchLayouts by model.benchLayouts.collectAsStateWithLifecycle()
    val benchLayout=remember(active?.state,benchLayouts){active?.state?.let(model::benchLayout)}
    val error by model.error.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val localizer = remember(identities, CardLanguage.PORTUGUESE) { CardTextLocalizer(identities, CardLanguage.PORTUGUESE) }
    key(screen, active?.state?.id.takeIf { screen == Screen.MATCH }) {
    val scrollState = rememberScrollState()
    val matchScroll = remember { MatchScroll(scrollState) }
    var previousTurn by remember { mutableStateOf(active?.state?.turn?.let { it.number to it.actor }) }
    var previousEnding by remember { mutableStateOf(active?.state?.let { it.betweenTurns || it.physicalBot?.phase == PhysicalPhase.CHECKUP } ?: false) }
    LaunchedEffect(active?.state, busy) {
        val state = active?.state ?: return@LaunchedEffect
        if (screen != Screen.MATCH) return@LaunchedEffect
        val turn = state.turn.number to state.turn.actor
        val ending = (state.betweenTurns && state.effects.isEmpty() && state.pendingEffectDraws == 0 && state.prizesDue == 0) || state.physicalBot?.phase == PhysicalPhase.CHECKUP
        val changedTurn = previousTurn != null && previousTurn != turn
        if (changedTurn || (ending && !previousEnding)) {
            matchScroll.source = null
            withFrameNanos { }
            scrollState.scrollTo(0)
        } else if (!busy && matchScroll.source != null && matchScroll.source != state) {
            matchScroll.source = null
            withFrameNanos { }; scrollState.scrollTo(matchScroll.actionTop.coerceAtMost(scrollState.maxValue))
        } else if (!busy && error != null) {
            matchScroll.source = null
        }
        previousTurn = turn; previousEnding = ending
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        withFrameNanos { }
        scrollState.scrollTo(0)
    }
    BackHandler(screen != Screen.HOME) { model.navigate(Screen.HOME) }
    TrainerTheme {
        MatchBackgroundMusic(
            active = screen == Screen.MATCH && active?.state?.result == null,
            enabled = preferences.musicEnabled,
            volumePercent = preferences.musicVolume
        )
        MatchOutcomeSound(
            sessionId = active?.state?.id,
            result = active?.state?.result,
            inMatch = screen == Screen.MATCH
        )
        CompositionLocalProvider(LocalAndroidBenchLayout provides benchLayout, LocalArtworkProvider provides { id -> identities[catalogKey(id)]?.providerId }, LocalMatchScroll provides matchScroll, LocalCardNames provides { id: CardId -> identities[catalogKey(id)]?.text(CardLanguage.PORTUGUESE)?.name ?: CardCatalog.label(id) },
            LocalCardText provides localizer::text,
            LocalCardDetails provides { id: CardId -> identities[catalogKey(id)]?.text(CardLanguage.PORTUGUESE)?.lines.orEmpty().map(localizer::text) }) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { insets ->
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
                if (screen == Screen.MATCH && active != null && active?.isRetiredGenerative != true && active?.state?.physicalBot == null) {
                    MatchWorkspace(model, active!!, preferences.guidance, busy) { model.navigate(Screen.HOME) }
                } else Column(Modifier.widthIn(max = if (screen == Screen.MATCH) 1200.dp else 840.dp).fillMaxWidth()
                    .testTag("screen-scroll").onGloballyPositioned { matchScroll.origin = it.positionInRoot().y }.verticalScroll(scrollState).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (screen != Screen.HOME && (screen != Screen.MATCH || active?.isRetiredGenerative == true)) TextButton(onClick = { model.navigate(Screen.HOME) }) { Text("Voltar ao início") }
                    if (screen == Screen.MATCH && active != null && active?.isRetiredGenerative != true) {
                        MatchClockBinding(model,active!!.state.id)
                        MatchTitle(active!!,{model.navigate(Screen.HOME)},clock={MatchClockDisplay(active!!,model::checkMatchTime){model.clockPreview(active!!)}})
                        if(active!!.state.result!=null && active!!.matchSeries!=null)SeriesEndControls(active!!,busy,model)
                    } else Text(screen.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("screen-title").semantics { heading() })
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    when (screen) {
                        Screen.HOME -> {
                            Text("Pokémon TCG · treino com cartas físicas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            InfoCard("Sua próxima batalha começa aqui", "Escolha BOT Autônomo para representar os movimentos na mesa, BOT Virtual para acompanhar o campo na tela com pausas Ciente, ou Solo Guiado para dois decks físicos com prioridades, dado e moeda.")
                            val progress = PhysicalProgress.summarize(sessions, preferences.difficulty)
                            if (progress.completed > 0) Text("Treinos neste nível: ${progress.wins} vitória(s), ${progress.losses} derrota(s), ${progress.draws} empate(s). ${progress.advice}")
                            ActionButton("Nova partida", !busy) { model.newMatchPreparation() }
                            val latest = sessions.firstOrNull { it.state.result == null }
                            ActionButton("Continuar partida", latest != null && !busy) { latest?.let { model.openSession(it.state.id) } }
                            listOf(Screen.DECKS, Screen.HISTORY, Screen.SETTINGS, Screen.RULES).forEach { destination ->
                                OutlinedButton(onClick = { model.navigate(destination) },
                                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(destination.title, style = MaterialTheme.typography.titleMedium)
                                        Text("›", style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                            InfoCard("Biblioteca pronta para treinar offline", "Os decks incluídos já têm referências, imagens em português e efeitos implementados. Outros decks podem ser importados. O autônomo exige cobertura integral; no Solo Guiado, você confere e resolve os efeitos fisicamente.")
                            Text("Versão ${BuildConfig.VERSION_NAME} · BOT estratégico Kotlin", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("App de fã não oficial, sem afiliação ou endosso da The Pokémon Company.", style = MaterialTheme.typography.bodySmall)
                        }
                        Screen.DECKS -> DeckScreen(model, decks, busy, CardLanguage.PORTUGUESE) { deck ->
                            model.editDeck(deck)
                            scope.launch { scrollState.animateScrollTo(0) }
                        }
                        Screen.SETUP -> SetupScreen(model, decks, preferences, busy)
                        Screen.MATCH -> active?.let { if (it.isRetiredGenerative) RetiredMatchScreen(model, it, busy) else if (it.state.physicalBot != null) PhysicalMatchScreen(model, it, identities, CardLanguage.PORTUGUESE, busy) else MatchScreen(model, it, preferences.guidance, busy) }
                        Screen.HISTORY -> {
                            SessionExchangeControls(model, sessions, busy)
                            if (sessions.isEmpty()) Text("Nenhuma partida registrada.")
                            sessions.forEach { session ->
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${session.humanDeck.name} × ${session.botDeckDisplayName}")
                                    Text(when { session.botVirtual -> "BOT Virtual"; session.state.ruleset == SoloGuidedTraining.RULESET -> "Solo Guiado"; session.state.virtualBot != null -> "BOT Autônomo"; else -> "Partida anterior" }, color = MaterialTheme.colorScheme.primary)
                                    Text("${session.difficulty.label} · turno ${session.state.turn.number} · ${session.state.result?.let { "Encerrada: ${it.reason}" } ?: "Em andamento"}")
                                    TextButton(onClick = { model.openSession(session.state.id) }, enabled = !busy) { Text("Abrir estado e histórico") }
                                    SessionActions(model, session, busy)
                                } }
                            }
                        }
                        Screen.SETTINGS -> {
                            Text("Preferências locais, salvas com DataStore.")
                            DifficultyOptions(preferences.difficulty, model::setDifficulty)
                            Toggle("Assistência pedagógica", preferences.guidance, model::setGuidance)
                            MusicSettings(preferences, model::setMusicEnabled, model::setMusicVolume)
                            Text("Idioma das cartas", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            Text("Cartas e imagens em português brasileiro. As imagens incluídas funcionam offline; novas imagens são guardadas quando houver conexão.")
                            val message by model.catalogMessage.collectAsStateWithLifecycle()
                            Text("${identities.size} identidades no catálogo offline. As duas línguas são solicitadas no download.")
                            OutlinedButton(onClick = model::syncSavedDecks, enabled = !busy) { Text("Atualizar cartas dos decks salvos") }
                            message?.let { Text(it) }
                            Text("Consultas manuais enviam apenas coleção/número das cartas para TCGdex. Não enviam partidas ou mãos. A internet é necessária para baixar ou atualizar; o que foi baixado continua disponível offline.")
                            InfoCard("Compilação automática de efeitos", "O app separa o texto em custos, condições e etapas, valida a sequência e prepara sua execução. Combinações suportadas, habilidades simples por turno e efeitos adicionais de ataques podem funcionar sem cadastrar cada carta. Uma cláusula desconhecida mantém a carta pendente. O cache estruturado funciona offline.")
                            InfoCard("BOT estratégico Kotlin", "Escolha Aprendiz, Intermediário ou Competitivo. Decisões locais, sem assinatura, chave ou serviço externo. As projeções usam apenas o campo público e recursos já conhecidos; não antecipam compras ocultas.")
                        }
                        Screen.RULES -> {
                            InfoCard("Cobertura selecionada", "As listas Mega Lucario, Dragapult e Dialga fornecidas, além do catálogo inicial e dos textos reconhecidos pelo compilador. Inclui custos, buscas, habilidades, proteção/redução de dano, ferramentas, Estádios, consultas ao topo, efeitos temporários, evolução e contadores no Banco. Outras cartas permanecem sujeitas à cobertura implementada.")
                            Text("Evolução, tipos de Energia, Fraqueza/Resistência, recuo, ataques selecionados, dano no próprio atacante, nocautes simultâneos e Prêmios têm transições específicas. Condições informadas e moedas físicas são resolvidas pelo Checape.")
                            Text("BOT Autônomo usa baralho virtual e exige efeitos implementados. Solo Guiado usa dois decks físicos identificados, com conferência e resolução dos efeitos pelo usuário. O reconhecimento local habilita automação somente de cartas integralmente compreendidas. Formato e rotação competitivos não são verificados.")
                            Text("O sistema controla a ordem sorteada, a mão e os Prêmios do BOT. O decisor recebe somente a mão própria e informações permitidas por cada efeito. A mão do jogador permanece desconhecida.")
                            Text("Mulligans do BOT são virtuais. Informe seus mulligans e compras extras físicas. Mantenha as 60 cartas do BOT organizadas e coloque na mesa apenas as cartas indicadas; Prêmios do BOT permanecem virtuais.")
                            Text("Referências, ferramentas e limitações estão no README. App de fã não oficial, sem endosso da The Pokémon Company.")
                            Text("Partidas antigas mantêm o fluxo original. O modo por tabela foi retirado da criação de novas partidas.")
                        }
                    }
                }
            }
        }
        }
    }
}
}

@Composable
private fun DeckScreen(model: TrainerViewModel, decks: List<Deck>, busy: Boolean, language: CardLanguage, edit: (Deck) -> Unit) {
    var central by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { central = !central }, enabled = !busy) { Text(if (central) "Fechar Central de Efeitos" else "Central de Efeitos") }
    BackHandler(central) { central = false }
    if (central) {
        model.effectCenter?.let { EffectCenterPanel(it, decks) }
        return
    }
    val text by model.deckText.collectAsStateWithLifecycle()
    val name by model.deckName.collectAsStateWithLifecycle()
    val preview by model.preview.collectAsStateWithLifecycle()
    val identities by model.identities.collectAsStateWithLifecycle()
    val message by model.catalogMessage.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<Deck?>(null) }
    Text("Cole listas Limitless/TCG Live e baixe as cartas para consulta offline. Para jogar com o BOT, as 60 cartas precisam ter identidades e efeitos suportados. A Central de Efeitos permite complementar cláusulas representáveis; mecânicas fora das capacidades atuais exigem atualização do motor.")
    OutlinedTextField(name, model::updateDeckName, label = { Text("Nome do deck") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(text, model::updateDeckText, label = { Text("Quantidade nome coleção número") },
        placeholder = { Text("4 Dreepy TWM 128\n2 Nome com espaços ABC 002") }, minLines = 5, maxLines = 12, modifier = Modifier.fillMaxWidth())
    ActionButton("Conferir importação", text.isNotBlank() && !busy, model::previewDeck)
    OutlinedButton(onClick = model::syncPreview, enabled = text.isNotBlank() && !busy) { Text("Consultar cartas online e salvar offline") }
    message?.let { Text(it) }
    preview?.let { value ->
        Text("${value.result.total} / 60 cartas; ${value.result.entries.filter { !it.card.identityResolved(identities) }.sumOf { it.quantity }} não resolvidas.")
        Text("${value.result.entries.filter { !it.card.validated }.sumOf { it.quantity }} cartas com efeitos pendentes no motor.")
        value.result.issues.forEach { Text("Linha ${it.line}: ${it.message}", color = MaterialTheme.colorScheme.error) }
        value.validation.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
        value.validation.pending.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        value.result.entries.forEach { CardReference(it, identities, language) }
    }
    ActionButton("Salvar deck local", !busy && text.isNotBlank() && name.isNotBlank(), model::saveDeck)
    TextButton(onClick = model::clearDeck) { Text("Limpar editor / criar outro deck") }
    OutlinedButton(onClick = model::loadReferenceList, enabled = !busy) { Text("Preencher exemplo real de treino (60)") }
    Text("O exemplo usa cartas reais do catálogo, sem otimização ou validação competitiva. Confira sua disponibilidade física antes de jogar.", style = MaterialTheme.typography.bodySmall)
    decks.forEach { deck ->
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(deck.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("${deck.total}/60 · ${if (deck.demonstration) "Fictício; somente partidas antigas" else if (CardCatalog.supports(deck)) "Disponível para BOT com baralho virtual" else "Regras ou validação pendentes"}")
            if (!deck.demonstration) {
                Text("${deck.entries.filter { it.card.identityResolved(identities) }.sumOf { it.quantity }}/${deck.total} cartas identificadas · ${deck.entries.filter { it.card.validated }.sumOf { it.quantity }}/${deck.total} com efeitos suportados")
                if (SoloGuidedTraining.ready(deck, identities)) Text("Disponível no Solo Guiado • efeitos resolvidos nas cartas físicas.", color = MaterialTheme.colorScheme.primary)
                val coverage = RulesCoverage.forDeck(deck)
                Text("Motor ${RulesCoverage.VERSION} · interpretador automático v${AutomaticRules.VERSION}")
                Text("${deck.entries.filter { it.card.automaticRule != null }.sumOf { it.quantity }} carta(s) com regras reconhecidas automaticamente")
                if (coverage.pending.isNotEmpty()) Text("Efeitos ainda não implementados: " + coverage.pending.joinToString { "${it.setCode} ${it.number}" })
                OutlinedButton(onClick = { model.syncDeck(deck) }, enabled = !busy) { Text("Baixar cartas deste deck") }
                var expanded by remember(deck.id) { mutableStateOf(false) }
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar cartas" else "Ver cartas e efeitos") }
                if (expanded) deck.entries.forEach { CardReference(it, identities, language) }
            }
            Text(CardCategory.entries.joinToString(" · ") { category ->
                "${when (category) { CardCategory.POKEMON -> "Pokémon"; CardCategory.TRAINER -> "Treinador"; CardCategory.ENERGY -> "Energia"; CardCategory.UNKNOWN -> "Não resolvidas" }}: ${deck.entries.filter { it.card.referenceCategory(identities) == category }.sumOf { it.quantity }}"
            })
            TextButton(onClick = { edit(deck) }, enabled = !busy && !deck.demonstration) { Text("Editar") }
            TextButton(onClick = { deleting = deck }, enabled = !busy) { Text("Excluir") }
        } }
    }
    deleting?.let { deck -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Excluir ${deck.name}?") },
        text = { Text("Partidas existentes preservam uma cópia do deck usado.") },
        confirmButton = { TextButton(onClick = { model.deleteDeck(deck); deleting = null }) { Text("Excluir deck") } },
        dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }) }
}

@Composable
internal fun Counter(label: String, value: Int, update: (Int) -> Unit) {
    Text("$label: $value")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { update(value - 1) }, enabled = value > 0) { Text("Diminuir") }
        OutlinedButton(onClick = { update(value + 1) }, enabled = value < 47) { Text("Aumentar") }
    }
}

@Composable
internal fun DifficultyOptions(selected: Difficulty, select: (Difficulty) -> Unit) {
    Text("Dificuldade", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    Difficulty.entries.forEach { FilterChip(it == selected, { select(it) }, label = { Text(it.label) }) }
}
@Composable
internal fun Toggle(label: String, selected: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).toggleable(value = selected, role = Role.Checkbox, onValueChange = change), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(selected, onCheckedChange = null)
        Text(label, modifier = Modifier.weight(1f))
    }
}
@Composable
internal fun ActionButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp), enabled = enabled) { Text(label) }
}
@Composable
internal fun InfoCard(title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(colors.surfaceContainerLow, colors.secondaryContainer)))
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primary)
        Text(body, color = colors.onSurfaceVariant)
    } }
}
