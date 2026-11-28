package br.com.solotrainer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.solotrainer.domain.*

@Composable
internal fun PhysicalTablePanel(player: PlayerId, state: GameState, onPokemonTap: ((PokemonInPlay) -> Unit)? = null, emptyTap:(() -> Unit)?=null) {
    val board = state.board(player)
    val benchSlots=effectiveBenchLayout(state,LocalAndroidBenchLayout.current).slots(state,player)
    val names = LocalCardNames.current
    val localize = LocalCardText.current
    val continuousEffects = boardEffectSummary(state, player, names,LocalAndroidBenchLayout.current)
    val stadiumDescription = stadiumEffectDescription(state, state.stadium?.cardId?.let(LocalCardDetails.current).orEmpty())
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(player.label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                CardAccountingPanel(state, player, titleOnly = true)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TablePokemon("Ativo", board.active, state, Modifier.widthIn(min = 170.dp, max = 280.dp), active = true, onTap = onPokemonTap)
            }
            HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.primary)
            Text("Banco ${board.bench.size}/${RulesSupport.benchLimit(state,player)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cell = ((maxWidth - 24.dp) / 5).coerceAtLeast(78.dp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(benchSlots.size) { index -> TablePokemon("${index + 1}", benchSlots.getOrNull(index), state, Modifier.width(cell), onTap = onPokemonTap, emptyTap=emptyBenchAction(player,state,index)) }
                }
            }
            TableTrainerCards(player, state)
            CardAccountingPanel(state, player, detailsOnly = true)
            if (stadiumDescription != null || continuousEffects.isNotEmpty() || RulesSupport.inPlay(board).any { it.energies.isNotEmpty() || it.tool != null || it.conditions.isNotEmpty() || it.retreatBlockedTurn != null || it.blockedAttackTurn != null || it.basicProtectionTurn != null })
                CollapsibleMatchSection("Anexos e condi\u00e7\u00f5es • ${player.label}") {
                    if (stadiumDescription != null) {
                        Text("Estádio em jogo: ${names(state.stadium!!.cardId)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(localize(stadiumDescription), style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary)
                    }
                    if (continuousEffects.isNotEmpty()) {
                        Text("Efeitos em vigor", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        continuousEffects.forEach { Text(localize(it), style = MaterialTheme.typography.bodySmall) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary)
                    }
                    RulesSupport.inPlay(board).forEach { p ->
                        Text(names(p.cardId), fontWeight = FontWeight.Bold)
                        if (p.energies.isNotEmpty()) Text(p.energies.groupingBy { it.cardId }.eachCount().entries.joinToString { (id, n) -> "$n ${names(id)}" })
                        if (p.energies.any { RulesSupport.rocketEnergy(it.cardId) }) Text("${p.energies.size} carta(s) fornecem ${RulesSupport.energyUnits(p.energies)} Energias; a Energia da Equipe Rocket fornece duas.")
                        p.tool?.let { Text("Ferramenta: ${names(it)}") }
                        if (p.conditions.isNotEmpty()) Text(p.conditions.joinToString { RulesSupport.conditionName(it) })
                        if (p.retreatBlockedTurn != null) Text("Recuo bloqueado no turno ${p.retreatBlockedTurn}")
                        if (p.blockedAttackTurn != null) Text(LocalCardText.current("Ataque bloqueado no turno ${p.blockedAttackTurn}: ${p.blockedAttack}"))
                        if (p.basicProtectionTurn != null) Text("Prote\u00e7\u00e3o contra B\u00e1sicos no turno ${p.basicProtectionTurn}")
                    }
                }
        }
    }
}

@Composable
private fun TablePokemon(position: String, pokemon: PokemonInPlay?, state: GameState, modifier: Modifier, active: Boolean = false, onTap: ((PokemonInPlay) -> Unit)? = null, emptyTap:(() -> Unit)?=null) {
    val name = LocalCardNames.current
    val tappable = if (pokemon != null && onTap != null) modifier.clickable { onTap(pokemon) } else if(pokemon==null && emptyTap!=null) modifier.clickable(onClickLabel="Baixar Pokémon no Banco $position",onClick=emptyTap) else modifier
    OutlinedCard(tappable.heightIn(min = if (active) 92.dp else 110.dp)) {
        Column(Modifier.padding(if (active) 10.dp else 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (pokemon == null) Text("$position: vazio", style = MaterialTheme.typography.bodySmall)
            else {
                val evolved = pokemon.evolutionStack.isNotEmpty()
                val title = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = if (evolved) FontWeight.Bold else FontWeight.Medium)) { append("$position: ${name(pokemon.cardId)}") }
                    pokemon.evolutionStack.asReversed().forEach { previous ->
                        withStyle(SpanStyle(color = Color(0xFFCCCCD3), fontSize = if (active) 12.sp else 10.sp)) {
                            append(" ← ")
                            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(name(previous)) }
                        }
                    }
                }
                Text(title, fontSize = if (active) 15.sp else 12.sp, lineHeight = if (active) 19.sp else 16.sp)
                if (onTap != null) TextButton(onClick = { onTap(pokemon) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ações", fontSize = if (active) 12.sp else 10.sp)
                }
                if(active && pokemon.tool != null) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f)) { CardArtwork(pokemon.cardId,true,pokemon=pokemon,state=state) }
                    AttachedToolArtwork(pokemon,position,Modifier.width(80.dp))
                } else {
                    CardArtwork(pokemon.cardId,active,pokemon=pokemon,state=state)
                    if(pokemon.tool != null) AttachedToolArtwork(pokemon,"Banco $position",Modifier.fillMaxWidth())
                }
                val hp = RulesSupport.definition(state, pokemon.cardId)?.hp
                Text("Dano ${pokemon.damage}/${if (state.realRules) RulesSupport.effectiveHp(state, pokemon) else hp ?: "?"}", fontSize = 12.sp)
                Text("Energias ${pokemon.energies.size} · Recuo ${if (state.realRules) RulesSupport.retreatCost(state, pokemon) else RulesSupport.definition(state, pokemon.cardId)?.retreatCost ?: "?"}", fontSize = 11.sp, lineHeight = 14.sp)
                PokemonTableStatus(state,pokemon)
            }
        }
    }
}
