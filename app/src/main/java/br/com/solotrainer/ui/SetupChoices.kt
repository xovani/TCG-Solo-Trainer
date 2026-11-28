package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

@Composable
internal fun SetupModeOptions(selected: TrainingMode, enabled: Boolean, select: (TrainingMode) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        TrainingMode.entries.forEach { mode ->
            FilterChip(selected==mode,{select(mode)},enabled=enabled,
                modifier=Modifier.weight(1f).fillMaxHeight().heightIn(min=56.dp).testTag("setup-mode-${mode.name}"),
                label={Text(mode.label,Modifier.fillMaxWidth(),textAlign=TextAlign.Center)})
        }
    }
}

@Composable
internal fun SetupFirstPlayerOptions(selected: PlayerId, enabled: Boolean, select: (PlayerId) -> Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        PlayerId.entries.forEach { player -> FilterChip(selected==player,{select(player)},enabled=enabled,
            modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("setup-first-${player.name}"),label={Text(player.label,Modifier.fillMaxWidth(),textAlign=TextAlign.Center)}) }
    }
}

@Composable
internal fun SetupDeckDropdown(label: String, tag: String, decks: List<Deck>, selectedId: String?, enabled: Boolean,
    eligible: (Deck) -> Boolean, randomSelect:(()->Unit)?=null, select: (Deck) -> Unit) {
    var expanded by remember(label) { mutableStateOf(false) }
    val selected=decks.firstOrNull{it.id==selectedId}
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick={expanded=true},enabled=enabled && decks.isNotEmpty(),
            modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).testTag(tag)) {
            Text(if(selectedId==RandomOpponent.OPTION_ID)"Aleatório • surpresa ▾" else selected?.let{"${it.name} (${it.total}/60) ▾"} ?: "Selecionar $label ▾")
        }
        DropdownMenu(expanded && enabled,{expanded=false},modifier=Modifier.heightIn(max=360.dp).widthIn(min=240.dp,max=600.dp)) {
            if(randomSelect!=null)DropdownMenuItem(text={Text("Aleatório • preparar adversário surpresa")},onClick={expanded=false;randomSelect()},modifier=Modifier.testTag("$tag-random"))
            decks.forEach { deck ->
                val available=eligible(deck)
                DropdownMenuItem(text={Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("${deck.name} (${deck.total}/60)",style=MaterialTheme.typography.bodyLarge)
                    if(!available) Text("Não disponível neste modo • confira Meus Decks",style=MaterialTheme.typography.bodySmall)
                }},enabled=available,modifier=Modifier.heightIn(min=64.dp).testTag("$tag-option:${deck.id}"),
                    onClick={expanded=false;select(deck)})
            }
        }
    }
    if(decks.isEmpty()) Text("Nenhum deck cadastrado. Importe uma lista em Meus Decks.",style=MaterialTheme.typography.bodySmall)
}

@Composable internal fun SetupFormatOptions(selected:MatchFormat,enabled:Boolean,select:(MatchFormat)->Unit) {
    Text("Formato",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        MatchFormat.entries.forEach{format->FilterChip(selected==format,{select(format)},enabled=enabled,
            modifier=Modifier.weight(1f).testTag("setup-format-${format.name}"),label={Text(format.label)})}
    }
}
