package br.com.solotrainer.domain

/** Synthetic teaching fixtures. These definitions do not describe official cards. */
object DemoCatalog {
    val pokemon = (1..4).map { index ->
        CardDefinition(
            CardId("DEMO", "00$index"), "Criatura fictícia $index", CardCategory.POKEMON,
            copyLimit = 4, prizeValue = 1, validated = true, basic = true,
            hp = 60 + index * 10, attackCost = if (index <= 2) 1 else 2,
            attackDamage = index * 10,
            retreatCost = 1,
        )
    }
    val energy = CardDefinition(CardId("DEMO", "097"), "Energia fictícia", CardCategory.ENERGY, copyLimit = 60, validated = true)
    val cards = pokemon + energy
    fun find(id: CardId): CardDefinition? = cards.find { it.id == id }
    fun decks(): List<Deck> = listOf("a", "b").map { suffix ->
        Deck("demo-$suffix", "Demonstração fictícia ${suffix.uppercase()}", pokemon.map { DeckEntry(it, 4) } + DeckEntry(energy, 44), true)
    }
    fun isAuthentic(deck: Deck): Boolean = deck.demonstration && deck.total == 60 &&
        deck.entries.all { it.card == find(it.card.id) } &&
        deck.entries.groupBy { it.card.id }.all { (_, entries) -> entries.sumOf { it.quantity } <= (entries.first().card.copyLimit ?: 0) }
}
