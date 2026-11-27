package br.com.solotrainer.domain

/** Complete reviewed texts; changed clauses never inherit a handler by name. */
object AutomaticTrainerTemplates {
    data class Template(val name: String, val kind: String, val text: String, val effect: String? = null,
        val legacy: TrainerEffect? = null, val aceSpec: Boolean = false)
    val entries = listOf(
        Template("Fighting Gong", "Item", "Search your deck for a Basic {F} Energy card or a Basic {F} Pok\u00e9mon, reveal it, and put it into your hand. Then, shuffle your deck.", "gong", aceSpec = false),
        Template("Lillie's Determination", "Supporter", "Shuffle your hand into your deck. Then, draw 6 cards. If you have exactly 6 Prize cards remaining, draw 8 cards instead.", "lillie", aceSpec = false),
        Template("Iris's Fighting Spirit", "Supporter", "You can use this card only if you discard another card from your hand.\n\nDraw cards until you have 6 cards in your hand.", "iris", aceSpec = false),
        Template("Boss's Orders", "Supporter", "Switch in 1 of your opponent's Benched Pok\u00e9mon to the Active Spot.", "gust", aceSpec = false),
        Template("Surfer", "Supporter", "Switch your Active Pok\u00e9mon with 1 of your Benched Pok\u00e9mon. If you do, draw cards until you have 5 cards in your hand.", "surfer", aceSpec = false),
        Template("Gravity Mountain", "Stadium", "Each Stage 2 Pok\u00e9mon in play (both yours and your opponent's) gets -30 HP.", "gravity", aceSpec = false),
        Template("Premium Power Pro", "Item", "During this turn, attacks used by your {F} Pok\u00e9mon do 30 more damage to your opponent's Active Pok\u00e9mon (before applying Weakness and Resistance).", "power", aceSpec = false),
        Template("Ultra Ball", "Item", "You can use this card only if you discard 2 other cards from your hand.\n\nSearch your deck for a Pok\u00e9mon, reveal it, and put it into your hand. Then, shuffle your deck.", "ultra", aceSpec = false),
        Template("Night Stretcher", "Item", "Put a Pok\u00e9mon or a Basic Energy card from your discard pile into your hand.", "stretcher", aceSpec = false),
        Template("Secret Box", "Item", "You can use this card only if you discard 3 other cards from your hand.\n\nSearch your deck for an Item card, a Pok\u00e9mon Tool card, a Supporter card, and a Stadium card, reveal them, and put them into your hand. Then, shuffle your deck.", "box", aceSpec = true),
        Template("Switch", "Item", "Switch your Active Pok\u00e9mon with 1 of your Benched Pok\u00e9mon.", "switch", aceSpec = false),
        Template("Air Balloon", "Tool", "The Retreat Cost of the Pok\u00e9mon this card is attached to is {C}{C} less.", "balloon", aceSpec = false),
        Template("Arven", "Supporter", "Search your deck for an Item card and a Pok\u00e9mon Tool card, reveal them, and put them into your hand. Then, shuffle your deck.", "arven", aceSpec = false),
        Template("Iono", "Supporter", "Each player shuffles their hand and puts it on the bottom of their deck. If either player put any cards on the bottom of their deck in this way, each player draws a card for each of their remaining Prize cards.", "iono", aceSpec = false),
        Template("Mela", "Supporter", "You can use this card only if any of your Pok\u00e9mon were Knocked Out during your opponent's last turn.\n\nAttach a Basic {R} Energy card from your discard pile to 1 of your Pok\u00e9mon. If you do, draw cards until you have 6 cards in your hand.", "mela", aceSpec = false),
        Template("Professor Turo's Scenario", "Supporter", "Put 1 of your Pok\u00e9mon in play into your hand. (Discard all cards attached to that Pok\u00e9mon.)", "turo", aceSpec = false),
        Template("Buddy-Buddy Poffin", "Item", "Search your deck for up to 2 Basic Pok\u00e9mon with 70 HP or less and put them onto your Bench. Then, shuffle your deck.", "poffin", aceSpec = false),
        Template("Earthen Vessel", "Item", "You can use this card only if you discard another card from your hand.\n\nSearch your deck for up to 2 Basic Energy cards, reveal them, and put them into your hand. Then, shuffle your deck.", "vessel", aceSpec = false),
        Template("Rare Candy", "Item", "Choose 1 of your Basic Pok\u00e9mon in play. If you have a Stage 2 card in your hand that evolves from that Pok\u00e9mon, put that card onto the Basic Pok\u00e9mon to evolve it, skipping the Stage 1. You can't use this card during your first turn or on a Basic Pok\u00e9mon that was put into play this turn.", "candy", aceSpec = false),
        Template("Counter Catcher", "Item", "You can use this card only if you have more Prize cards remaining than your opponent.\n\nSwitch in 1 of your opponent's Benched Pok\u00e9mon to the Active Spot.", "catcher", aceSpec = false),
        Template("Super Rod", "Item", "Shuffle up to 3 in any combination of Pok\u00e9mon and Basic Energy cards from your discard pile into your deck.", "rod", aceSpec = false),
        Template("Unfair Stamp", "Item", "You can use this card only if any of your Pok\u00e9mon were Knocked Out during your opponent's last turn.\n\nEach player shuffles their hand into their deck. Then, you draw 5 cards, and your opponent draws 2 cards.", "stamp", aceSpec = true),
        Template("Rescue Board", "Tool", "The Retreat Cost of the Pok\u00e9mon this card is attached to is {C} less. If that Pok\u00e9mon's remaining HP is 30 or less, it has no Retreat Cost.", "rescue", aceSpec = false),
        Template("Technical Machine: Devolution", "Tool", "The Pok\u00e9mon this card is attached to can use the attack on this card. (You still need the necessary Energy to use this attack.) If this card is attached to 1 of your Pok\u00e9mon, discard it at the end of your turn.", "tm-devolution", aceSpec = false),
        Template("Technical Machine: Evolution", "Tool", "The Pok\u00e9mon this card is attached to can use the attack on this card. (You still need the necessary Energy to use this attack.) If this card is attached to 1 of your Pok\u00e9mon, discard it at the end of your turn.", "tm-evolution", aceSpec = false),
        Template("Nemona", "Supporter", "Draw 3 cards.", legacy = TrainerEffect.DRAW_3),
        Template("Potion", "Item", "Heal 30 damage from 1 of your Pok\u00e9mon.", legacy = TrainerEffect.HEAL_30),
    )
}
