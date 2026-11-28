package br.com.solotrainer.domain

/** Coverage is executable release metadata, independent of downloaded descriptions and language. */
object RulesCoverage {
    const val VERSION = "2026-10-15.4"
    // Explicit capabilities: adding a catalog row alone must never enable an unknown handler.
    val trainerEffects = setOf("arven", "balloon", "box", "candy", "catcher", "gong", "gravity", "gust",
        "iono", "iris", "lillie", "mela", "poffin", "power", "rescue", "rod", "stamp", "stretcher",
        "surfer", "switch", "tm-devolution", "tm-evolution", "turo", "ultra", "vessel", "auto-program",
        "waitress", "judge", "az", "gwynn", "drayton", "brock", "metal-lab", "deduction", "iron-defender", "energy-search",
        "rocket-energy", "rocket-ariana", "rocket-proton", "rocket-archer", "rocket-giovanni", "rocket-petrel", "rocket-transceiver", "rocket-factory", "energy-switch", "scramble-switch",
        "dawn", "hilda", "poke-pad", "cyrano", "eri", "lana-aid", "sacred-ash", "wondrous-patch", "n-pp-up", "janine", "black-belt", "wally-compassion", "special-red-card",
        "adventure-lantern", "hero-cape", "legendary-pyroduct", "area-zero", "ciphermaniac", "explorers-guidance", "academy-night", "legacy-energy", "boomerang-energy", "battle-cage", "rocket-watchtower", "lucky-helmet", "binding-mochi", "punk-helmet", "telepathic-energy", "enriching-energy", "bug-set", "crispin", "crushing-hammer", "emcee", "emma", "energy-swatter", "energy-switch", "haban-berry", "lacey", "lumiose", "maximum-belt", "naveen", "prism-tower", "risky-ruins", "rosa", "salvatore", "skull-fossil", "tarragon", "thick-scale", "youngster")
    val attackEffects = setOf("aura", "blood-moon", "cooldown", "cosmic", "devolution", "phantom", "snipe", "tm-evolve", "triple",
        "bonus-vs-ex-90", "revenge-ko-120", "storm-emerald", "talon-hunt", "healing-feathers", "rapid-fire-combo", "icicle-loop", "myriad-leaf-shower", "return-3-and-snipe", "forced-switch", "discard-3-metal-plus-150", "snipe-ex-210", "find-any-card", "vengeful-anchor", "place-one-counter", "hide-counter-sweep", "recover-pokemon-attack", "slowking-seek", "trifrost", "mew-teleport", "special-energy-bonus", "energy-snipe", "find-friend", "steel-cutter", "memory-lock", "no-attack", "coated",
        "discard-defender-energy", "raging-hammer", "corner", "draw-three", "tool-drop", "mirror-metal",
        "erasure-ball", "rocket-rush", "assassins-return", "confuse", "poison", "dark-frost", "gemstone-mimicry",
        "powerful-hand", "full-moon-rondo", "powerful-rage", "irritated-outburst", "shred", "night-joker", "thieving-swipe", "tuck-tail", "abundant-harvest", "battle-claw", "bench-charge", "call-family", "corner", "crunch-coin", "dig-shield", "earthquake", "gaia-impact", "ignore-resistance", "imitate-opponent", "item-lock", "land-collapse", "no-attack", "powerful-rage", "push-down", "settle-score", "stony-kick")
    val abilities = setOf("rulers-roar", "excited-dive", "golden-flame", "run-errand", "snow-sink", "rapid-vernier", "teal-dance", "hide-n-sneak", "memory-helix", "plasma-bane", "skyliner", "customers", "fez", "hariyama", "lunar", "recon", "seasoned", "xatu", "auto-ability",
        "startling-drop", "metal-bridge", "supreme-overlord", "protective-bell",
        "power-saver", "charging-up", "biting-spree", "sneaky-bite", "repelling-veil",
        "psychic-draw-2", "psychic-draw-3", "run-away-draw", "fairy-zone", "ace-nullifier", "trade", "adrena-brain", "subjugating-chains", "last-ditch-catch", "cynthia-search", "evolution-guidance", "lustrous-assist", "recon", "spiny-skull")
    private val leagueEffects=LeagueDeckEffects.trainerCapabilities
    private val leagueAbilities=LeagueDeckEffects.abilityCapabilities
    private val leagueAttacks=LeagueDeckEffects.attackCapabilities
    fun implemented(card: CardDefinition): Boolean = card.validated &&
        (card.effect == null || card.effect in trainerEffects+leagueEffects) &&
        (card.ability == null || card.ability in abilities+leagueAbilities) &&
        card.attacks.all { (it.effect == null || it.effect in attackEffects+leagueAttacks) && (it.program == null || it.program.attackValid()) } &&
        (card.ability != "auto-ability" || card.abilityProgram?.abilityValid() == true) &&
        (card.effect != "auto-program" || card.automaticRule?.let { it.compiler == AutomaticRules.VERSION && it.program?.trainerValid() == true } == true)
    data class Report(val total: Int, val implemented: Int, val pending: List<CardId>, val ready: Boolean)
    fun forDeck(deck: Deck): Report {
        val resolved = CardCatalog.resolve(deck)
        val pending = resolved.entries.filter { !implemented(it.card) }.map { it.card.id }.distinctBy(::catalogKey)
        return Report(deck.total, resolved.entries.filter { implemented(it.card) }.sumOf { it.quantity }, pending,
            !deck.demonstration && CardCatalog.supports(resolved))
    }
}
