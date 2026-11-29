package br.com.solotrainer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.solotrainer.data.LocalTrainerRepository
import br.com.solotrainer.data.PreferencesRepository
import br.com.solotrainer.data.TrainerPreferences
import br.com.solotrainer.data.CardCatalogRepository
import br.com.solotrainer.data.KnowledgeRepository
import br.com.solotrainer.domain.effects.KnowledgeCardResolver
import br.com.solotrainer.domain.*
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Screen { HOME, SETUP, DECKS, MATCH, HISTORY, SETTINGS, RULES }
data class ImportPreview(val result: DeckImportResult, val validation: DeckValidation)
data class SetupForm(
    val trainingMode: TrainingMode = TrainingMode.AUTONOMOUS,
    val matchFormat: MatchFormat = MatchFormat.MD1,
    val seriesSource:TrainingSession?=null,
    val botActive: CardId? = null,
    val botBench: List<CardId> = emptyList(),
    val botHand: List<CardId> = emptyList(),
    val botMulligans: Int = 0,
    val botExtraDraws: Int = 0,
    val botAutopilot: Boolean = true,
    val virtualOpening: VirtualSessionSetup.Opening? = null,
    val humanMulligans: Int = 0,
    val humanDeckId: String? = null, val botDeckId: String? = null,
    val preparedBotDeckId:String?=null,
    val humanActive: CardId? = null,
    val first: PlayerId = PlayerId.HUMAN,
    val checked: Set<Int> = emptySet(),
    val humanExtraDraws: Int = 0,
    val humanBench: List<CardId> = emptyList(),
)
data class PendingDecision(val state: GameState, val action: LegalAction, val explanation: DecisionExplanation, val counterAllocation: Map<String, Int> = emptyMap())

class TrainerViewModel(private val repository: PreferencesRepository, private val local: LocalTrainerRepository,
    private val catalog: CardCatalogRepository, private val installPresets: suspend () -> Unit = {},
    private val knowledge: KnowledgeRepository? = null,
    private val cacheArtwork: suspend (List<CardIdentity>) -> Int = { 0 }) : ViewModel() {
    val effectCenter = knowledge?.let { EffectCenterController(local, catalog, it, viewModelScope) }
    private val currentScreen = MutableStateFlow(Screen.HOME)
    val screen = currentScreen.asStateFlow()
    private val errorState = MutableStateFlow<String?>(null)
    val error = errorState.asStateFlow()
    private val busyState = MutableStateFlow(false)
    val busy = busyState.asStateFlow()
    val preferences = repository.preferences.catch { report(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainerPreferences())
    private val recognitionCache = mutableMapOf<String, Pair<CardIdentity, AutomaticRules.Result>>()
    val identities = catalog.identities.map { refs ->
        recognitionCache.keys.retainAll(refs.keys)
        val automatic = refs.mapNotNull { (key, ref) ->
            // Translation/timestamp writes must not recompile every unchanged English rule.
            val input = ref.copy(portuguese = null, fetchedAt = 0, translationCheckedAt = null)
            val result = recognitionCache[key]?.takeIf { it.first == input }?.second
                ?: AutomaticRules.recognize(input).also { recognitionCache[key] = input to it }
            result.card
        }
        CardCatalog.installAutomatic(automatic, refs.mapValues { (_, ref) -> setOfNotNull(ref.english.name, ref.portuguese?.name) })
        refs
    }.flowOn(Dispatchers.Default).catch { report(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    private val catalogMessageState = MutableStateFlow<String?>(null)
    val catalogMessage = catalogMessageState.asStateFlow()
    private val activeKnowledge = knowledge?.active ?: flowOf(emptyList())
    val decks = combine(local.decks, identities, activeKnowledge) { list, refs, revisions ->
        list.filterNot(DeckLibrary::isRetired).map { KnowledgeCardResolver.resolve(it, refs, revisions) }
    }.flowOn(Dispatchers.Default).catch { report(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val matchClockRuntime=MatchClockRuntime()
    private var matchClockVisible=false
    private var clockNeedsSave=false
    fun clockPreview(session:TrainingSession)=matchClockRuntime.preview(session)
    fun setMatchClockVisible(visible:Boolean) {
        matchClockVisible=visible
        active.value?.let{matchClockRuntime.active(it,visible)}
        if(visible && !busyState.value && active.value?.let{BotConduction.status(it)==BotConduction.Status.READY}==true) {
            lastAutomaticAttempt=null;prepareAutomaticDecision()
        }
        if(!visible) {
            clockNeedsSave=true
            if(!busyState.value) work { flushMatchClock() }
        }
    }
    private suspend fun flushMatchClock() {
        clockNeedsSave=false
        val current=active.value ?: return
        val timed=MatchSeriesRules.reconcile(matchClockRuntime.checkpoint(current,current),System.currentTimeMillis())
        local.save(timed);activeState.value=timed
    }
    val benchLayouts=local.benchLayouts
    fun benchLayout(state:GameState)=local.benchLayout(state)
    val sessions = local.sessions.catch { report(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val input = MutableStateFlow("")
    val deckText = input.asStateFlow()
    private val nameInput = MutableStateFlow("")
    val deckName = nameInput.asStateFlow()
    private var editedDeck: String? = null
    private val previewState = MutableStateFlow<ImportPreview?>(null)
    val preview = previewState.asStateFlow()
    private val setupState = MutableStateFlow(SetupForm())
    val setup = setupState.asStateFlow()
    private val activeState = MutableStateFlow<TrainingSession?>(null)
    val active = activeState.asStateFlow()
    private val decisionState = MutableStateFlow<PendingDecision?>(null)
    val decision = decisionState.asStateFlow()
    val engine = TrainingRulesEngine()
    private val dice = D6()
    private val decisionProvider: BotDecisionProvider = KotlinStrategicBot(dice)
    private val physicalPolicy = PhysicalBotPolicy(dice)
    private val guidedPolicy = SoloGuidedPolicy()
    private val guidedCoin = VirtualCoin()
    private var lastAutomaticAttempt: Pair<String, GameState>? = null
    private var automaticTurn: Pair<String, Int>? = null
    private var automaticSteps = 0

    init {
        viewModelScope.launch { try { installPresets() } catch (error: CancellationException) { throw error } catch (error: Exception) { report(error) } }
        viewModelScope.launch {
            combine(activeState, currentScreen, busyState, identities) { session, screen, busy, _ ->
                session?.takeIf { screen == Screen.MATCH && !busy && BotConduction.status(it) == BotConduction.Status.READY }
            }.collect { session ->
                if (session != null && lastAutomaticAttempt != (session.state.id to session.state)) {
                    lastAutomaticAttempt = session.state.id to session.state
                    prepareAutomaticDecision()
                }
            }
        }
    }

    fun setBotAutopilot(enabled: Boolean) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.virtualBot != null && !session.isRetiredGenerative)
        lastAutomaticAttempt = null; automaticTurn = null; automaticSteps = 0
        val saved = session.copy(botAutopilot = enabled, botAutopilotPaused = false)
        local.save(saved); activeState.value = saved
    }
    fun pauseBotAutopilot(paused: Boolean) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAutopilot)
        if (!paused) { lastAutomaticAttempt = null; automaticSteps = 0 }
        val saved = session.copy(botAutopilotPaused = paused)
        local.save(saved); activeState.value = saved
    }
    private fun prepareAutomaticDecision() = work {
        var session = active.value ?: return@work
        if (currentScreen.value != Screen.MATCH || !matchClockVisible || BotConduction.status(session) != BotConduction.Status.READY) return@work
        try {
            val turn = session.state.id to session.state.turn.number
            if (automaticTurn != turn) { automaticTurn = turn; automaticSteps = 0 }
            require(automaticSteps++ < 128) { "Limite de condução deste turno atingido. Confira a mesa e retome para continuar." }
            val advanced = withContext(Dispatchers.Default) { SelectedRulesEngine(System::currentTimeMillis, ::id).advanceVirtual(session.state) }
            require(active.value?.state == session.state) { "A partida mudou durante a condução." }
            if (advanced != session.state) {
                val committed = SessionSetup.commit(session, advanced, System.currentTimeMillis())
                val combined = withVirtualSummary(session, committed,
                    "BOT resolveu uma etapa virtual de compra, busca ou outro efeito.", forcePause = false)
                persist(combined)
                if (combined.botAcknowledgement != null) return@work
                session = active.value!!
            }
            if (currentScreen.value != Screen.MATCH || !matchClockVisible || BotConduction.status(session) != BotConduction.Status.READY) return@work
            require(withContext(Dispatchers.Default) { engine.legalActions(session.state, PlayerId.BOT).isNotEmpty() }) {
                "Condução pausada: não há jogada disponível. Confira as informações ou resoluções pendentes na mesa."
            }
            proposeDecision(session, automatic = true)
            if (session.botVirtual && !(decision.value?.action?.action is GameAction.Attack && SpecialCondition.CONFUSED in session.state.bot.active?.conditions.orEmpty())) {
                executeDecision(null)
            }
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) {
            active.value?.takeIf { it.state.id == session.state.id }?.let {
                val paused = it.copy(botAutopilotPaused = true)
                local.save(paused); activeState.value = paused
            }
            throw error
        }
    }

    /** Spoken and displayed summaries contain only publicly declared BOT actions. */
    private fun publicBotMove(session: TrainingSession, pending: PendingDecision, after: GameState): String {
        val action = pending.action.action
        val publicName = if (action is GameAction.PlayTrainer) {
            val card = session.state.effectKnowledge?.lookup?.find(action.cardId) ?: CardCatalog.find(action.cardId)
            val kind = when {
                card?.supporter == true || card?.trainerKind.equals("Supporter", ignoreCase = true) || card?.trainerKind.equals("Apoiador", ignoreCase = true) -> "Apoiador"
                card?.trainerKind.equals("Stadium", ignoreCase = true) || card?.trainerKind.equals("Estádio", ignoreCase = true) -> "Estádio"
                else -> "Item"
            }
            "BOT jogou " + kind + " " + (card?.originalName ?: CardCatalog.label(action.cardId)) + ". "
        } else if (action is GameAction.UseStadium) {
            "BOT usou o efeito do Estádio " +
                (session.state.stadium?.cardId?.let(CardCatalog::label) ?: "em jogo") + ". "
        } else if (action is GameAction.RecordPeek) {
            return "BOT examinou uma carta privada. A identidade permanece oculta até que as regras exijam revelação."
        } else ""
        val observations = AndroidPublicActionHistory.describe(session.state, after, action, session.state.cardLookup,local.benchLayout(session.state),br.com.solotrainer.data.nextAndroidBenchLayout(session.state,after,local.benchLayout(session.state)))
        val description = when (action) {
            is GameAction.ResolveEffect -> "O BOT resolveu uma etapa do efeito da carta."
            GameAction.EndTurn -> "O BOT encerrou o turno."
            else -> if (publicName.isBlank() && observations.isBlank()) pending.action.instruction.take(750) else ""
        }
        return listOf(publicName.trim(), description, observations).filter { it.isNotBlank() }.joinToString("\n")
    }

    /** Turn batching is presentation only: every move is still executed and saved separately. */
    private fun withVirtualSummary(
        previous: TrainingSession, committed: TrainingSession, description: String, forcePause: Boolean
    ): TrainingSession {
        if (!previous.botVirtual) return committed
        if (previous.botStepByStep) return committed.copy(botAcknowledgement = description)
        val entries = (previous.botTurnNarration + description).takeLast(96)
        val current = committed.copy(botTurnNarration = entries)
        val status = BotConduction.status(current)
        val interrupt = forcePause || previous.state.human != current.state.human || current.state.result != null ||
            current.state.actingPlayer != PlayerId.BOT ||
            status == BotConduction.Status.INPUT_REQUIRED || status == BotConduction.Status.PAUSED
        val physical = PhysicalTurnChanges.summarize(previous.state.human, current.state.human, CardCatalog::label)
        val summary = if (interrupt) {
            "Resumo das jogadas do BOT:\n" +
                entries.mapIndexed { index, item -> (index + 1).toString() + ". " + item }.joinToString("\n") +
                (if (physical.isEmpty()) "" else "\n\nATUALIZE SUA MESA FÍSICA:\n" + physical.joinToString("\n")) +
                "\nConfira os efeitos na sua mesa física antes de continuar."
        } else null
        return current.copy(botTurnNarration = if (interrupt) emptyList() else entries, botAcknowledgement = summary)
    }

    fun setBotStepByStep(enabled: Boolean) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botVirtual)
        require(session.botAcknowledgement == null && session.botTurnNarration.isEmpty()) {
            "Conclua o resumo pendente antes de alterar a apresentação."
        }
        persist(session.copy(botStepByStep = enabled))
    }

    fun setBotVoiceNarration(enabled: Boolean) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botVirtual)
        persist(session.copy(botVoiceNarration = enabled))
    }

    fun navigate(screen: Screen) {
        if(screen!=Screen.MATCH && currentScreen.value==Screen.MATCH)setMatchClockVisible(false)
        if (currentScreen.value != screen) lastAutomaticAttempt = null
        currentScreen.value = screen; errorState.value = null
    }
    fun updateDeckText(text: String) { input.value = text; previewState.value = null }
    fun updateDeckName(text: String) { nameInput.value = text }
    fun previewDeck() {
        val result = DeckImporter.parse(input.value)
        previewState.value = ImportPreview(result, DeckValidator.validate(Deck("preview", nameInput.value, result.entries), identities.value))
    }
    fun syncPreview() = work {
        val result = DeckImporter.parse(input.value)
        require(result.issues.isEmpty() && result.entries.isNotEmpty()) { "Corrija as linhas da lista antes de consultar." }
        syncCatalog(result.entries.map { it.card.id }, false)
        previewDeck()
    }
    fun syncDeck(deck: Deck) = work { syncCatalog(deck.entries.map { it.card.id }, false) }
    fun syncSavedDecks() = work {
        val ids = decks.value.filterNot { it.demonstration }.flatMap { it.entries }.map { it.card.id }
        require(ids.isNotEmpty()) { "Salve uma lista de cartas reais antes de atualizar." }
        syncCatalog(ids, true)
    }
    private suspend fun syncCatalog(ids: List<CardId>, refresh: Boolean) {
        val result = catalog.sync(ids, refresh) { done, total -> catalogMessageState.value = "Consultando catálogo: $done / $total identidades…" }
        // Observe the committed cache before recalculating the import preview.
        identities.first { map -> ids.filterNot { it.setCode == "DEMO" }.distinctBy(::catalogKey).count { catalogKey(it) in map } >= result.available }
        catalogMessageState.value = "Preparando imagens em português para uso offline…"
        val references = ids.distinctBy(::catalogKey).mapNotNull { identities.value[catalogKey(it)] }
        val images = cacheArtwork(references)
        catalogMessageState.value = "$images / ${references.size} imagens em português disponíveis offline.\n" +
            "${result.available} / ${result.requested} identidades disponíveis offline. " +
            (if (result.messages.isEmpty()) "Consulta concluída." else result.messages.joinToString("\n")) +
            "\nReconhecimento automático local concluído: ${ids.distinctBy(::catalogKey).count { CardCatalog.find(it)?.validated == true }} carta(s) com regras disponíveis. Efeitos não reconhecidos integralmente permanecem pendentes."
    }
    fun editDeck(deck: Deck) {
        editedDeck = deck.id; nameInput.value = deck.name
        input.value = deck.entries.joinToString("\n") { "${it.quantity} ${it.card.originalName} ${it.card.id.setCode} ${it.card.id.number}" }
        previewState.value = null
    }
    fun clearDeck() { editedDeck = null; nameInput.value = ""; input.value = ""; previewState.value = null }
    fun saveDeck() = work {
        val result = DeckImporter.parse(input.value)
        require(nameInput.value.isNotBlank()) { "Informe o nome do deck." }
        require(result.issues.isEmpty() && result.entries.isNotEmpty()) { "Corrija a lista antes de salvar." }
        // Only the curated catalogue supplies metadata; imported flags/effects are never trusted.
        local.save(Deck(editedDeck ?: id(), nameInput.value.trim(), result.entries)); clearDeck()
    }
    fun deleteDeck(deck: Deck) = work { local.deleteDeck(deck.id); if (editedDeck == deck.id) clearDeck() }
    fun loadReferenceList() {
        clearDeck(); nameInput.value = "Treino livre - cartas selecionadas"; input.value = CardCatalog.referenceList; previewDeck()
    }
    fun setDifficulty(value: Difficulty) = work { repository.setDifficulty(value) }
    fun setMode(value: BotMode) = work { repository.setMode(value) }
    fun setGuidance(value: Boolean) = work { repository.setGuidance(value) }
    fun setMusicEnabled(value: Boolean) = work { repository.setMusicEnabled(value) }
    fun setMusicVolume(value: Int) = work { repository.setMusicVolume(value) }
    fun setCardLanguage(value: CardLanguage) = work { repository.setCardLanguage(value) }
    fun updateSetup(form: SetupForm) { setupState.value = form }
    fun checkMatchTime() {
        val session=active.value ?: return
        if(!MatchSeriesRules.deadlineReached(session,matchClockRuntime.preview(session)))return
        work {active.value?.let{persist(it)}}
    }
    fun newMatchPreparation() {if(setup.value.seriesSource!=null)setupState.value=SetupForm();navigate(Screen.SETUP)}
    fun prepareNextSeriesGame() = work {
        val source=active.value ?: error("Abra a série.")
        require(MatchSeriesRules.canContinue(source)){"Série encerrada ou próxima partida já preparada."}
        setupState.value=SetupForm(trainingMode=if(source.state.physicalBot!=null)TrainingMode.SOLO_GUIDED else if(source.botVirtual)TrainingMode.VIRTUAL else TrainingMode.AUTONOMOUS,
            matchFormat=MatchFormat.MD3,seriesSource=source,humanDeckId=source.humanDeck.id,botDeckId=source.botDeck.id,
            botAutopilot=source.botAutopilot,first=source.state.result?.winner?.opponent() ?: PlayerId.HUMAN)
        navigate(Screen.SETUP)
    }
    fun selectTrainingMode(mode: TrainingMode) {
        if (!busy.value && setup.value.seriesSource==null && setup.value.trainingMode != mode) setupState.value = SetupForm(trainingMode = mode)
    }
    fun prepareVirtualBot() = work {prepareVirtualOpening(setup.value)}
    fun selectRandomBot() = work {
        val form=setup.value.copy(trainingMode=TrainingMode.VIRTUAL,botDeckId=RandomOpponent.OPTION_ID,preparedBotDeckId=null,virtualOpening=null,checked=emptySet(),humanExtraDraws=0)
        setupState.value=form
        prepareVirtualOpening(form)
    }
    private suspend fun prepareVirtualOpening(form:SetupForm) {
        require(form.trainingMode != TrainingMode.SOLO_GUIDED)
        val bot = if(form.botDeckId==RandomOpponent.OPTION_ID)RandomOpponent.choose(decks.value,java.security.SecureRandom().nextLong()) else form.seriesSource?.botDeck ?: decks.value.firstOrNull { it.id == form.botDeckId } ?: error("Selecione o deck do BOT.")
        require(form.virtualOpening == null) { "A preparação já foi sorteada." }
        val revisions = knowledge?.current().orEmpty()
        val selected = listOfNotNull(form.seriesSource?.humanDeck ?: decks.value.firstOrNull { it.id == form.humanDeckId }, bot)
            .map { KnowledgeCardResolver.resolve(it, identities.value, revisions) }
        val opening = withContext(Dispatchers.Default) {
            val snapshot = SessionEffectKnowledge.capture(selected, identities.value)
            VirtualSessionSetup.opening(selected.last(), java.security.SecureRandom().nextLong(), snapshot)
        }
        setupState.value = form.copy(virtualOpening = opening,preparedBotDeckId=bot.id)
    }
    fun startGame() = work {
        require(preferences.value.mode == BotMode.OFFLINE) { "BOT com IA indisponível: nenhum backend configurado." }
        val form = setup.value
        val selectedHuman = form.seriesSource?.humanDeck ?: decks.value.firstOrNull { it.id == form.humanDeckId } ?: error("Selecione o deck do jogador.")
        val selectedBot = form.seriesSource?.botDeck ?: decks.value.firstOrNull { it.id == (if(form.botDeckId==RandomOpponent.OPTION_ID)form.preparedBotDeckId else form.botDeckId) } ?: error("Selecione o deck do BOT.")
        val revisions = if (form.trainingMode != TrainingMode.SOLO_GUIDED) knowledge?.current().orEmpty() else emptyList()
        val human = KnowledgeCardResolver.resolve(selectedHuman, identities.value, revisions)
        val bot = KnowledgeCardResolver.resolve(selectedBot, identities.value, revisions)
        val now = System.currentTimeMillis()
        if (form.trainingMode == TrainingMode.SOLO_GUIDED) {
            val session = withContext(Dispatchers.Default) { SoloGuidedTraining.create(id(), human, bot, identities.value,
                form.seriesSource?.difficulty ?: preferences.value.difficulty, form.first, form.humanActive ?: error("Informe seu Ativo."),
                form.botActive ?: error("Informe o Ativo do BOT."), form.botHand, form.checked, now,
                form.humanMulligans, form.botMulligans, form.humanExtraDraws, form.botExtraDraws, form.humanBench, form.botBench) }
            val prepared=if(form.seriesSource!=null)local.saveSeriesNext(form.seriesSource.state.id,session) else MatchSeriesRules.configure(session,form.matchFormat).also{local.save(it)}
            activeState.value=prepared;decisionState.value=null
            setupState.value = SetupForm(trainingMode = TrainingMode.SOLO_GUIDED); navigate(Screen.MATCH)
            return@work
        }
        form.virtualOpening?.knowledge?.let { frozen ->
            require((human.entries + bot.entries).all { entry -> frozen.lookup.find(entry.card.id)?.let {
                it.copy(id = entry.card.id, originalName = entry.card.originalName) == entry.card
            } ?: true }) { "O conhecimento mudou após a preparação. Volte à preparação e sorteie novamente antes de iniciar." }
        }
        val session = withContext(Dispatchers.Default) { VirtualSessionSetup.create(id(), human, bot, form.seriesSource?.difficulty ?: preferences.value.difficulty, form.first,
            form.humanActive ?: error("Informe o Ativo do jogador."), form.humanBench,
            form.virtualOpening ?: error("Prepare o baralho virtual do BOT."), form.checked, now, form.humanMulligans, form.humanExtraDraws,
            SessionEffectKnowledge.capture(listOf(human, bot), identities.value, form.virtualOpening?.knowledge)) }
        val configured = session.copy(botDeckHidden=form.botDeckId==RandomOpponent.OPTION_ID,botStrategy = BotStrategyConfig.forDeck(session.botDeck), botAutopilot = form.botAutopilot || form.trainingMode == TrainingMode.VIRTUAL, botVirtual = form.trainingMode == TrainingMode.VIRTUAL)
        val ready = configured.copy(state = withContext(Dispatchers.Default) { SelectedRulesEngine(System::currentTimeMillis, ::id).advanceVirtual(configured.state) })
        VirtualBot.validate(ready.state)
        val prepared=if(form.seriesSource!=null)local.saveSeriesNext(form.seriesSource.state.id,ready) else MatchSeriesRules.configure(ready,form.matchFormat).also{local.save(it)}
        activeState.value=prepared;decisionState.value=null
        setupState.value = SetupForm(); navigate(Screen.MATCH)
    }
    /** Transfers use the same typed snapshot on Android and Desktop; never overwrite a conflict. */
    fun importPortableSession(session: TrainingSession) = work {
        withContext(Dispatchers.Default) { SessionTransfer.validate(session) }
        val existing = local.find(session.state.id)
        require(existing == null || existing == session) { "Conflito: já existe outra revisão desta partida. A versão local foi preservada." }
        if (existing == null) local.save(session)
    }

    fun openSession(id: String) = work {
        val session = local.find(id) ?: error("Partida não encontrada.")
        activeState.value = session
        decisionState.value = session.pendingBotChoice?.takeUnless { session.isRetiredGenerative }?.let { saved ->
            engine.legalActions(session.state, PlayerId.BOT).singleOrNull { it.id == saved.actionId }
                ?.let { PendingDecision(session.state,
                    if (saved.counterAllocation.isEmpty()) it else it.copy(instruction = DamageCounterAllocation.describe(session.state, saved.counterAllocation)),
                    saved.explanation, saved.counterAllocation) }
        }
        navigate(Screen.MATCH)
    }
    fun apply(action: GameAction, benchSlot: Int? = null) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima ação." }
        if(MatchSeriesRules.deadlineReached(session,matchClockRuntime.preview(session))) {persist(session);return@work}
        if(benchSlot!=null) {
            require(action is GameAction.ReportPlayBasic && session.state.actingPlayer==PlayerId.HUMAN) { "Escolha um Pokémon Básico para a vaga." }
            require(benchSlot in 0 until RulesSupport.benchLimit(session.state,PlayerId.HUMAN) && benchSlot !in local.benchLayout(session.state).human.values) { "A posição escolhida já está ocupada ou não está disponível." }
        }
        val confused = action is GameAction.Attack &&
            SpecialCondition.CONFUSED in session.state.board(session.state.actingPlayer).active?.conditions.orEmpty()
        if (confused) {
            val face = guidedCoin.flip()
            val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
                InformationOrigin.ENGINE_VERIFIED,
                "Moeda virtual (Confusão): ${face.label}. Sorteada pelo aplicativo.")
            applyAndSave(session, (action as GameAction.Attack).copy(confusionHeads = face == CoinFace.HEADS),
                session.state.copy(events = session.state.events + event))
        } else applyAndSave(session, action, benchSlot=benchSlot)
    }

    /** Multiple physical draws/discards are validated in sequence and saved once for undo. */
    fun drawPhysicalBatch(count: Int) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima ação." }
        val result = withContext(Dispatchers.Default) {
            GroupedPhysicalExecution.drawHuman(engine, session.state, count)
        }
        persistBatch(session, result)
    }

    fun discardPhysicalBatch(actions: List<GameAction.ResolveEffect>) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima ação." }
        val result = withContext(Dispatchers.Default) {
            GroupedPhysicalExecution.discardHuman(engine, session.state, actions)
        }
        persistBatch(session, result)
    }

    private suspend fun persistBatch(session: TrainingSession, result: ApplyResult) {
        require(active.value?.state == session.state) { "A mesa mudou; confira e repita a operação." }
        when (result) {
            is ApplyResult.Applied -> persist(SessionSetup.commit(session, result.state, System.currentTimeMillis()))
            is ApplyResult.Rejected -> error(result.reason)
            is ApplyResult.PendingValidation -> error(result.reason)
        }
    }
    fun acknowledgeBot() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botVirtual && session.botAcknowledgement != null)
        lastAutomaticAttempt = null
        persist(session.copy(botAcknowledgement = null))
    }
    fun allocateDamageCounters(amounts: Map<String, Int>) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null && session.state.actingPlayer == PlayerId.HUMAN)
        when (val result = withContext(Dispatchers.Default) { DamageCounterAllocation.apply(session.state, amounts, engine) }) {
            is ApplyResult.Applied -> persist(SessionSetup.commit(session, result.state, System.currentTimeMillis()))
            is ApplyResult.Rejected -> error(result.reason)
            is ApplyResult.PendingValidation -> error(result.reason)
        }
    }
    private suspend fun applyAndSave(session: TrainingSession, action: GameAction, inputState: GameState = session.state, acknowledgeBot: Boolean = false, benchSlot: Int? = null) {
        require(!session.isRetiredGenerative) { "Partida experimental disponível apenas como arquivo." }
        when (val result = withContext(Dispatchers.Default) { ConfirmedActionExecution.apply(engine, inputState, action) }) {
            is ApplyResult.Applied -> {
                val executed=if(action is GameAction.ReportPlayBasic) {
                    val beforeLayout=local.benchLayout(inputState)
                    var afterLayout=br.com.solotrainer.data.nextAndroidBenchLayout(inputState,result.state,beforeLayout)
                    if(benchSlot!=null) {
                        val added=result.state.human.bench.single { p -> inputState.human.bench.none{it.instanceId==p.instanceId} }
                        afterLayout=afterLayout.copy(human=afterLayout.human+(added.instanceId to benchSlot))
                    }
                    val compact=PublicActionHistory.describe(inputState,result.state,action,inputState.cardLookup)
                    val physical=AndroidPublicActionHistory.describe(inputState,result.state,action,inputState.cardLookup,beforeLayout,afterLayout)
                    result.state.copy(events=result.state.events.mapIndexed{index,event->
                        if(index>=inputState.events.size && compact.isNotBlank() && event.description.endsWith(compact))
                            event.copy(description=event.description.removeSuffix(compact)+physical) else event
                    })
                } else result.state
                val committed = SessionSetup.commit(session, executed, System.currentTimeMillis())
                val decision = decisionState.value
                val saved = if (session.botVirtual && acknowledgeBot && decision != null)
                    withVirtualSummary(session, committed, publicBotMove(session, decision, committed.state),
                        forcePause = action is GameAction.Attack || action is GameAction.ResolveCheckup ||
                            committed.state.pendingManualEffect != null)
                else committed
                val placement=benchSlot?.let { slot ->
                    val added=saved.state.human.bench.single { p -> session.state.human.bench.none{it.instanceId==p.instanceId} }
                    added.instanceId to slot
                }
                persist(saved,placement)
            }
            is ApplyResult.Rejected -> error(result.reason)
            is ApplyResult.PendingValidation -> error(result.reason)
        }
    }
    fun requestDecision() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima decisão." }
        proposeDecision(session)
    }
    private suspend fun proposeDecision(session: TrainingSession, automatic: Boolean = false) {
        require(!session.isRetiredGenerative) { "Partida experimental disponível apenas como arquivo." }
        require(session.state.actingPlayer == PlayerId.BOT) { "Aguarde a ação do BOT." }
        val (actions, result) = withContext(Dispatchers.Default) {
            val actions = engine.legalActions(session.state, PlayerId.BOT)
            val request = BotDecisionRequest(BotViewProjector.project(session.state), actions, session.difficulty,
                session.state.botDecisionHistory.takeLast(32), session.botStrategy ?: BotStrategyConfig.forDeck(session.botDeck),policyVersion=session.botPolicyVersion)
            actions to decisionProvider.decide(request)
        }
        require(active.value?.state == session.state) { "A partida mudou durante a avaliação; solicite uma nova decisão." }
        if (automatic && currentScreen.value != Screen.MATCH) return
        val explanation = when (result) {
            is BotDecisionResult.Selected -> result.explanation
            is BotDecisionResult.Unavailable -> error(result.reason)
        }
        require(actions.count { it.id == explanation.actionId } == 1) { "O provedor retornou uma ação inexistente; decisão rejeitada." }
        val stillLegal = withContext(Dispatchers.Default) { engine.legalActions(session.state, PlayerId.BOT).any { it.id == explanation.actionId } }
        require(stillLegal && active.value?.state == session.state) { "A ação deixou de ser legal." }
        val first = actions.single { it.id == explanation.actionId }
        val allocation = if (session.state.effects.firstOrNull()?.kind == "counters") withContext(Dispatchers.Default) {
            val amounts = linkedMapOf<String, Int>()
            var predicted = session.state
            val count = predicted.effects.first().count
            require(count in 1..60)
            repeat(count) { index ->
                val legal = engine.legalActions(predicted, PlayerId.BOT)
                val selected = if (index == 0) first else {
                    val request = BotDecisionRequest(BotViewProjector.project(predicted), legal, session.difficulty,
                        predicted.botDecisionHistory.takeLast(32), session.botStrategy ?: BotStrategyConfig.forDeck(session.botDeck),policyVersion=session.botPolicyVersion)
                    val result = decisionProvider.decide(request) as? BotDecisionResult.Selected ?: error("Não foi possível planejar a distribuição.")
                    legal.singleOrNull { it.id == result.explanation.actionId } ?: error("Identificador inválido na distribuição.")
                }
                val target = (selected.action as? GameAction.ResolveEffect)?.targetId ?: error("Alvo inválido na distribuição.")
                amounts[target] = (amounts[target] ?: 0) + 1
                predicted = (engine.apply(predicted, selected.action) as? ApplyResult.Applied)?.state ?: error("Distribuição deixou de ser legal.")
            }
            amounts.toMap()
        } else emptyMap()
        val instruction = if (allocation.isEmpty()) first else first.copy(instruction = DamageCounterAllocation.describe(session.state, allocation))
        val saved = session.copy(pendingBotChoice = PendingBotChoice(explanation.actionId, explanation, allocation))
        local.save(saved); activeState.value = saved
        decisionState.value = PendingDecision(session.state, instruction, explanation, allocation)
    }
    fun cancelDecision() = work {
        val session = active.value ?: error("Abra uma partida.")
        persist(session.copy(pendingBotChoice = null, botAutopilotPaused = session.botAutopilot || session.botAutopilotPaused))
    }
    fun confirmDecision() = confirmDecisionWithCoin(null)
    fun confirmDecisionWithCoin(confusionHeads: Boolean?) = work { executeDecision(confusionHeads) }
    private suspend fun executeDecision(confusionHeads: Boolean?) {
        val pending = decision.value ?: error("Solicite uma decisão primeiro.")
        val session = active.value ?: error("Abra uma partida.")
        require(!session.botAutopilot || !session.botAutopilotPaused) { "Retome a condução antes de confirmar a jogada." }
        require(session.state == pending.state) { "O estado mudou; solicite nova decisão." }
        require(engine.legalActions(session.state, PlayerId.BOT).any { it.id == pending.action.id && it.action == pending.action.action }) { "A decisão deixou de ser legal." }
        val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(), InformationOrigin.ENGINE_VERIFIED,
            "Decisão BOT confirmada: ${pending.explanation.reason}")
        val botConfused = pending.action.action is GameAction.Attack &&
            SpecialCondition.CONFUSED in session.state.bot.active?.conditions.orEmpty()
        val coin = if (botConfused) guidedCoin.flip() else null
        val action = pending.action.action.let {
            if (it is GameAction.Attack && botConfused) it.copy(confusionHeads = coin == CoinFace.HEADS) else it
        }
        val coinEvent = coin?.let { GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
            InformationOrigin.ENGINE_VERIFIED,
            "Moeda virtual (Confusão do BOT): ${it.label}. Sorteada pelo aplicativo.") }
        if (pending.counterAllocation.isNotEmpty()) {
            val result = withContext(Dispatchers.Default) { DamageCounterAllocation.apply(session.state, pending.counterAllocation, engine) }
            require(result is ApplyResult.Applied) { "Distribuição inválida; nenhuma alteração foi salva." }
            val committed = SessionSetup.commit(session, result.state.copy(events = result.state.events + event), System.currentTimeMillis())
            persist(withVirtualSummary(session, committed, publicBotMove(session, pending, committed.state), forcePause = true))
            return
        }
        // Apply the audited input, but retain the original session as the undo snapshot.
        applyAndSave(session, action, session.state.copy(events = session.state.events + event + listOfNotNull(coinEvent),
            botDecisionHistory = (session.state.botDecisionHistory + BotDecisionRecord.from(session.state.turn.number, action)).takeLast(64)), acknowledgeBot = true)
    }
    fun undo() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.matchSeries?.nextSessionId==null){"A próxima partida da série já começou; o resultado anterior foi preservado."}
        persist(SessionSetup.undo(session, System.currentTimeMillis()).let {
            it.copy(botAutopilotPaused = it.botAutopilot || it.botAutopilotPaused)
        })
    }
    private suspend fun physicalChange(description: String, change: (GameState) -> GameState) {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.physicalBot != null && session.state.result == null)
        commitEvent(session, description, changed = change(session.state))
    }
    fun requestPhysicalDecision() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.ruleset != SoloGuidedTraining.RULESET) { "Use as opções conferidas do Solo Guiado." }
        val changed = PhysicalTraining.propose(session.state, identities.value, session.difficulty, physicalPolicy)
        val proposal = requireNotNull(changed.physicalBot?.proposal)
        commitEvent(session, "Proposta por prioridades e D6: ${proposal.instruction} ${proposal.reason}", changed = changed)
    }
    fun requestGuidedDecision(approved: Set<String>, obvious: Set<String>) = work {
        val session = active.value ?: error("Abra uma partida.")
        val changed = withContext(Dispatchers.Default) {
            SoloGuidedTraining.propose(session.state, identities.value, session.difficulty, approved, obvious, guidedPolicy)
        }
        require(active.value?.state == session.state) { "A mesa mudou; confira novamente." }
        val proposal = changed.physicalBot!!.proposal!!
        commitEvent(session, "Solo Guiado • ${proposal.instruction} ${proposal.reason}", changed = changed)
    }
    /** Central RNG: all attack, Trainer and Ability coins use one audited native path. */
    fun flipPendingEffectCoin() = work {
        val session = active.value ?: error("Abra uma partida.")
        val step = session.state.effects.firstOrNull()
        require(step?.kind == "coin" && session.botAcknowledgement == null) {
            "Não existe lançamento de moeda pendente."
        }
        val native=withContext(Dispatchers.Default){engine.legalActions(session.state,session.state.actingPlayer).singleOrNull{
            (it.action as? GameAction.ResolveEffect)?.option=="flip"
        }}
        if(native!=null){
            applyAndSave(session,native.action)
            return@work
        }
        val face = guidedCoin.flip()
        val outcome = if (face == CoinFace.HEADS) "heads" else "tails"
        val description = when (step.sourceId?.substringAfter("nov:")?.substringBefore(':')) {
            "hammer" -> "Martelo Esmagador"
            "dig-shield" -> "Proteção do ataque"
            "crunch-coin" -> "Descarte de Energia"
            "imitate-opponent" -> "Cópia de ataque"
            else -> "Efeito de carta (moedas restantes: ${step.count})"
        }
        val audit = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
            InformationOrigin.ENGINE_VERIFIED,
            "Moeda virtual (${description}): ${face.label}. Resultado sorteado e aplicado pelo aplicativo.")
        applyAndSave(session, GameAction.ResolveEffect(option = outcome),
            session.state.copy(events = session.state.events + audit))
    }

    fun flipPendingHammerCoin() = flipPendingEffectCoin()

    /** Samples each required checkup coin independently, in one undoable move. */
    fun resolveCheckupWithVirtualCoins() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme a ação anterior." }
        require(session.state.betweenTurns && session.state.checkupPending) { "Checape não disponível." }
        val keys = RulesSupport.checkupCoins(session.state)
        val outcomes = keys.associateWith { guidedCoin.flip() == CoinFace.HEADS }
        applyAndSave(session, GameAction.ResolveCheckup(outcomes))
    }

    fun flipGuidedCoin() = flipCoin()
    fun flipCoin() {
        if(active.value?.state?.effects?.firstOrNull()?.kind=="coin")flipPendingEffectCoin() else recordFreeCoin()
    }
    private fun recordFreeCoin() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.result == null) { "A partida já foi encerrada." }
        commitEvent(session, "Moeda virtual: ${guidedCoin.flip().label}. Sorteio livre; nenhum movimento ou efeito aplicado automaticamente.")
    }
    fun skipPhysicalDecision(reason: String) = work {
        require(reason.isNotBlank()) { "Informe por que a proposta não pode ser executada." }
        physicalChange("Proposta física descartada: ${reason.trim()}") { PhysicalTraining.skip(it) }
    }
    fun confirmPhysicalDecision() = work {
        val session = active.value ?: error("Abra uma partida.")
        physicalChange("Movimento físico do BOT confirmado. Custos e efeitos conferidos pelo usuário; atualize a mesa antes de prosseguir.") {
            val confirmed = PhysicalTraining.confirm(it, identities.value, session.difficulty)
            val proposal = it.physicalBot?.proposal
            val cardId = proposal?.cardId
            if(it.turn.actor == PlayerId.BOT && proposal?.move == PhysicalMove.TRAINER && cardId != null)
                PublicItemHistory.recordPhysical(confirmed.copy(botDecisionHistory=(it.botDecisionHistory + BotDecisionRecord(it.turn.number,"trainer",cardId,proposal.targetId)).takeLast(64)),
                    PlayerId.BOT,PhysicalBotView.project(it,identities.value).card(cardId),it.turn.number)
            else confirmed
        }
    }
    fun recordPhysicalHumanItem(cardId: CardId) = work {
        val session=active.value ?: error("Abra uma partida.")
        val card=session.humanDeck.entries.firstOrNull { catalogKey(it.card.id)==catalogKey(cardId) }?.card
            ?: error("Escolha um Item do seu deck.")
        val reference=PhysicalCard.from(card,identities.value)
        require(reference.category==CardCategory.TRAINER && reference.trainerKind=="Item") { "A carta precisa ser um Item identificado." }
        physicalChange("Item jogado fisicamente: ${identities.value[catalogKey(cardId)]?.portuguese?.name ?: card.originalName}. Registro público; movimentações conferidas na mesa física.") { state ->
            require(state.turn.actor==PlayerId.HUMAN && state.physicalBot?.phase==PhysicalPhase.ACTIONS && state.physicalBot?.pendingResolution==null)
            PublicItemHistory.recordPhysical(state,PlayerId.HUMAN,reference,state.turn.number)
        }
    }
    fun physicalDraw(card: CardId?) = work {
        physicalChange("Compra física inicial informada; nenhuma identidade humana registrada.") { PhysicalTraining.draw(it, card) }
    }
    fun acknowledgePhysical(note: String) = work {
        physicalChange("Resolução física: ${note.trim()}. Efeito não certificado pelo motor.") { PhysicalTraining.acknowledge(it, note) }
    }
    fun endPhysicalHumanTurn(note: String) = work {
        require(note.isNotBlank()) { "Descreva o fim do turno físico." }
        physicalChange("Jogador encerrou seu turno físico: ${note.trim()}") { PhysicalTraining.endHuman(it) }
    }
    fun nextPhysicalTurn(note: String) = work {
        require(note.isNotBlank()) { "Confira Checape, nocautes, Prêmios e promoções físicos." }
        physicalChange("Checape, Prêmios e promoções físicos conferidos: ${note.trim()}") { PhysicalTraining.nextTurn(it) }
    }
    fun updatePhysicalBoard(player: PlayerId, board: PlayerBoard, botHand: List<CardId>?, reason: String) = work {
        require(reason.isNotBlank()) { "Descreva o movimento ou o motivo da atualização." }
        physicalChange("Mesa física atualizada • ${player.label}: ${reason.trim()}. Proposta anterior cancelada.") {
            PhysicalTraining.updateBoard(it, player, board, botHand).also { changed -> CardAccounting.requireComplete(changed, player) }
        }
    }
    fun reconsiderPhysical(note: String) = work {
        require(note.isNotBlank()) { "Informe a exceção ou mudança nas cartas físicas." }
        physicalChange("Opções físicas reconsideradas: ${note.trim()}. Confira os usos anteriores das habilidades no histórico.") {
            val bot = requireNotNull(it.physicalBot)
            require(bot.pendingResolution == null)
            it.copy(physicalBot = bot.copy(proposal = null, excluded = emptySet(),
                usedAbilities = if (bot.soloGuided != null) bot.usedAbilities else emptySet()))
        }
    }
    fun finishPhysicalDraw(note: String) = work {
        require(note.isNotBlank()) { "Informe o acordo de empate ou interrupção." }
        physicalChange("Treino interrompido por acordo: ${note.trim()}. Sem vitória oficial inferida.") {
            it.copy(result = GameResult(null, "Empate/interrupção por acordo: ${note.trim()}"))
        }
    }
    fun updatePhysicalStadium(card: CardId?, owner: PlayerId, reason: String) = work {
        require(reason.isNotBlank()) { "Descreva a alteração do Estádio." }
        physicalChange("Estádio físico atualizado: ${reason.trim()}. Novo Estádio retirado da mão; anterior enviado ao descarte do dono, sem duplicar as contagens.") { state ->
            val changed = PhysicalTraining.updateStadium(state, card, owner, identities.value)
            val balanced = CardAccounting.correctedStadium(state, changed.stadium)
            changed.copy(human = balanced.human, bot = balanced.bot, botPrivateHand = balanced.botPrivateHand)
        }
    }
    fun rollD6() = work {
        val session = active.value ?: error("Abra uma partida.")
        commitEvent(session, "D6 virtual: ${dice.roll()}. Nenhum efeito de carta aplicado automaticamente.")
    }
    fun recordManual(reason: String) = work {
        require(reason.isNotBlank()) { "Descreva o registro assistido." }
        val session = active.value ?: error("Abra uma partida.")
        commitEvent(session, "Efeito pendente de validação: ${reason.trim()}. Decisões bloqueadas até reconciliação assistida.",
            reason.trim(), session.state.copy(pendingManualEffect = reason.trim()))
    }
    fun resolveManual(reason: String) = work {
        require(reason.isNotBlank()) { "Informe como o efeito foi resolvido fisicamente." }
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.pendingManualEffect != null) { "Não há efeito pendente." }
        commitEvent(session, "Resolução assistida informada pelo usuário: ${reason.trim()}. Conformidade do efeito não verificada pelo motor.",
            reason.trim(), session.state.copy(pendingManualEffect = null))
    }
    fun correctBoard(damage: Int, energies: Int, prizes: Int, deckCount: Int?, reason: String, handCount: Int? = null) = work {
        require(reason.isNotBlank()) { "Informe o motivo da correção." }
        require(damage in 0..1000 && energies in 0..60 && prizes in 0..6 && (deckCount == null || deckCount in 0..60)) { "Valores fora dos limites do painel." }
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.result == null) { "Partida já encerrada." }
        val board = session.state.human
        val pokemon = board.active ?: error("Não há Ativo para corrigir.")
        require(damage < RulesSupport.effectiveHp(session.state, pokemon)) { "Dano deve ser menor que os PV atuais; nocaute manual ainda requer encerramento assistido." }
        require(!session.state.realRules || energies == pokemon.energies.size) { "Em cartas reais, registre a ligação da Energia com seu tipo; a correção numérica não cria Energias." }
        val corrected = board.copy(active = pokemon.copy(damage = damage,
            energies = if (session.state.realRules) pokemon.energies else List(energies) { AttachedEnergy("manual-${id()}", DemoCatalog.energy.id) }), prizesRemaining = prizes, knownDeckCount = deckCount, handCount = handCount ?: board.handCount)
        require(corrected.handCount in 0..60)
        if (session.state.realRules) CardAccounting.correctedBoard(session.state, PlayerId.HUMAN, corrected)
        val description = "Correção assistida jogador: dano $damage, energias $energies, Prêmios $prizes, deck ${deckCount ?: "desconhecido"}, mão ${corrected.handCount}. Não verificada pelo motor."
        val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(), InformationOrigin.USER_REPORTED, description, reason.trim(), actor=PlayerId.HUMAN)
        persist(SessionSetup.commit(session, session.state.copy(human = corrected, events = session.state.events + event), System.currentTimeMillis()))
    }
    fun correctTablePokemon(expected: GameState, player: PlayerId, instance: String, replacement: CardId, damage: Int, reason: String) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state == expected) { "A mesa mudou. Abra a correção novamente." }
        require(reason.isNotBlank()) { "Informe o motivo da correção." }
        val changed = TableCorrection.replacePokemon(session.state, player, instance, replacement, damage)
        val previous = RulesSupport.inPlay(session.state.board(player)).single { it.instanceId == instance }.cardId
        val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(), InformationOrigin.USER_REPORTED,
            "Correção assistida da mesa • ${player.label}: ${CardCatalog.label(previous)} → ${CardCatalog.label(replacement)}; dano $damage. Não é uma jogada ou efeito certificado.", reason.trim(), actor=PlayerId.HUMAN)
        val corrected = SessionSetup.commit(session, changed.copy(events = session.state.events + event), System.currentTimeMillis())
        persist(corrected.copy(botAutopilotPaused = corrected.botAutopilot || corrected.botAutopilotPaused))
        lastAutomaticAttempt = null
    }
    fun removeTablePokemon(expected: GameState, player: PlayerId, instance: String, destination: TableCorrection.Destination, reason: String) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.state == expected) { "A mesa mudou. Abra a correção novamente." }
        require(reason.isNotBlank()) { "Informe o motivo da remoção." }
        val pokemon = RulesSupport.inPlay(expected.board(player)).single { it.instanceId == instance }
        val changed = TableCorrection.removePokemon(expected, player, instance, destination)
        val event = GameEvent(id(), expected.turn.number, System.currentTimeMillis(), InformationOrigin.USER_REPORTED,
            "Correção assistida da mesa • ${player.label}: removido ${CardCatalog.label(pokemon.cardId)} da posição; Pokémon, pilha e anexos para ${destination.label}. Sem nocaute, Prêmio ou devolução automática de custos. Confira o movimento físico.", reason.trim(), actor=PlayerId.HUMAN)
        val corrected = SessionSetup.commit(session, changed.copy(events = expected.events + event), System.currentTimeMillis())
        persist(corrected.copy(botAutopilotPaused = corrected.botAutopilot || corrected.botAutopilotPaused))
        lastAutomaticAttempt = null
    }
    fun finish(winner: PlayerId, reason: String) = work {
        require(reason.isNotBlank()) { "Informe o motivo do encerramento assistido." }
        val session = active.value ?: error("Abra uma partida.")
        require(session.state.result == null) { "Partida já encerrada." }
        val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(), InformationOrigin.USER_REPORTED,
            "Encerramento assistido: ${winner.name}. Motivo: ${reason.trim()}", reason.trim(), actor=PlayerId.HUMAN)
        persist(SessionSetup.commit(session, session.state.copy(result = GameResult(winner, reason.trim()), events = session.state.events + event), System.currentTimeMillis()))
    }
    fun finishSession(sessionId: String, winner: PlayerId?, reason: String) = work {
        val session = local.find(sessionId) ?: error("Partida não encontrada.")
        val finished = SessionLifecycle.finish(session, winner, reason, System.currentTimeMillis())
        local.save(finished)
        if (active.value?.state?.id == sessionId) { activeState.value = finished; decisionState.value = null }
    }
    fun deleteSession(sessionId: String) = work {
        require(local.find(sessionId) != null) { "Partida não encontrada." }
        local.deleteSession(sessionId)
        if (active.value?.state?.id == sessionId) { activeState.value = null; decisionState.value = null }
        navigate(Screen.HISTORY)
    }
    private suspend fun commitEvent(session: TrainingSession, description: String, reason: String? = null, changed: GameState = session.state, actor:PlayerId=session.state.actingPlayer) {
        val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(), InformationOrigin.USER_REPORTED, description, reason, actor=actor)
        persist(SessionSetup.commit(session, changed.copy(events = session.state.events + event), System.currentTimeMillis())
            .copy(botAcknowledgement = session.botAcknowledgement))
    }
    private suspend fun persist(session: TrainingSession, humanPlacement: Pair<String,Int>? = null) {
        val before=active.value?.takeIf{it.state.id==session.state.id}
        val timed=MatchSeriesRules.reconcile(before?.let{matchClockRuntime.checkpoint(it,session)} ?: session,System.currentTimeMillis(),before?.state?.turn?.number ?: session.state.turn.number)
        local.save(timed,humanPlacement);activeState.value=timed;decisionState.value=null
        matchClockRuntime.active(timed,matchClockVisible)
    }
    private fun work(block: suspend () -> Unit) {
        if (busyState.value) return
        busyState.value = true
        viewModelScope.launch {
            try { block(); errorState.value = null }
            catch (error: Exception) { report(error) }
            finally {
                if(clockNeedsSave)try {flushMatchClock()}catch(error:Exception){report(error)}
                busyState.value = false
            }
        }
    }
    private fun report(error: Throwable) {
        if (error is CancellationException) throw error
        errorState.value = error.message ?: "Não foi possível concluir a operação local."
    }
    private fun id(): String = UUID.randomUUID().toString()
}
