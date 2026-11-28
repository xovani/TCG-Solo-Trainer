package br.com.solotrainer.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import br.com.solotrainer.domain.*

@Composable
internal fun SoloGuidedDecisionControls(model: TrainerViewModel, session: TrainingSession,
    identities: Map<String, CardIdentity>, busy: Boolean) {
    val state = session.state
    val actionFocus = LocalMatchScroll.current
    val candidates = remember(state, identities) { SoloGuidedTraining.candidates(state, identities, session.difficulty) }
    var approved by remember(state.bot, state.human, state.turn, state.botPrivateHand, state.physicalBot) { mutableStateOf(emptySet<String>()) }
    var obvious by remember(state.bot, state.human, state.turn, state.botPrivateHand, state.physicalBot) { mutableStateOf(emptySet<String>()) }
    var checked by remember(state.bot, state.human, state.turn, state.botPrivateHand, state.physicalBot) { mutableStateOf(false) }
    val name = LocalCardNames.current
    InfoCard("Confira as possibilidades físicas", "Busque ou fale uma opção, selecione na lista e adicione somente possibilidades conferidas nas cartas: custos, Energias, condições e restrições. Marque vantagem clara quando não houver dúvida; as demais usam Cara = executar e Coroa = guardar/passar. Uma Coroa não será repetida para a mesma opção neste turno.")
    Text("Energia: marque apenas ligações necessárias e permitidas. O Ativo tem prioridade; se já estiver preparado, marque os alvos do Banco que ainda precisam de Energia. Não marque habilidades passivas como se fossem ações.")
    var selected by remember(state) { mutableStateOf<String?>(null) }
    val available = candidates.filter { it.move != PhysicalMove.END }
    val labels = available.associate { proposal ->
        val target = proposal.targetId?.let { id -> pokemonTargetLabel(state, id, name,
            alreadyNamed = proposal.cardId?.let(name).orEmpty(), includeSide = proposal.move != PhysicalMove.ENERGY, layout = LocalAndroidBenchLayout.current) }
        proposal.id to (proposal.move.guidedLabel + " • " + listOfNotNull(proposal.cardId?.let { "${name(it)} (${it.setCode} ${it.number})" }, target,
            proposal.attackIndex?.let { "ataque ${it + 1}" }).joinToString(" • "))
    }
    SearchableChoice("Possibilidade física", available.map { ActionSearchOption(it.id, labels.getValue(it.id), listOf(it.instruction)) },
        selected, state, !busy, clear = { selected = null }) { selected = it }
    available.find { it.id == selected }?.let { proposal ->
        SelectedActionDetails(physicalTargetInstruction(state,proposal.targetId,proposal.instruction,LocalAndroidBenchLayout.current), proposal.cardId)
        Button(onClick = { approved = approved + proposal.id; checked = false }, enabled = !busy && proposal.id !in approved) {
            Text("Adicionar possibilidade conferida")
        }
    }
    Text("Possibilidades conferidas: ${approved.size}")
    available.filter { it.id in approved }.forEach { proposal ->
        Text(labels.getValue(proposal.id))
        TextButton(onClick = { approved = approved - proposal.id; obvious = obvious - proposal.id; checked = false }, enabled = !busy) { Text("Remover • ${labels.getValue(proposal.id)}") }
        if (proposal.move !in setOf(PhysicalMove.PROMOTE, PhysicalMove.ENERGY)) Toggle("Vantagem clara • ${labels.getValue(proposal.id)}", proposal.id in obvious) { value ->
            if (!busy) { obvious = if (value) obvious + proposal.id else obvious - proposal.id; checked = false }
        }
    }
    val declinedCount = state.physicalBot?.soloGuided?.declined?.size ?: 0
    if (declinedCount > 0) Text("$declinedCount opção(ões) guardada(s) por Coroa neste turno. Atualizar a mesa não repete essas moedas.")
    Toggle("Conferi as opções; as não marcadas ficam fora desta decisão", checked) { checked = it }
    if (candidates.any { it.move == PhysicalMove.END }) Text("Se nenhuma opção permanecer, o app orientará encerrar sem atacar.")
    Button(onClick = { actionFocus?.afterAction(state); model.requestGuidedDecision(approved, obvious) },
        modifier = Modifier.testTag("guided-decide"), enabled = !busy && checked &&
            (approved.isNotEmpty() || candidates.any { it.move == PhysicalMove.END })) { Text("Decidir no Solo Guiado") }
}

private val PhysicalMove.guidedLabel: String get() = when (this) {
    PhysicalMove.BASIC -> "Banco"; PhysicalMove.EVOLVE -> "Evolução"; PhysicalMove.ENERGY -> "Energia"
    PhysicalMove.TRAINER -> "Treinadores"; PhysicalMove.ABILITY -> "Habilidades"; PhysicalMove.RETREAT -> "Recuo"
    PhysicalMove.ATTACK -> "Ataques"; PhysicalMove.PROMOTE -> "Promoção"; PhysicalMove.END -> "Fim do turno"
}

@Composable
internal fun SoloGuidedGuide() {
    InfoCard("Preparar os dois decks", "Escolha listas cadastradas de 60 cartas e use os decks completos na mesa. Embaralhe, compre sete, resolva mulligans, coloque Ativo/Banco e separe seis Prêmios físicos de cada lado. Não consulte a ordem ou os Prêmios.")
    InfoCard("Conduzir o turno", "Compre fisicamente. Informe a compra do BOT e confira as possibilidades. Prepare Banco/evoluções e Energia; avalie Treinadores e habilidades antes de atacar. Reavalie depois de cada efeito, sem repetir moedas que deram Coroa no mesmo turno.")
    InfoCard("Prioridades e sorteios", "Jogada claramente útil não precisa de moeda. Energia necessária vai primeiro ao Ativo; depois aos alvos elegíveis do Banco. Opção incerta: Cara executa, Coroa guarda/passa. O D6 escolhe entre alternativas, usando várias rolagens e rejeição quando necessário para não favorecer um resultado.")
    InfoCard("Resolução física", "Confirme o movimento, resolva o texto da carta e atualize mesa, mão do BOT, descartes e contagens. Efeitos ausentes no motor não são inventados. Sua mão permanece privada. Dificuldade muda prioridades de opções claras, sem alterar regras ou chances da moeda.")
    InfoCard("Moeda livre e histórico", "Os botões D6 e cara/coroa mostram e registram o resultado, sem aplicar efeito. Para efeito de carta, siga exatamente o número de lançamentos e o texto impresso; não substitua a moeda por um D6. Desfazer exige reverter também as cartas físicas.")
}
