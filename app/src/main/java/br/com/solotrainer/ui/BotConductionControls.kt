package br.com.solotrainer.ui

import br.com.solotrainer.presentation.BotTurnNarrative

import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import br.com.solotrainer.domain.*

@Composable
internal fun BotConductionControls(model: TrainerViewModel, session: TrainingSession, pending: PendingDecision?, busy: Boolean) {
    val s = session.state
    val focus = LocalMatchScroll.current
    session.botAcknowledgement?.let { message ->
        BotActionCard(BotTurnNarrative.format(message))
        if (LocalMatchWorkspace.current == null) BotTurnNarrator(message, session.botVoiceNarration, model::setBotVoiceNarration)
        Text("Confira sua mesa física e realize as consequências obrigatórias antes de continuar.")
        ActionButton("Ciente", !busy, model::acknowledgeBot)
        return
    }
    if (s.result != null) return
    if (session.botVirtual && session.botTurnNarration.isEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!session.botStepByStep, { model.setBotStepByStep(false) },
                label = { Text("Turno fluido") }, enabled = !busy)
            FilterChip(session.botStepByStep, { model.setBotStepByStep(true) },
                label = { Text("Passo a passo") }, enabled = !busy)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!session.botVirtual) FilterChip(session.botAutopilot, { model.setBotAutopilot(!session.botAutopilot) },
            label = { Text("Condução automática do BOT", style = MaterialTheme.typography.labelSmall) }, enabled = !busy)
        if (session.botAutopilot) TextButton(onClick = { model.pauseBotAutopilot(!session.botAutopilotPaused) }, enabled = !busy) {
            Text(if (session.botAutopilotPaused) "Retomar condução" else "Pausar condução", style = MaterialTheme.typography.labelSmall)
        }
    }
    if (!session.botAutopilot) return
    val status = BotConduction.status(session)
    pending?.let { decision ->
        BotActionCard(physicalDecisionInstruction(decision,LocalAndroidBenchLayout.current), decision.explanation.reason)
        if (!session.botVirtual) Text("Coloque na mesa somente as cartas indicadas. Compras, buscas, embaralhamento, mão e Prêmios do BOT são virtuais.")
        var heads by remember(decision.state, decision.action.id) { mutableStateOf<Boolean?>(null) }
        val coin = decision.action.action is GameAction.Attack && SpecialCondition.CONFUSED in s.bot.active?.conditions.orEmpty()
        if (coin) Text("🪙 O aplicativo sorteará a moeda de Confusão ao confirmar.")
        ActionButton(if (session.botVirtual) "Executar jogada pendente" else "Fiz o movimento • próxima jogada", !busy && status == BotConduction.Status.WAITING_CONFIRMATION && true) {
            focus?.afterAction(s)
            model.confirmDecision()
        }
        TextButton(onClick = model::cancelDecision, enabled = !busy) { Text("Cancelar proposta e pausar") }
    }
}
