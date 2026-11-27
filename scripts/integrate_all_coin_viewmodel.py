from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/ui/TrainerViewModel.kt'
s=p.read_text(encoding='utf-8')
a=s.index('    /** Reuse the native virtual coin for the actual Hammer effect')
b=s.index('    fun flipGuidedCoin()',a)
replacement='''    /** Central RNG: all attack, Trainer and Ability coins use one audited native path. */
    fun flipPendingEffectCoin() = work {
        val session = active.value ?: error("Abra uma partida.")
        val step = session.state.effects.firstOrNull()
        require(step?.kind == "coin" && session.botAcknowledgement == null) {
            "Não existe lançamento de moeda pendente."
        }
        val face = guidedCoin.flip()
        val outcome = if (face == CoinFace.HEADS) "heads" else "tails"
        val description = when (step.sourceId?.substringAfter("nov:")?.substringBefore(':')) {
            "hammer" -> "Martelo Esmagador"
            "dig-shield" -> "Proteção do ataque"
            "crunch-coin" -> "Descarte de Energia"
            "imitate-opponent" -> "Cópia de ataque"
            else -> "Efeito de carta (moedas restantes: §{step.count})"
        }
        val audit = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
            InformationOrigin.ENGINE_VERIFIED,
            "Moeda virtual (§{description}): §{face.label}. Resultado sorteado e aplicado pelo aplicativo.")
        applyAndSave(session, GameAction.ResolveEffect(option = outcome),
            session.state.copy(events = session.state.events + audit))
    }

    fun flipPendingHammerCoin() = flipPendingEffectCoin()

    /** Samples each required checkup coin independently, in one undoable move. */
    fun resolveCheckupWithVirtualCoins() = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme a ação anterior." }
        require(session.state.betweenTurns && session.state.checkupPending) { "Checape não disponível." }
        val keys = RulesSupport.checkupCoins(session.state)
        val outcomes = keys.associateWith { guidedCoin.flip() == CoinFace.HEADS }
        applyAndSave(session, GameAction.ResolveCheckup(outcomes))
    }

'''.replace('§','$')
s=s[:a]+replacement+s[b:]
original='''    fun apply(action: GameAction) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima ação." }
        applyAndSave(session, action)
    }'''
new='''    fun apply(action: GameAction) = work {
        val session = active.value ?: error("Abra uma partida.")
        require(session.botAcknowledgement == null) { "Confirme Ciente antes da próxima ação." }
        val confused = action is GameAction.Attack &&
            SpecialCondition.CONFUSED in session.state.board(session.state.actingPlayer).active?.conditions.orEmpty()
        if (confused) {
            val face = guidedCoin.flip()
            val event = GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
                InformationOrigin.ENGINE_VERIFIED,
                "Moeda virtual (Confusão): §{face.label}. Sorteada pelo aplicativo.")
            applyAndSave(session, (action as GameAction.Attack).copy(confusionHeads = face == CoinFace.HEADS),
                session.state.copy(events = session.state.events + event))
        } else applyAndSave(session, action)
    }'''.replace('§','$')
assert s.count(original)==1
s=s.replace(original,new)
original='''        val action = pending.action.action.let { if (it is GameAction.Attack) it.copy(confusionHeads = confusionHeads) else it }'''
new='''        val botConfused = pending.action.action is GameAction.Attack &&
            SpecialCondition.CONFUSED in session.state.bot.active?.conditions.orEmpty()
        val coin = if (botConfused) guidedCoin.flip() else null
        val action = pending.action.action.let {
            if (it is GameAction.Attack && botConfused) it.copy(confusionHeads = coin == CoinFace.HEADS) else it
        }
        val coinEvent = coin?.let { GameEvent(id(), session.state.turn.number, System.currentTimeMillis(),
            InformationOrigin.ENGINE_VERIFIED,
            "Moeda virtual (Confusão do BOT): §{it.label}. Sorteada pelo aplicativo.") }'''.replace('§','$')
assert s.count(original)==1
s=s.replace(original,new)
original='''applyAndSave(session, action, session.state.copy(events = session.state.events + event,
            botDecisionHistory = (session.state.botDecisionHistory + BotDecisionRecord.from(session.state.turn.number, action)).takeLast(64)), acknowledgeBot = true)'''
new='''applyAndSave(session, action, session.state.copy(events = session.state.events + event + listOfNotNull(coinEvent),
            botDecisionHistory = (session.state.botDecisionHistory + BotDecisionRecord.from(session.state.turn.number, action)).takeLast(64)), acknowledgeBot = true)'''
assert s.count(original)==1
s=s.replace(original,new)
p.write_text(s,encoding='utf-8')
print('Universal coin RNG integrated: effects, confusion attack, BOT confusion and checkup.')
