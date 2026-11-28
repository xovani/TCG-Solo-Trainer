package br.com.solotrainer.domain

/** Curated native rules; Portuguese artwork is packaged separately in card-images. */
object CardCatalog {
    const val REAL_RULESET = "selected-real-v1"
    private fun source(set: String, number: String) = "https://assets.pokemon.com/assets/cms2/img/cards/web/$set/${set}_EN_$number.png"
    private fun pokemon(set: String, number: String, name: String, hp: Int, type: EnergyType, weakness: EnergyType,
        retreat: Int, from: String? = null, attacks: List<AttackDefinition>): CardDefinition = CardDefinition(
        CardId(if (set == "SV01") "SVI" else "OBF", number.padStart(3, '0')), name,
        CardCategory.POKEMON, 4, 1, true, from == null, hp, retreatCost = retreat,
        type = type, evolvesFrom = from, attacks = attacks, weakness = weakness, source = source(set, number),
    )
    private val realPokemon = listOf(
        pokemon("SV01", "63", "Magnemite", 60, EnergyType.LIGHTNING, EnergyType.FIGHTING, 1, attacks = listOf(
            AttackDefinition("magnetic-switch", "Magnetic Switch", listOf(EnergyType.COLORLESS), 0, switchSelf = true),
            AttackDefinition("electro-ball", "Electro Ball", listOf(EnergyType.LIGHTNING), 10))),
        pokemon("SV01", "64", "Magneton", 90, EnergyType.LIGHTNING, EnergyType.FIGHTING, 2, "Magnemite", listOf(
            AttackDefinition("lightning-ball", "Lightning Ball", listOf(EnergyType.LIGHTNING), 20),
            AttackDefinition("explosion", "Explosion", List(2) { EnergyType.LIGHTNING }, 90, recoil = 90))),
        pokemon("SV03", "26", "Charmander", 60, EnergyType.FIRE, EnergyType.WATER, 1, attacks = listOf(
            AttackDefinition("heat-tackle", "Heat Tackle", listOf(EnergyType.FIRE), 30, recoil = 10))),
        pokemon("SV03", "27", "Charmeleon", 90, EnergyType.FIRE, EnergyType.WATER, 2, "Charmander", listOf(
            AttackDefinition("heat-tackle", "Heat Tackle", List(2) { EnergyType.FIRE }, 70, recoil = 20))),
    )
    private val trainers = listOf(
        Triple("188", "Potion", TrainerEffect.HEAL_30), Triple("194", "Switch", TrainerEffect.SWITCH), Triple("180", "Nemona", TrainerEffect.DRAW_3),
    ).map { (number, name, effect) -> CardDefinition(CardId("SVI", number), name, CardCategory.TRAINER, 4,
        validated = true, trainerEffect = effect, supporter = effect == TrainerEffect.DRAW_3, source = source("SV01", number)) }
    val energies = listOf(EnergyType.FIRE to "002", EnergyType.LIGHTNING to "004").map { (type, number) ->
        CardDefinition(CardId("SVE", number), if (type == EnergyType.FIRE) "Basic Fire Energy" else "Basic Lightning Energy",
            CardCategory.ENERGY, 60, validated = true, energyType = type,
            source = "https://www.pokemon.com/static-assets/content-assets/cms2/pdf/trading-card-game/checklist/prize_pack_series_5_web_cardlist_en.pdf")
    }
    val realCards = (realPokemon + trainers + energies + ExpandedCatalog.cards + DialgaCatalog.cards + RocketCatalog.cards + TrainingDeckCatalog.cards + NovemberCatalog.cards + TwoNewDeckCatalog.cards + RemainingDeckCatalog.cards + RocketGustavoCatalog.cards + LeagueDeckCatalog.cards).distinctBy { key(it.id) }
    val referenceList: String get() = (realPokemon + trainers).joinToString("\n") { "4 ${it.originalName} ${it.id.setCode} ${it.id.number}" } +
        "\n" + energies.joinToString("\n") { "16 ${it.originalName} ${it.id.setCode} ${it.id.number}" }
    private data class AutomaticCatalog(val cards: List<CardDefinition>, val names: Map<String, Set<String>>)
    @Volatile private var automaticCatalog = AutomaticCatalog(emptyList(), emptyMap())
    fun installAutomatic(cards: List<CardDefinition>, names: Map<String, Set<String>> = emptyMap()) {
        require(cards.all { it.automaticRule?.compiler == AutomaticRules.VERSION })
        automaticCatalog = AutomaticCatalog(cards.filter { c -> realCards.none { key(it.id) == key(c.id) } }.toList(), names.mapValues { it.value.toSet() })
    }
    val all get() = DemoCatalog.cards + realCards + automaticCatalog.cards
    private fun key(id: CardId): Pair<String, String> = id.setCode.uppercase(java.util.Locale.ROOT) to
        if (id.number.all(Char::isDigit)) id.number.trimStart('0').ifEmpty { "0" } else id.number
    fun find(id: CardId): CardDefinition? = all.firstOrNull { key(it.id) == key(id) }
    fun matchesName(card: CardDefinition): Boolean {
        val aliases = when (card.identityName) {
            "Potion" -> setOf("Poção")
            "Switch" -> setOf("Substituição")
            "Nemona" -> setOf("Noêmia")
            "Basic Fire Energy" -> setOf("Basic {R} Energy")
            "Basic Lightning Energy" -> setOf("Basic {L} Energy")
            "Basic Fighting Energy" -> setOf("Basic {F} Energy")
            "Basic Psychic Energy" -> setOf("Basic {P} Energy")
            else -> emptySet()
        }
        val symbol = mapOf(EnergyType.GRASS to "G", EnergyType.FIRE to "R", EnergyType.WATER to "W", EnergyType.LIGHTNING to "L", EnergyType.PSYCHIC to "P", EnergyType.FIGHTING to "F", EnergyType.DARKNESS to "D", EnergyType.METAL to "M", EnergyType.FAIRY to "Y")[card.energyType]
        val energyAliases = if (card.automaticRule != null && symbol != null) setOf("Basic {$symbol} Energy", "Basic ${card.identityName}") else emptySet()
        return (aliases + energyAliases + card.identityName + ExpandedCatalog.aliases[catalogKey(card.id)].orEmpty() + DialgaCatalog.aliases[catalogKey(card.id)].orEmpty() + RocketCatalog.aliases[catalogKey(card.id)].orEmpty() + (TrainingDeckCatalog.aliases + NovemberCatalog.aliases + TwoNewDeckCatalog.aliases + RemainingDeckCatalog.aliases + RocketGustavoCatalog.aliases + LeagueDeckCatalog.aliases)[catalogKey(card.id)].orEmpty() + automaticCatalog.names[catalogKey(card.id)].orEmpty()).any { it.replace('’', '\'').equals(card.originalName.replace('’', '\''), true) }
    }
    fun resolve(card: CardDefinition): CardDefinition = find(card.id)?.takeIf { it.id.setCode != "DEMO" }
        ?.copy(id = card.id, originalName = card.originalName) ?: if (card.additionalRule != null && RulesCoverage.implemented(card)) card else card.copy(validated = false)
    fun resolve(deck: Deck): Deck = if (deck.demonstration) deck else deck.copy(entries = deck.entries.map { it.copy(card = resolve(it.card)) })
    fun cardsFor(state: GameState, actor: PlayerId): List<CardDefinition> =
        (if (actor == PlayerId.BOT) state.botDeckEntries else state.humanDeckEntries).map { it.card }.distinctBy { it.id }
    fun supports(state: GameState): Boolean = state.demonstrated || state.ruleset == REAL_RULESET
    fun supports(deck: Deck): Boolean = if (deck.demonstration) DemoCatalog.isAuthentic(deck) else DeckValidator.validate(resolve(deck)).readyForValidatedGame
    fun attacks(card: CardDefinition): List<AttackDefinition> = if (card.id.setCode == "DEMO")
        listOf(AttackDefinition("demo-attack", "Ataque fictício", List(card.attackCost ?: 0) { EnergyType.COLORLESS }, card.attackDamage ?: 0)) else card.attacks
    fun label(id: CardId): String = find(id)?.originalName ?: "${id.setCode} ${id.number} (não resolvida)"
}
