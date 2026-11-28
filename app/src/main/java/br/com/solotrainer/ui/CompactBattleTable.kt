package br.com.solotrainer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactBattleTable(state: GameState, onHumanPokemon: (PokemonInPlay) -> Unit) {
    var detail by remember(state.id) { mutableStateOf(false) }
    val emptyTap=LocalEmptyHumanBenchTap.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val config = LocalConfiguration.current
            val viewport=LocalMatchViewport.current
            val profile = MatchDisplayProfile.forWindow(minOf(config.smallestScreenWidthDp,maxWidth.value.toInt()),maxWidth.value.toInt(),viewport.height.takeIf{it>0}?.toInt() ?: config.screenHeightDp)
            val humanTap = if (state.actingPlayer == PlayerId.HUMAN && state.result == null) onHumanPokemon else null
            if (profile.phone) {
                Row(Modifier.fillMaxSize().testTag("phone-battle-table"),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        if (profile.sideBySideBoards) {
                            Row(Modifier.weight(1f).fillMaxWidth().testTag("phone-boards-landscape"), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                PhoneBoard(PlayerId.BOT, state, null, true, Modifier.weight(1f))
                                PhoneBoard(PlayerId.HUMAN, state, humanTap, true, Modifier.weight(1f))
                            }
                        } else {
                            PhoneBoard(PlayerId.BOT, state, null, false,Modifier.weight(1f))
                            PhoneBoard(PlayerId.HUMAN, state, humanTap, false,Modifier.weight(1f))
                        }
                    }
                    TableSideRail(state,Modifier.width(if(profile.landscape)90.dp else 76.dp).fillMaxHeight(),64.dp)
                }
            } else {
            val wide = maxWidth >= 650.dp
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 6.dp),
                verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CompactBoard(PlayerId.BOT, state.bot, state, null,Modifier.weight(1f))
                    CompactBoard(PlayerId.HUMAN, state.human, state,
                        if (state.actingPlayer == PlayerId.HUMAN && state.result == null) onHumanPokemon else null,Modifier.weight(1f))
                }
                TableSideRail(state, Modifier.width(if (wide) 150.dp else 100.dp).fillMaxHeight().testTag("tablet-trainer-rail"), if (wide) 170.dp else 132.dp)
            }
            }
        }
        TextButton(onClick = { detail = true }, modifier = Modifier.fillMaxWidth().heightIn(max=36.dp)) {
            Text(if (detail) "Ocultar informações ampliadas" else "Detalhes, anexos e cartas utilizadas")
        }
        if (detail) ModalBottomSheet(onDismissRequest={detail=false},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().fillMaxHeight(.88f).verticalScroll(rememberScrollState()).padding(8.dp)) {
                PhoneTrainerStrip(state)
                CompositionLocalProvider(LocalEmptyHumanBenchTap provides { slot -> detail=false;emptyTap?.invoke(slot) }) {
                    PhysicalTablePanel(PlayerId.BOT, state)
                    PhysicalTablePanel(PlayerId.HUMAN, state, onPokemonTap = { detail=false;onHumanPokemon(it) })
                }
            }
        }
    }
}

@Composable
private fun CompactBoard(
    player: PlayerId, board: PlayerBoard, state: GameState, tap: ((PokemonInPlay) -> Unit)?, modifier:Modifier=Modifier
) {
    val bot = player == PlayerId.BOT
    val benchSlots=effectiveBenchLayout(state,LocalAndroidBenchLayout.current).slots(state,player)
    val name = LocalCardNames.current
    Card(modifier.fillMaxWidth().testTag("bounded-board-${player.name}"), colors = CardDefaults.cardColors(
        containerColor = if (bot) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    )) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport=LocalMatchViewport.current
        val configuration=LocalConfiguration.current
        val extra=RulesSupport.inPlay(board).maxOfOrNull{p->pokemonPublicStatuses(state,p).map{it.label}.distinct().size+(if(p.tool!=null)1 else 0)} ?: 0
        val sizes=boardCardMetrics(maxWidth.value,if(constraints.hasBoundedHeight)maxHeight.value else viewport.height/2,1,RulesSupport.benchLimit(state,player),LocalDensity.current.fontScale,extra)
        Column(Modifier.fillMaxSize().padding(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (bot) "🤖 BOT" else "🃏 MINHA MESA", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary)
                val hand = if (bot) state.botPrivateHand.size else board.handCount
                Text("Mão $hand · Deck ${board.knownDeckCount ?: "?"} · Prêmios ${board.prizesRemaining}",
                    style = MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.width(sizes.activeWidth.dp)) {
                    Text("Ativo", style = MaterialTheme.typography.labelSmall)
                    CompactPokemon(board.active, state, name, tap, sizes.activeWidth.dp, sizes.activeHeight.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text("Banco ${board.bench.size}/${RulesSupport.benchLimit(state,player)}", style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(benchSlots.size) { index ->
                            CompactPokemon(benchSlots.getOrNull(index), state, name, tap, sizes.benchWidth.dp, sizes.benchHeight.dp, (index+1).toString(), emptyBenchAction(player,state,index))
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
    artHeight: androidx.compose.ui.unit.Dp, emptyLabel: String = "Vazio", emptyTap:(() -> Unit)?=null
) {
    Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        if (pokemon == null) {
            OutlinedCard(Modifier.fillMaxWidth().height(artHeight)
                .then(if(emptyTap!=null) Modifier.clickable(onClickLabel="Baixar Pokémon no Banco $emptyLabel",onClick=emptyTap).testTag("empty-human-bench-$emptyLabel") else Modifier), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(emptyLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
            return@Column
        }
        Text(name(pokemon.cardId), style = MaterialTheme.typography.labelSmall,
            modifier=Modifier.fillMaxWidth().testTag("pokemon-name-${pokemon.instanceId}"),textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        // Artwork is still independently zoomable, as in previous releases.
        if(width>=128.dp) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            Box(Modifier.weight(1f)){CardArtwork(pokemon.cardId,false,artHeight,pokemon=pokemon,state=state)}
            PokemonSideAttachments(state,pokemon,artHeight)
        } else {
            CardArtwork(pokemon.cardId, false, artHeight, pokemon=pokemon, state=state)
            val hp = RulesSupport.definition(state, pokemon.cardId)?.hp
            Text("Dano: ${pokemon.damage} / ${hp ?: "?"}", style = MaterialTheme.typography.labelSmall)
            EnergyTypeBadges(state, pokemon)
            PokemonTableStatus(state,pokemon)
        }
        if (tap != null) TextButton(onClick = { tap(pokemon) }, contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp)) { Text("Ações", style = MaterialTheme.typography.labelSmall) }
    }
}
