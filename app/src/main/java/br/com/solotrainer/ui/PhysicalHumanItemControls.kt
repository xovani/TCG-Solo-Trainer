package br.com.solotrainer.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import br.com.solotrainer.domain.*

@Composable
internal fun PhysicalHumanItemControls(session: TrainingSession, identities: Map<String,CardIdentity>, busy: Boolean, record: (CardId)->Unit) {
    val items=session.humanDeck.entries.map { it.card }.filter {
        val reference=PhysicalCard.from(it,identities)
        reference.category==CardCategory.TRAINER && reference.trainerKind=="Item"
    }
    if(items.isEmpty()) return
    var selected by remember(session.state.turn.number) { mutableStateOf<CardId?>(null) }
    Text("Item jogado por você",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
    PhysicalCardPicker("Item utilizado na mesa física",items,selected){selected=it}
    ActionButton("Registrar Item jogado na mesa",!busy && selected!=null) { selected?.let(record);selected=null }
    Text("Registre um Item que você já utilizou. As movimentações e contagens continuam sendo atualizadas na mesa física.",style=MaterialTheme.typography.bodySmall)
}
