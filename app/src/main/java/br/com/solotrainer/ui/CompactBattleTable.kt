package br.com.solotrainer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Compact visual table. The engine remains the sole source of legal actions and board data. */
@Composable
internal fun CompactBattleTable(state: GameState, onHumanPokemon: (PokemonInPlay) -> Unit) {
    var detail by remember(state.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val config = LocalConfiguration.current
            val viewport=LocalMatchViewport.current
            val profile = MatchDisplayProfile.forWindow(minOf(config.smallestScreenWidthDp,maxWidth.value.toInt()),maxWidth.value.toInt(),viewport.height.takeIf{it>0}?.toInt() ?: config.screenHeightDp)
            val humanTap = if (state.actingPlayer == PlayerId.HUMAN && state.result == null) onHumanPokemon else null
            if (profile.phone) {
                Column(Modifier.fillMaxWidth().testTag("phone-battle-table"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (profile.sideBySideBoards) {
                        Row(Modifier.fillMaxWidth().testTag("phone-boards-landscape"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PhoneBoard(PlayerId.BOT, state, null, true, Modifier.weight(1f))
                            PhoneBoard(PlayerId.HUMAN, state, humanTap, true, Modifier.weight(1f))
                        }
                    } else {
                        PhoneBoard(PlayerId.BOT, state, null, false)
                        PhoneBoard(PlayerId.HUMAN, state, humanTap, false)
                    }
                    PhoneTrainerStrip(state)
                }
            } else {
            val wide = maxWidth >= 650.dp
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 6.dp),
                verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactBoard(PlayerId.BOT, state.bot, state, null)
                    CompactBoard(PlayerId.HUMAN, state.human, state,
                        if (state.actingPlayer == PlayerId.HUMAN && state.result == null) onHumanPokemon else null)
                }
                TableSideRail(state, Modifier.width(if (wide) 195.dp else 126.dp).testTag("tablet-trainer-rail"), if (wide) 170.dp else 132.dp)
            }
            }
        }
        TextButton(onClick = { detail = !detail }, modifier = Modifier.fillMaxWidth()) {
            Text(if (detail) "Ocultar informações ampliadas" else "Detalhes, anexos e cartas utilizadas")
        }
        if (detail) {
            PhysicalTablePanel(PlayerId.BOT, state)
            PhysicalTablePanel(PlayerId.HUMAN, state, onPokemonTap = onHumanPokemon)
        }
    }
}

@Composable
private fun CompactBoard(
    player: PlayerId, board: PlayerBoard, state: GameState, tap: ((PokemonInPlay) -> Unit)?
) {
    val bot = player == PlayerId.BOT
    val name = LocalCardNames.current
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = if (bot) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    )) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val viewport=LocalMatchViewport.current
        val configuration=LocalConfiguration.current
        val extra=RulesSupport.inPlay(board).maxOfOrNull{p->pokemonPublicStatuses(state,p).map{it.label}.distinct().size+(if(p.tool!=null)2 else 0)} ?: 0
        val sizes=boardCardMetrics(maxWidth.value,viewport.height.takeIf{it>0} ?: (configuration.screenHeightDp-120).toFloat(),2,RulesSupport.benchLimit(state,player),LocalDensity.current.fontScale,extra)
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (bot) "🤖 BOT" else "🃏 MINHA MESA", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary)
                val hand = if (bot) state.botPrivateHand.size else board.handCount
                Text("Mão $hand · Deck ${board.knownDeckCount ?: "?"} · Prêmios ${board.prizesRemaining}",
                    style = MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.width(sizes.activeWidth.dp)) {
                    Text("Ativo", style = MaterialTheme.typography.labelSmall)
                    CompactPokemon(board.active, state, name, tap, sizes.activeWidth.dp, sizes.activeHeight.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text("Banco ${board.bench.size}/${RulesSupport.benchLimit(state,player)}", style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(RulesSupport.benchLimit(state,player)) { index ->
                            CompactPokemon(board.bench.getOrNull(index), state, name, tap, sizes.benchWidth.dp, sizes.benchHeight.dp, (index+1).toString())
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Descarte ${board.discard.size} · Zona Perdida ${board.lostZone.size}", style = MaterialTheme.typography.labelSmall)
                if (bot) Text("Mão oculta", style = MaterialTheme.typography.labelSmall)
            }
        }
        }
    }
}

@Composable
private fun CompactPokemon(
    pokemon: PokemonInPlay?, state: GameState, name: (CardId) -> String,
    tap: ((PokemonInPlay) -> Unit)?, width: androidx.compose.ui.unit.Dp,
    artHeight: androidx.compose.ui.unit.Dp, emptyLabel: String = "Vazio"
) {
    Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        if (pokemon == null) {
            OutlinedCard(Modifier.fillMaxWidth().height(artHeight), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(emptyLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
            return@Column
        }
        Text(name(pokemon.cardId), style = MaterialTheme.typography.labelSmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Artwork is still independently zoomable, as in previous releases.
        CardArtwork(pokemon.cardId, false, artHeight, pokemon=pokemon, state=state)
        val hp = RulesSupport.definition(state, pokemon.cardId)?.hp
        Text("${pokemon.damage}/${hp ?: "?"} dano/HP", style = MaterialTheme.typography.labelSmall)
        EnergyTypeBadges(state, pokemon)
            PokemonTableStatus(state,pokemon)
        if (tap != null) TextButton(onClick = { tap(pokemon) }, contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp)) { Text("Ações", style = MaterialTheme.typography.labelSmall) }
    }
}
