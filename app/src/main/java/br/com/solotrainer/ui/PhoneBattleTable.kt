package br.com.solotrainer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Phone-only presentation. Public board data, independently scrollable bench, no fixed side rail. */
@Composable
internal fun PhoneBoard(player: PlayerId, state: GameState, tap: ((PokemonInPlay) -> Unit)?,
    landscape: Boolean, modifier: Modifier = Modifier) {
    val board = if (player == PlayerId.BOT) state.bot else state.human
    val benchSlots=effectiveBenchLayout(state,LocalAndroidBenchLayout.current).slots(state,player)
    val hand = if (player == PlayerId.BOT) state.botPrivateHand.size else board.handCount
    Card(modifier.fillMaxWidth().testTag("phone-board-${player.name}")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport=LocalMatchViewport.current
        val configuration=LocalConfiguration.current
        val extra=RulesSupport.inPlay(board).maxOfOrNull{p->pokemonPublicStatuses(state,p).map{it.label}.distinct().size+(if(p.tool!=null)1 else 0)} ?: 0
        val sizes=boardCardMetrics(maxWidth.value,if(constraints.hasBoundedHeight)maxHeight.value else (configuration.screenHeightDp-96).toFloat(),1,RulesSupport.benchLimit(state,player),LocalDensity.current.fontScale,extra)
        Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (player == PlayerId.BOT) "BOT" else "Minha mesa", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
            Text("Mão $hand · Deck ${board.knownDeckCount ?: "?"} · Prêmios ${board.prizesRemaining}",
                style = MaterialTheme.typography.labelSmall)
            Row(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.width(sizes.activeWidth.dp)) {
                    Text("Ativo", style = MaterialTheme.typography.labelSmall)
                    PhonePokemon(board.active, state, tap, sizes.activeHeight.dp,
                        "Ativo", Modifier.fillMaxWidth())
                }
                VerticalDivider(Modifier.height((sizes.activeHeight+64).dp), color = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Banco ${board.bench.size}/${RulesSupport.benchLimit(state, player)}", style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(benchSlots.size) { index ->
                            PhonePokemon(benchSlots.getOrNull(index), state, tap, sizes.benchHeight.dp,
                                "Banco ${index + 1}", Modifier.width(sizes.benchWidth.dp), emptyBenchAction(player,state,index))
                        }
                    }
                }
            }
            Text("Descarte ${board.discard.size} · Zona Perdida ${board.lostZone.size}", style = MaterialTheme.typography.labelSmall)
        }
        }
    }
}

@Composable
private fun PhonePokemon(pokemon: PokemonInPlay?, state: GameState, tap: ((PokemonInPlay) -> Unit)?,
    height: Dp, position: String, modifier: Modifier, emptyTap:(() -> Unit)?=null) {
    val name = LocalCardNames.current
    Column(modifier.then(if (pokemon != null && tap != null) Modifier.clickable(
        onClickLabel = "Ações de ${name(pokemon.cardId)} · $position") { tap(pokemon) } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (pokemon == null) {
            OutlinedCard(Modifier.fillMaxWidth().heightIn(min = 48.dp).height(height)
                    .then(if(emptyTap!=null) Modifier.clickable(onClickLabel="Baixar Pokémon no $position",onClick=emptyTap).testTag("empty-human-bench-"+position.substringAfterLast(" ")) else Modifier),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(position, style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            Text(name(pokemon.cardId), modifier=Modifier.fillMaxWidth().testTag("pokemon-name-${pokemon.instanceId}"),textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall, color = if (tap != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            CardArtwork(pokemon.cardId, false, height, pokemon=pokemon, state=state)
            Text("Dano: ${pokemon.damage} / ${RulesSupport.definition(state, pokemon.cardId)?.hp ?: "?"}",
                style = MaterialTheme.typography.labelSmall)
            EnergyTypeBadges(state, pokemon)
            PokemonTableStatus(state,pokemon)
        }
    }
}

@Composable

internal fun PhoneTrainerStrip(state: GameState) {

    val name = LocalCardNames.current

    val played = listOf(PlayerId.BOT, PlayerId.HUMAN).flatMap { owner ->

        tableTurnItems(state, owner).map { item ->

            Triple(item.cardId, "${if (owner == PlayerId.BOT) "BOT" else "Você"} · ${name(item.cardId)}", "table-item-${owner.name}-${catalogKey(item.cardId)}")

        }

    }

    Card(Modifier.fillMaxWidth().testTag("phone-trainer-strip")) {

        Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {

            Text("Estádio: ${state.stadium?.let { name(it.cardId) } ?: "nenhum"}", style = MaterialTheme.typography.labelMedium,

                color = MaterialTheme.colorScheme.primary)

            if (state.stadium != null || played.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),

                horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                state.stadium?.let { stadium ->

                    Column(Modifier.width(86.dp).testTag("table-side-stadium")) {

                        CardArtwork(stadium.cardId, false, 74.dp)

                        Text("Estádio", style = MaterialTheme.typography.labelSmall)

                    }

                }

                played.forEach { (id, label, tag) ->

                    Column(Modifier.width(86.dp).testTag(tag)) {

                        CardArtwork(id, false, 74.dp)

                        Text(label, style = MaterialTheme.typography.labelSmall)

                    }

                }

            }

        }

    }

}

