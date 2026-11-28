package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

internal data class PokemonStatusEntry(val label:String,val detail:String=label,val condition:Boolean=false)

/** Reads this public instance and existing engine predicates only. Never changes rules or state. */
internal fun pokemonPublicStatuses(state:GameState,pokemon:PokemonInPlay):List<PokemonStatusEntry> = buildList {
    pokemon.conditions.sortedBy{it.ordinal}.forEach{add(PokemonStatusEntry(RulesSupport.conditionName(it),condition=true))}
    if(pokemon.retreatBlockedTurn==state.turn.number)add(PokemonStatusEntry("Recuo bloqueado","Recuo bloqueado neste turno (${state.turn.number})."))
    if(pokemon.blockedAttackTurn==state.turn.number) {
        val owner=PlayerId.entries.firstOrNull{side->RulesSupport.inPlay(state.board(side)).any{it.instanceId==pokemon.instanceId}}
        val attack=owner?.let{runCatching{RulesSupport.attacks(state,it,pokemon).firstOrNull{a->a.id==pokemon.blockedAttack}?.name}.getOrNull()}
        add(if(pokemon.blockedAttack=="*")PokemonStatusEntry("Ataques bloqueados","Todos os ataques estão bloqueados neste turno (${state.turn.number}).")
            else PokemonStatusEntry("Ataque bloqueado",attack?.let{"Ataque bloqueado neste turno: $it."} ?: "Um ataque está bloqueado neste turno (${state.turn.number})."))
    }
    val definition=RulesSupport.definition(state,pokemon.cardId)
    if((definition?.ability!=null || definition?.abilityProgram!=null) && !RulesSupport.abilityEnabled(state,pokemon))
        add(PokemonStatusEntry("Habilidade bloqueada","Habilidade desativada pelo Estádio em jogo."))
    if(pokemon.basicProtectionTurn==state.turn.number)add(PokemonStatusEntry("Proteção","Proteção contra dano de ataques de Pokémon Básicos neste turno."))
    val owner=PlayerId.entries.firstOrNull{side->RulesSupport.inPlay(state.board(side)).any{it.instanceId==pokemon.instanceId}}
    if(owner!=null) {
        if(state.attackShields[pokemon.instanceId]==state.turn.number)add(PokemonStatusEntry("Proteção","Proteção contra dano e efeitos de ataques neste turno."))
        if(RulesSupport.protectedFromAttackEffects(state,owner,pokemon))
            add(PokemonStatusEntry("Proteção","Efeitos de ataques adversários são prevenidos. Essa proteção, sozinha, não impede dano de ataques."))
        if(RulesSupport.protectedFromCounters(state,owner,pokemon,attack=false))
            add(PokemonStatusEntry("Proteção","Proteção contra marcadores de dano de ataques e habilidades adversários no Banco."))
        if(definition?.ability=="power-saver" && state.board(owner).active?.instanceId==pokemon.instanceId) {
            val count=RulesSupport.inPlay(state.board(owner)).count{RulesSupport.rocket(it.cardId,state.cardLookup)}
            if(count<4)add(PokemonStatusEntry("Ataque indisponível","Não pode atacar: há $count de 4 Pokémon da Equipe Rocket necessários em jogo."))
        }
    }
}.distinct()

@Composable internal fun PokemonTableStatus(state:GameState,pokemon:PokemonInPlay,showToolLabel:Boolean=true) {
    val names=LocalCardNames.current
    Column(Modifier.fillMaxWidth().testTag("pokemon-status-${pokemon.instanceId}"),verticalArrangement=Arrangement.spacedBy(1.dp)) {
        if(showToolLabel) pokemon.tool?.let{Text("🧰 ${names(it)}",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall,
            modifier=Modifier.testTag("pokemon-tool-${pokemon.instanceId}"))}
        pokemonPublicStatuses(state,pokemon).map{it.label}.distinct().forEach{label->
            Text(label,color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable internal fun PokemonInPlayDetails(state:GameState,pokemon:PokemonInPlay) {
    val names=LocalCardNames.current
    Column(Modifier.fillMaxWidth().testTag("pokemon-in-play-details"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(names(pokemon.cardId),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleSmall)
        Text("Dano: ${pokemon.damage}",style=MaterialTheme.typography.bodySmall)
        Text("Energias ligadas (${pokemon.energies.size} cartas)",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
        if(pokemon.energies.isEmpty())Text("Nenhuma Energia ligada.",style=MaterialTheme.typography.bodySmall)
        pokemon.energies.groupingBy{it.cardId}.eachCount().forEach{(id,count)->Text("$count × ${names(id)}",style=MaterialTheme.typography.bodySmall)}
        Text("Ferramentas ligadas",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
        pokemon.tool?.let{id->CardArtwork(id,false,100.dp)}
            ?: Text("Nenhuma Ferramenta ligada.",style=MaterialTheme.typography.bodySmall)
        Text("Estado do Pokémon",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
        Text(pokemonPublicStatuses(state,pokemon).map{it.label}.distinct().joinToString(" • ").ifBlank{"Normal"},style=MaterialTheme.typography.bodySmall)
    }
}
