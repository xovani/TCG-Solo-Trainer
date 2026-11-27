from pathlib import Path
root=Path(__file__).resolve().parents[1]/'shared/src/main/kotlin/br/com/solotrainer/domain'
def p(file,a,b):
 path=root/file;txt=path.read_text(encoding='utf-8')
 n=txt.count(a)
 if n!=1:raise RuntimeError(f'{file} expected1 got{n}: {a[:120]}')
 path.write_text(txt.replace(a,b),encoding='utf-8')
 print(file,a[:85])
p('DeckEffects.kt','    val november = NovemberEffects(this, catalog, nextId)',
'''    val november = NovemberEffects(this, catalog, nextId)
    val four = FourDeckEffects(this, catalog, nextId)''')
p('DeckEffects.kt','"poffin" -> c.basic && c.hp!! <= 70','"poffin" -> c.basic && c.hp!! <= 70')
p('DeckEffects.kt','"cynthia" -> c.category == CardCategory.POKEMON','"cynthia" -> c.category == CardCategory.POKEMON')
p('DeckEffects.kt','"basic-pokemon" -> c.basic','"basic-pokemon" -> c.basic')
p('DeckEffects.kt','"waitress", "drayton", "deduction", "brock", "energy-search", "adventure-lantern" -> deck > 0',
''' "waitress", "drayton", "deduction", "brock", "energy-search", "adventure-lantern" -> deck > 0''')
# Use the four-deck special trainer gating, falling back to legacy validated behavior.
p('DeckEffects.kt','else -> november.allowed(s, c) ?: false','else -> four.trainerAllowed(s, c) ?: november.allowed(s, c) ?: false')
p('DeckEffects.kt','"poffin" -> b.bench.size < 5 && deck > 0',
'"poffin" -> b.bench.size < RulesSupport.benchLimit(s,p) && deck > 0')
p('DeckEffects.kt',
'''        val p = state.turn.actor; val c = card(a.cardId)
        var s = consume(state, p, a.cardId)''',
'''        val p = state.turn.actor; val c = card(a.cardId)
        if(c.effect=="legendary-pyroduct")return four.playPairedStadium(state,a)
        var s = consume(state, p, a.cardId)''')
p('DeckEffects.kt','discard = s.board(old.owner).discard + old.cardId','discard = s.board(old.owner).discard + listOfNotNull(old.cardId,old.otherHalf)')
p('DeckEffects.kt','else -> november.trainerSteps(s, c.effect!!) ?: error("Efeito não implementado: ${c.effect}")',
'''else -> four.trainerSteps(s,c.effect!!) ?: november.trainerSteps(s,c.effect!!)
                ?: error("Efeito não implementado: ${c.effect}")''')
p('DeckEffects.kt','else -> november.abilityAllowed(s, p, pokemon) ?: false','else -> four.abilityAllowed(s,p,pokemon) ?: november.abilityAllowed(s, p, pokemon) ?: false')
p('DeckEffects.kt','else -> november.abilitySteps(s, pokemon) ?: error("Habilidade não disponível")',
'''else -> four.abilitySteps(s,pokemon) ?: november.abilitySteps(s, pokemon) ?: error("Habilidade não disponível")''')
p('DeckEffects.kt','return enqueue(s, steps)\n    }\n    fun evolve(s: GameState', 'return enqueue(four.useAbilityMark(s,pokemon), steps)\n    }\n    fun evolve(s: GameState')
p('DeckEffects.kt',
'''        else -> s
    }
    fun attachedFromHand(s: GameState''',
'''        else -> four.playedBasic(s,id)
    }
    fun attachedFromHand(s: GameState''')
p('DeckEffects.kt',
'''        var s = state
        if (SpecialCondition.CONFUSED in active.conditions''',
'''        four.attackOverride(state,a,attack)?.let { return normalize(it) }
        var s = state
        if (SpecialCondition.CONFUSED in active.conditions''')
p('DeckEffects.kt','else -> november.attackSteps(s, attack) ?: emptyList()',
'else -> four.attackSteps(s,attack) ?: november.attackSteps(s, attack) ?: emptyList()')
p('DeckEffects.kt',
'''        if (november.handles(step)) return november.choices(s)''',
'''        if (four.handles(step)) return four.choices(s)
        if (november.handles(step)) return november.choices(s)''')
p('DeckEffects.kt',
'''        if (november.handles(step)) return normalize(november.resolve(state, a))''',
'''        if (four.handles(step)) return normalize(four.resolve(state,a))
        if (november.handles(step)) return normalize(november.resolve(state, a))''')
p('DeckEffects.kt',
'''        val step = s.effects.first()
        if (step.kind == "training-reveal-hand")''',
'''        val step = s.effects.first()
        if (step.kind.startsWith("four-") && step.kind in setOf("four-slowking-top","four-explorers-look"))
            return normalize(four.recordPeek(s,a.cardId))
        if (step.kind == "training-reveal-hand")''')
p('DeckEffects.kt',
'''            val automatic = november.automatic(s)
            if (automatic != null) { s = automatic; continue }''',
'''            val autoFour = four.automatic(s)
            if(autoFour != null) {s = autoFour;continue}
            val automatic = november.automatic(s)
            if (automatic != null) { s = automatic; continue }''')
p('DeckEffects.kt',
'''if ((november.handles(step) || dialga.handles(step) || rocket.handles(step) || training.handles(step)) && choices.isNotEmpty()) {''',
'''if ((four.handles(step) || november.handles(step) || dialga.handles(step) || rocket.handles(step) || training.handles(step)) && choices.isNotEmpty()) {''')
p('DeckEffects.kt',
'''s = if (november.handles(step)) november.resolve(s, choices.first().action as GameAction.ResolveEffect)''',
'''s = if(four.handles(step))four.resolve(s,choices.first().action as GameAction.ResolveEffect)
                                else if (november.handles(step)) november.resolve(s, choices.first().action as GameAction.ResolveEffect)''')
p('DeckEffects.kt',
'''if (p == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady)''',
'''if (p == PlayerId.BOT && step.kind in setOf("search", "evolve-deck") && !step.candidatesReady)''')
p('DeckEffects.kt',
'''        if (attack.effect == "triple") return enqueue(s.copy(betweenTurns = true, checkupPending = true), listOf(EffectStep("coin", p, 3, sourceId = active.instanceId)))''',
'''        if (attack.effect == "triple") return enqueue(s.copy(betweenTurns = true, checkupPending = true), listOf(EffectStep("coin", p, 3, sourceId = active.instanceId)))''')
