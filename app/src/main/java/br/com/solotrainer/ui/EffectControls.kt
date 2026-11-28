package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

@Composable
internal fun EffectControls(model: TrainerViewModel, state: GameState, busy: Boolean, modern: Boolean = false) {
    val step = state.effects.first()
    if (step.kind == "training-reveal-hand") {
        val names = LocalCardNames.current
        var selected by remember(state) { mutableStateOf<String?>(null) }
        val candidates = CardCatalog.cardsFor(state, PlayerId.HUMAN).filter { card ->
            RulesSupport.remaining(state, PlayerId.HUMAN, card.id) > step.chosen.count { catalogKey(it) == catalogKey(card.id) }
        }
        Text("Esta carta exige revelar sua mão. Registre todas as cartas dessa mão, uma cópia por vez: ${step.chosen.size}/${state.human.handCount}. As identidades só ficam disponíveis durante este efeito.")
        if (modern) {
            InlineResolutionCards("Carta da mão revelada", candidates.map { it.id }, busy) {
                model.apply(GameAction.RecordPeek(it))
            }
        } else {
            SearchableChoice("Carta da mão revelada", candidates.map { ActionSearchOption(catalogKey(it.id), "${names(it.id)} • ${it.id.setCode} ${it.id.number}", emptyList()) }, selected, state, !busy) { selected = it }
            Button({ candidates.firstOrNull { catalogKey(it.id) == selected }?.let { model.apply(GameAction.RecordPeek(it.id)) } }, enabled = !busy && selected != null) { Text("Registrar carta revelada") }
        }
        return
    }
    if (step.kind == "counters" && step.player == PlayerId.HUMAN) {
        val targets = state.otherBoard(step.player).bench
        val layout=effectiveBenchLayout(state,LocalAndroidBenchLayout.current)
        val names = LocalCardNames.current
        var distribution by remember(state) { mutableStateOf<Map<String, Int>>(emptyMap()) }
        Text("Distribua ${step.count} marcadores de dano. Selecionados: ${distribution.values.sum()}.")
        targets.forEachIndexed { index, target ->
            val count = distribution[target.instanceId] ?: 0
            Counter("${layout.position(state,step.player.opponent(),target.instanceId)} • ${names(target.cardId)}", count) { value ->
                if (value >= 0 && value <= step.count && distribution.values.sum() - count + value <= step.count)
                    distribution = distribution + (target.instanceId to value)
            }
            if (RulesSupport.protectedFromAttackEffects(state, step.player.opponent(), target))
                Text("A proteção deste Pokémon impede os marcadores destinados a ele.")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ distribution = emptyMap() }, modifier = Modifier.weight(1f), enabled = !busy) { Text("Cancelar distribuição") }
            Button({ model.allocateDamageCounters(distribution.filterValues { it > 0 }) }, modifier = Modifier.weight(1f), enabled = !busy && distribution.values.sum() == step.count) { Text("Confirmar distribuição") }
        }
        return
    }
    val label = when (step.kind) {
        "rocket-erasure" -> "Bola de Apagamento: escolha até ${step.count} carta(s) de Energia do Banco para descartar. Já escolhidas: ${step.amount}."
        "rocket-bite" -> "Habilidade ao evoluir: coloque dois contadores em cada alvo distinto; faltam ${step.count} alvo(s)."
        "rocket-return" -> "Após o ataque, escolha se devolve Crobat e sua pilha de evolução para a mão, descartando todas as cartas ligadas."
        "rocket-giovanni", "rocket-scramble" -> "Escolha seu novo Ativo; os próximos movimentos serão resolvidos em seguida."
        "rocket-energy-switch", "rocket-transfer" -> "Escolha a Energia e o destino permitido pela carta. Cada carta física é movida uma única vez."
        "discard" -> "Pague o custo de descarte da mão: faltam ${step.count} carta(s)."
        "search" -> "Procure no deck físico: até ${step.count} carta(s). Revele as escolhidas e embaralhe ao terminar. Uma busca em zona oculta pode não encontrar cartas."
        "recover" -> "Recupere do descarte: até ${step.count} carta(s)."
        "attach-hand", "attach-discard" -> "Escolha Energia e alvo para a ligação por efeito: até ${step.count}."
        "gust", "switch" -> "Escolha o Pokémon que entrará como Ativo."
        "candy", "evolve-deck" -> "Escolha a evolução e o Pokémon de destino."
        "return" -> "Escolha o Pokémon que retornará à mão; suas cartas anexadas serão descartadas."
        "heal" -> "Cure até ${step.amount} de dano de um Pokémon seu. Solicite a escolha do BOT ou confirme seu próprio alvo."
        "counters" -> "Distribua os contadores no Banco adversário: faltam ${step.count}. Nocautes são resolvidos ao concluir o ataque."
        "human-top" -> "Olhe fisicamente as ${step.count} cartas do topo. Não informe identidades privadas; revele apenas o Apoiador se o efeito exigir."
        "pick-top" -> "Escolha entre as cartas do topo informadas. Depois mova as demais conforme a instrução da habilidade."
        "peek" -> "Olhe fisicamente as ${step.count} cartas do topo do deck do BOT. Registre cada identidade, sem alterar a ordem das demais cartas. Após escolher, ${if (step.sourceId == "recon") "coloque as outras no fundo" else "embaralhe as outras de volta; se não houver Apoiador, embaralhe todas as cartas olhadas"}."
        "coin" -> "Moeda virtual: ${step.count} lançamento(s) restante(s). O aplicativo sorteará e aplicará o resultado da carta."
        "dialga-top", "dialga-top-choice" -> if (step.player == PlayerId.HUMAN)
            "Olhe fisicamente as ${step.count} cartas do topo. Informe somente as cartas reveladas pelo efeito; as demais continuam privadas. Embaralhe quando indicado."
            else "O BOT pode consultar somente as ${step.count} cartas do topo permitidas por esta carta. Confirme sua escolha e o movimento público."
        "dialga-order" -> "Kit de Investigação: escolha a próxima carta do topo. Somente as cartas olhadas podem ser reordenadas."
        "dialga-discard" -> "Escolha os descartes opcionais da mão e conclua. Compras ou dano dependem da quantidade realmente descartada."
        "dialga-memory" -> "Escolha o ataque do Ativo adversário que ficará bloqueado no próximo turno."
        "dialga-discard-energy" -> "Escolha uma Energia ligada ao Ativo adversário para descartar."
        "dialga-mill" -> "Revele e descarte ${step.count} carta(s) do topo. Queda Desconcertante será resolvida quando aplicável."
        else -> "Conclua os movimentos físicos indicados."
    }
    InfoCard("Resolução de carta • ${step.player.label}", if (state.virtualBot != null && step.player == PlayerId.BOT && step.kind in setOf("search", "evolve-deck", "pick-top"))
        "O app consultou somente a zona permitida por este efeito. Solicite a decisão do BOT; confirme os movimentos públicos na mesa. Não é necessário procurar ou embaralhar cartas físicas." else label)
    if (step.player == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady) {
        val cardName = LocalCardNames.current
        var selected by remember(state) { mutableStateOf<CardId?>(null) }
        Text("Procure fisicamente e informe as opções elegíveis que encontrou, uma cópia por registro. O BOT escolherá somente entre as opções confirmadas. Não informe a ordem do deck nem cartas dos Prêmios.")
        Text("Opções informadas: ${step.chosen.size}")
        if (modern) {
            InlineResolutionCards("Carta encontrada", model.engine.searchCandidates(state), busy) {
                model.apply(GameAction.ReportSearch(it))
            }
        } else {
            model.engine.searchCandidates(state).forEach { id -> FilterChip(selected == id, { selected = id }, label = { Text(cardName(id)) }) }
            Button(onClick = { selected?.let { model.apply(GameAction.ReportSearch(it)) } }, enabled = selected != null && !busy) { Text("Encontrei esta cópia na busca") }
        }
        Button(onClick = { model.apply(GameAction.ReportSearch(complete = true)) }, enabled = !busy) { Text("Concluir opções da busca") }
    }
    if (step.kind in setOf("four-slowking-top", "four-explorers-look") && step.player == PlayerId.HUMAN) {
        val names = LocalCardNames.current
        var selected by remember(state) { mutableStateOf<CardId?>(null) }
        val choices = CardCatalog.cardsFor(state, PlayerId.HUMAN)
            .filter { RulesSupport.remaining(state, PlayerId.HUMAN, it.id) > step.chosen.count { known -> catalogKey(known) == catalogKey(it.id) } }
        val total = if (step.kind == "four-explorers-look") step.count else 1
        Text(if (step.kind == "four-slowking-top")
            "Buscar Inspiração: revele somente a carta física do topo para descartá-la e resolver um ataque elegível."
            else "Liderança do Explorador: informe, na ordem real, as ${step.count} cartas vistas no topo. O app permite escolher duas e descarta as demais.")
        Text("Cartas do topo identificadas: ${step.chosen.size}/${total}.")
        if (modern) {
            InlineResolutionCards("Carta revelada do topo", choices.map { it.id }, busy) {
                model.apply(GameAction.RecordPeek(it))
            }
        } else {
            SearchableChoice("Carta revelada do topo", choices.map {
                ActionSearchOption(catalogKey(it.id), "${names(it.id)} · ${it.id.setCode} ${it.id.number}", emptyList())
            }, selected?.let(::catalogKey), state, !busy) { chosen ->
                selected = choices.firstOrNull { catalogKey(it.id) == chosen }?.id
            }
            Button(onClick = { selected?.let { model.apply(GameAction.RecordPeek(it)) } },
                enabled = !busy && selected != null, modifier = Modifier.fillMaxWidth().testTag("four-record-top-card")) {
                Text("Registrar carta do topo")
            }
        }
    }
    if (step.kind == "peek" || step.kind == "dialga-top" && state.virtualBot == null && step.player == PlayerId.BOT) {
        var selected by remember(state) { mutableStateOf<CardId?>(null) }
        val cardName = LocalCardNames.current
        Text("Identidades registradas: ${step.chosen.size}/${step.count}")
        val choices = CardCatalog.cardsFor(state, PlayerId.BOT)
            .filter { RulesSupport.remaining(state, PlayerId.BOT, it.id) > 0 }
        if (modern) {
            InlineResolutionCards("Carta olhada do BOT", choices.map { it.id }, busy) {
                model.apply(GameAction.RecordPeek(it))
            }
        } else {
            choices.forEach { card ->
                FilterChip(selected == card.id, { selected = card.id }, label = { Text(cardName(card.id)) })
            }
            Button(onClick = { selected?.let { model.apply(GameAction.RecordPeek(it)) } }, enabled = selected != null && !busy) { Text("Registrar carta olhada do BOT") }
        }
    }
    if (step.kind == "coin") {
        Button(onClick = model::flipPendingEffectCoin, enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("effect-coin-roll")) {
            Text("🪙 Jogar moeda no aplicativo")
        }
        state.events.lastOrNull { it.description.startsWith("Moeda virtual") }?.let {
            Text(it.description, style = MaterialTheme.typography.bodySmall)
        }
    }
}
