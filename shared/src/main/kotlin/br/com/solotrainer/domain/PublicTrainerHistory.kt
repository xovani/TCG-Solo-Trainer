package br.com.solotrainer.domain

/** Publicly played Items/Supporters. No card movement and never a decision-provider input. */
object PublicTrainerHistory {
    fun record(state:GameState,player:PlayerId,card:CardDefinition,turn:Int):GameState {
        if(card.category!=CardCategory.TRAINER || (card.trainerKind ?: if(card.supporter)"Supporter" else "Item") !in setOf("Item","Supporter"))return state
        val rows=state.publicTrainerPlays.filter{it.turn==turn}.toMutableList()
        val index=rows.indexOfFirst{it.player==player && catalogKey(it.cardId)==catalogKey(card.id)}
        if(index<0)rows+=PublicItemPlay(player,turn,card.id) else rows[index]=rows[index].copy(quantity=rows[index].quantity+1)
        return state.copy(publicTrainerPlays=rows)
    }
}
