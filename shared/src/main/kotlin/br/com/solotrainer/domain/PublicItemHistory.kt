package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

/** Metadados públicos de apresentação. Não constituem uma zona nem são enviados ao decisor. */
@Serializable
data class PublicItemPlay(val player: PlayerId, val turn: Int, val cardId: CardId, val quantity: Int = 1)

object PublicItemHistory {
    fun record(state: GameState, player: PlayerId, card: CardDefinition, turn: Int): GameState {
        val kind=card.trainerKind ?: if(card.supporter) "Supporter" else "Item"
        return if(card.category==CardCategory.TRAINER && kind=="Item") append(state,player,card.id,turn) else state
    }
    fun recordPhysical(state: GameState, player: PlayerId, card: PhysicalCard, turn: Int): GameState =
        if(card.category==CardCategory.TRAINER && card.trainerKind=="Item") append(state,player,card.id,turn) else state

    private fun append(state: GameState, player: PlayerId, id: CardId, turn: Int): GameState {
        val records=state.publicItemPlays.filter { it.turn==turn }.toMutableList()
        val index=records.indexOfFirst { it.player==player && catalogKey(it.cardId)==catalogKey(id) }
        if(index<0) records+=PublicItemPlay(player,turn,id)
        else records[index]=records[index].copy(quantity=records[index].quantity+1)
        return state.copy(publicItemPlays=records)
    }
}
