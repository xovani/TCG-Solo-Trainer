package br.com.solotrainer.ui

import br.com.solotrainer.presentation.BotTurnNarrative

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*
import kotlinx.coroutines.launch

internal enum class MatchPanel { NONE, ACTIONS, TOOLS, SUMMARY }
internal class MatchWorkspaceState {
    var panel by mutableStateOf(MatchPanel.NONE)
        private set
    fun showActions() { panel = MatchPanel.ACTIONS }
    fun showSummary() { panel = MatchPanel.SUMMARY }
    fun showTools() { panel = MatchPanel.TOOLS }
    fun close() { panel = MatchPanel.NONE }
}
internal val LocalMatchWorkspace = staticCompositionLocalOf<MatchWorkspaceState?> { null }

/** Dedicated full-height match UI: only the table scrolls, actions are in a sheet, Ciente stays fixed. */
@Composable
internal fun MatchWorkspace(model: TrainerViewModel, session: TrainingSession, guidance: Boolean, busy: Boolean, back: () -> Unit) {
    MatchClockBinding(model,session.state.id)
    val workspace = remember(session.state.id) { MatchWorkspaceState() }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val state = session.state
    val decision by model.decision.collectAsState()
    var previousActor by remember(state.id) { mutableStateOf(state.actingPlayer) }
    LaunchedEffect(state.turn.number, state.actingPlayer) {
        if (previousActor == PlayerId.HUMAN && state.actingPlayer == PlayerId.BOT) {
            workspace.close()
        }
        previousActor = state.actingPlayer
        scroll.scrollTo(0)
    }
    CompositionLocalProvider(LocalMatchWorkspace provides workspace, LocalMatchScroll provides MatchScroll(scroll)) {
        MatchWorkspaceFrame(header = { compact ->
            MatchWorkspaceHeader(compact,"Turno ${state.turn.number} · ${if (state.actingPlayer == PlayerId.HUMAN) "Sua vez" else "BOT"} · ${session.difficulty.label}",back, clock={MatchClockDisplay(session,model::checkMatchTime){model.clockPreview(session)}})
            }, table = {
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                    MatchScreen(model, session, guidance, busy)
                    Spacer(Modifier.height(8.dp))
                }
            }
            , controls = controls@ { compact ->
                    if(state.result!=null && session.matchSeries!=null && session.botAcknowledgement==null) {
                        SeriesEndControls(session,busy,model);return@controls
                    }
                    session.botAcknowledgement?.let { message ->
                        if (!compact) {
                            Text("🤖 BOT — ${if (message.startsWith("Resumo")) "Resumo de jogadas" else "Ação realizada"}",
                                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(BotTurnNarrative.format(LocalCardText.current(message)).lineSequence().firstOrNull { it.isNotBlank() && !it.startsWith("Resumo") }?.take(140) ?: "Confira a jogada.",
                                maxLines = 2, style = MaterialTheme.typography.bodySmall)
                            BotTurnNarrator(message, session.botVoiceNarration, model::setBotVoiceNarration)
                        }
                        Row(Modifier.fillMaxWidth().then(if(compact) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            if(compact) Button(onClick=model::acknowledgeBot,enabled=!busy,modifier=Modifier.testTag("pinned-ciente")){Text("Ciente",maxLines=1)}
                            OutlinedButton(onClick = workspace::showSummary, modifier = (if(compact) Modifier else Modifier.weight(1f)).testTag("open-bot-summary")) { Text("Ver resumo",maxLines=1) }
                            if(!compact) Button(onClick = model::acknowledgeBot, enabled = !busy,
                                modifier = Modifier.weight(1.25f).testTag("pinned-ciente")) { Text("Ciente",maxLines=1) }
                            if(compact) BotTurnNarrator(message, session.botVoiceNarration, model::setBotVoiceNarration,compact=true)
                        }
                    } ?: run {
                        if (!session.botVirtual && session.botAutopilot && decision != null) {
                            val pending = decision!!
                            if(!compact) Text("🤖 BOT — ação física", style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary)
                            if(!compact) Text(physicalDecisionInstruction(pending,LocalAndroidBenchLayout.current), maxLines = 2, style = MaterialTheme.typography.bodySmall)
                            val coin = pending.action.action is GameAction.Attack &&
                                SpecialCondition.CONFUSED in state.bot.active?.conditions.orEmpty()
                            Row(Modifier.fillMaxWidth().then(if(compact) Modifier.horizontalScroll(rememberScrollState()) else Modifier), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = workspace::showActions, modifier = if(compact) Modifier else Modifier.weight(1f)) { Text("Detalhes",maxLines=1) }
                                Button(onClick = model::confirmDecision,
                                    enabled = !busy, modifier = if(compact) Modifier else Modifier.weight(1.3f)) {
                                    Text(if (coin) "🪙 Jogar moeda e executar" else "Fiz o movimento",maxLines=1)
                                }
                            }
                        } else {
                        val needsAttention = state.pendingManualEffect != null || state.effects.isNotEmpty() ||
                            state.prizesDue > 0 || state.turn.drawPending ||
                            (state.realRules && !state.humanHandCountKnown)
                        val canFinish = state.actingPlayer == PlayerId.HUMAN &&
                            state.result == null && !busy &&
                            model.engine.legalActions(state, PlayerId.HUMAN).any { it.action is GameAction.EndTurn }
                        MatchTurnControls(compact,needsAttention,!busy && state.result==null,canFinish,
                            workspace::showActions,workspace::showTools,
                            { scope.launch { scroll.animateScrollTo(0) } },
                            { workspace.close(); model.apply(GameAction.EndTurn) })
                        }
                    }
            })
        if (workspace.panel == MatchPanel.SUMMARY) {
            session.botAcknowledgement?.let { message ->
                BotSummarySheet(message, busy, workspace::close, model::acknowledgeBot)
            } ?: workspace.close()
        }
    }
}
