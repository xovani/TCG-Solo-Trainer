from pathlib import Path
root=Path(__file__).resolve().parents[1]/"shared/src/main/kotlin/br/com/solotrainer/domain"
def patch(file, old, new):
 p=root/file;s=p.read_text(encoding="utf-8")
 if s.count(old)!=1:raise ValueError(f'{file} expected unique: {old[:95]}, got {s.count(old)}')
 p.write_text(s.replace(old,new),encoding="utf-8")
 print(file,old[:85])
patch('Models.kt','    val publicItemPlays: List<PublicItemPlay> = emptyList(),',
'''    val publicItemPlays: List<PublicItemPlay> = emptyList(),
    /** Once-per-game Legacy Energy Prize reduction for each side. */
    val legacyPrizeUsed: Set<PlayerId> = emptySet(),''')
patch('Models.kt','data class StadiumCard(val cardId: CardId, val owner: PlayerId)',
'data class StadiumCard(val cardId: CardId, val owner: PlayerId, val otherHalf: CardId? = null)')
patch('VirtualBot.kt',"listOfNotNull(s.stadium?.takeIf { it.owner == PlayerId.BOT }?.cardId)",
"listOfNotNull(s.stadium?.takeIf { it.owner == PlayerId.BOT }?.cardId, s.stadium?.takeIf { it.owner == PlayerId.BOT }?.otherHalf)")
patch('RulesSupport.kt',
'!(s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "rocket-watchtower" && s.cardLookup.find(pokemon.cardId)?.type == EnergyType.COLORLESS)',
'''!(s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "rocket-watchtower" && s.cardLookup.find(pokemon.cardId)?.type == EnergyType.COLORLESS) &&
        !(s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "legendary-pyroduct" && (s.cardLookup.find(pokemon.cardId)?.stage ?: 0) > 0)''')
patch('RulesSupport.kt',
'''    fun protectedFromAttackEffects(s: GameState, owner: PlayerId, target: PokemonInPlay): Boolean =
        s.attackShields[target.instanceId] == s.turn.number || s.cardLookup.find(target.cardId)?.basic == true && rocket(target.cardId, s.cardLookup) &&
            inPlay(s.board(owner)).any { s.cardLookup.find(it.cardId)?.ability == "repelling-veil" }''',
'''    fun protectedFromAttackEffects(s: GameState, owner: PlayerId, target: PokemonInPlay): Boolean =
        (s.cardLookup.find(target.cardId)?.ability == "hide-n-sneak" && abilityEnabled(s, target)) ||
        s.attackShields[target.instanceId] == s.turn.number ||
        (s.cardLookup.find(target.cardId)?.basic == true && rocket(target.cardId, s.cardLookup) &&
            inPlay(s.board(owner)).any { s.cardLookup.find(it.cardId)?.ability == "repelling-veil" && abilityEnabled(s, it) })''')
patch('RulesSupport.kt',
'''    fun inPlay(board: PlayerBoard): List<PokemonInPlay> = listOfNotNull(board.active) + board.bench''',
'''    fun inPlay(board: PlayerBoard): List<PokemonInPlay> = listOfNotNull(board.active) + board.bench
    fun benchLimit(s: GameState, side: PlayerId): Int =
        if (s.stadium?.let { s.cardLookup.find(it.cardId)?.effect } == "area-zero" &&
            inPlay(s.board(side)).any { s.cardLookup.find(it.cardId)?.tera == true }) 8 else 5''')
patch('RulesSupport.kt',
'''        val remaining = energies.filterNot { rocketEnergy(it.cardId, catalog) }.mapNotNull({ energyType(it, catalog) }).toMutableList()
        var flexible = energies.count { rocketEnergy(it.cardId, catalog) } * 2''',
'''        val remaining = energies.filterNot { rocketEnergy(it.cardId, catalog) ||
            catalog.find(it.cardId)?.effect == "legacy-energy" }.mapNotNull({ energyType(it, catalog) }).toMutableList()
        var wild = energies.count { catalog.find(it.cardId)?.effect == "legacy-energy" }
        var flexible = energies.count { rocketEnergy(it.cardId, catalog) } * 2''')
patch('RulesSupport.kt',
'''                if (type !in setOf(EnergyType.PSYCHIC, EnergyType.DARKNESS) || flexible == 0) return false
                flexible--''',
'''                if (wild > 0) wild--
                else {
                    if (type !in setOf(EnergyType.PSYCHIC, EnergyType.DARKNESS) || flexible == 0) return false
                    flexible--
                }''')
patch('RulesSupport.kt',
'''        return remaining.size + flexible >= cost.count { it == EnergyType.COLORLESS }''',
'''        return remaining.size + flexible + wild >= cost.count { it == EnergyType.COLORLESS }''')
patch('RulesSupport.kt',
'''            "bonus-vs-ex-90" -> base + if (defender.identityName.endsWith(" ex")) 90 else 0''',
'''            "bonus-vs-ex-90" -> base + if (defender.identityName.endsWith(" ex")) 90 else 0
            "vengeful-anchor" -> base + if (state.board(actor).discard.count { state.cardLookup.find(it)?.ability == "hide-n-sneak" } >= 4) 140 else 0
            "myriad-leaf-shower" -> base + 30 * (state.board(actor).active!!.energies.size +
                (state.otherBoard(actor).active?.energies?.size ?: 0))
            "storm-emerald" -> (inPlay(state.board(actor)).sumOf { poke ->
                poke.energies.count { energy -> energyType(energy,state.cardLookup) in setOf(EnergyType.FIRE,EnergyType.LIGHTNING) }
            } * 50)''')
patch('RulesSupport.kt',
'''        return if (abilityEnabled(state, pokemon) && state.cardLookup.find(pokemon.cardId)?.ability == "seasoned" && attack.effect == "blood-moon")
            attack.cost.drop((6 - state.otherBoard(actor).prizesRemaining).coerceAtLeast(0)) else attack.cost''',
'''        return if (abilityEnabled(state, pokemon) && state.cardLookup.find(pokemon.cardId)?.ability == "seasoned" && attack.effect == "blood-moon")
            attack.cost.drop((6 - state.otherBoard(actor).prizesRemaining).coerceAtLeast(0))
        else if (abilityEnabled(state,pokemon) && state.cardLookup.find(pokemon.cardId)?.ability == "plasma-bane" &&
            attack.effect == "trifrost" && state.otherBoard(actor).discard.any { state.cardLookup.find(it)?.identityName?.contains("Colress",true) == true })
            listOf(EnergyType.COLORLESS)
        else attack.cost''')
patch('RulesSupport.kt',
'''        val printed = s.cardLookup.find(pokemon.cardId)!!.attacks
        val expanded = printed.flatMap { a -> expandCopiedAttack(s, owner, pokemon, a) }''',
'''        val definition = s.cardLookup.find(pokemon.cardId)!!
        val printed = definition.attacks
        val expanded = printed.flatMap { a -> expandCopiedAttack(s, owner, pokemon, a) } +
            (if (definition.ability == "memory-helix" && abilityEnabled(s,pokemon))
                s.board(owner).bench.flatMap { benched ->
                    s.cardLookup.find(benched.cardId)?.attacks.orEmpty().map {
                        it.copy(id = "mew:${benched.instanceId}:${it.id}",
                            name = "${definition.originalName} → ${it.name}")
                    }
                } else emptyList())''')
patch('RulesSupport.kt',
'''        val known = knownCards(state.board(player)) + (if (player == PlayerId.BOT) state.botPrivateHand else emptyList()) +
            listOfNotNull(state.stadium?.takeIf { it.owner == player }?.cardId) +''',
'''        val known = knownCards(state.board(player)) + (if (player == PlayerId.BOT) state.botPrivateHand else emptyList()) +
            listOfNotNull(state.stadium?.takeIf { it.owner == player }?.cardId, state.stadium?.takeIf { it.owner == player }?.otherHalf) +''')
