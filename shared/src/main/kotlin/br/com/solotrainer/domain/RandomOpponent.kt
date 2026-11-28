package br.com.solotrainer.domain

import kotlin.random.Random

object RandomOpponent {
    const val OPTION_ID="@random-bot"
    fun choose(decks:List<Deck>,seed:Long,ready:(Deck)->Boolean=CardCatalog::supports):Deck {
        val pool=decks.filterNot{it.demonstration || DeckLibrary.isRetired(it)}.filter(ready).distinctBy(DeckLibrary::fingerprint)
        require(pool.isNotEmpty()){ "Nenhum deck compatível disponível para o sorteio." }
        return pool[Random(seed).nextInt(pool.size)]
    }
}
val TrainingSession.botDeckDisplayName:String get()=if(botDeckHidden)"Adversário surpresa" else botDeck.name
