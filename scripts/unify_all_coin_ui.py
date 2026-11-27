from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/main/java/br/com/solotrainer/ui'
def change(file,old,new,count=1):
 p=r/file;s=p.read_text(encoding='utf-8')
 old=old.replace('§','$');new=new.replace('§','$')
 n=s.count(old)
 assert n==count,(file,n,old[:100])
 p.write_text(s.replace(old,new),encoding='utf-8')
 print('UI',file,flush=True)
change('EffectControls.kt','"coin" -> "Lance as moedas físicas: faltam §{step.count}. Informe cada resultado; o BOT não escolhe as moedas."',
       '"coin" -> "Moeda virtual: §{step.count} lançamento(s) restante(s). O aplicativo sorteará e aplicará o resultado da carta."')
change('EffectControls.kt','''    if (step.kind == "coin") {
        var coin by remember(state) { mutableStateOf<Boolean?>(null) }
        CoinChoice("Resultado da moeda física", coin) { coin = it }
        Button(onClick = { model.apply(GameAction.ResolveEffect(option = if (coin == true) "heads" else "tails")) }, enabled = coin != null && !busy) { Text("Confirmar moeda do ataque") }
    }''','''    if (step.kind == "coin") {
        Button(onClick = model::flipPendingEffectCoin, enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("effect-coin-roll")) {
            Text("🪙 Jogar moeda no aplicativo")
        }
        state.events.lastOrNull { it.description.startsWith("Moeda virtual (") }?.let {
            Text(it.description, style = MaterialTheme.typography.bodySmall)
        }
    }''')
# required testTag import
change('EffectControls.kt','import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport androidx.compose.ui.platform.testTag')
change('RealRuleControls.kt','''internal fun CheckupControls(state: GameState, busy: Boolean, apply: (GameAction) -> Unit) {
    val required = RulesSupport.checkupCoins(state)
    var results by remember(state) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    InfoCard("Checape Pokémon • entre turnos", "Informe somente as moedas efetivamente lançadas. Envenenado e Queimado aplicam contadores de dano; não são dano de ataque.")
    required.forEach { key ->
        val (player, condition) = key.split(':')
        CoinChoice("§{PlayerId.valueOf(player).label} · §{RulesSupport.conditionName(SpecialCondition.valueOf(condition))}", results[key]) { results = results + (key to it) }
    }
    ActionButton("Confirmar moedas e resolver Checape", !busy && required.all { it in results }) { apply(GameAction.ResolveCheckup(results)) }
}''','''internal fun CheckupControls(state: GameState, busy: Boolean, resolve: () -> Unit) {
    val required = RulesSupport.checkupCoins(state)
    InfoCard("Checape Pokémon • entre turnos",
        "O aplicativo sorteará cada moeda necessária de forma independente, aplicando a regra automaticamente.")
    required.forEach { key ->
        val (player, condition) = key.split(':')
        Text("🪙 §{PlayerId.valueOf(player).label} · §{RulesSupport.conditionName(SpecialCondition.valueOf(condition))}")
    }
    ActionButton(if (required.isEmpty()) "Resolver Checape" else "Jogar §{required.size} moeda(s) e resolver Checape",
        !busy, resolve)
}''')
change('MatchScreen.kt','CheckupControls(state, busy, model::apply)','CheckupControls(state, busy, model::resolveCheckupWithVirtualCoins)')
change('MatchScreen.kt','if (activeHammer != null) model.flipPendingHammerCoin() else coinDialog = false',
       'if (activeHammer != null) model.flipPendingEffectCoin() else coinDialog = false')
change('MatchScreen.kt','it.description.startsWith("Moeda virtual do Martelo Esmagador")','it.description.startsWith("Moeda virtual (Martelo Esmagador)")')
change('MatchScreen.kt','''            val needsCoin = decision.action.action is GameAction.Attack && SpecialCondition.CONFUSED in (state.bot.active?.conditions ?: emptySet())
            if (needsCoin) CoinChoice("Confusão • resultado da moeda física", confusionCoin) { confusionCoin = it }
            ActionButton("Executei fisicamente • confirmar ação", !busy && (!needsCoin || confusionCoin != null)) { model.confirmDecisionWithCoin(confusionCoin) }''',
       '''            val needsCoin = decision.action.action is GameAction.Attack && SpecialCondition.CONFUSED in (state.bot.active?.conditions ?: emptySet())
            if (needsCoin) Text("🪙 A moeda da Confusão será sorteada pelo aplicativo ao confirmar.")
            ActionButton(if (needsCoin) "Jogar moeda e confirmar ação" else "Executei fisicamente • confirmar ação",
                !busy, model::confirmDecision)''')
change('MatchScreen.kt','''Column { Text(localized(action.instruction)); if (needsCoin) CoinChoice("Confusão • moeda física", confusionCoin) { confusionCoin = it } }''',
       '''Column { Text(localized(action.instruction)); if (needsCoin) Text("🪙 O aplicativo sorteará a moeda de Confusão ao confirmar.") }''')
change('MatchScreen.kt','''model.apply(action.action.let { if (it is GameAction.Attack) it.copy(confusionHeads = confusionCoin) else it }); confirmedAction = null''',
       '''model.apply(action.action); confirmedAction = null''')
change('MatchScreen.kt','''}, enabled = !needsCoin || confusionCoin != null) { Text("Executei • confirmar") }''',
       '''}) { Text(if (needsCoin) "🪙 Jogar moeda e confirmar" else "Executei • confirmar") }''')
change('MatchScreen.kt','''if (humanChoices.any { it.action !is GameAction.EndTurn } && !(effect?.kind == "counters" && effect.player == PlayerId.HUMAN))''',
       '''if (effect?.kind != "coin" && humanChoices.any { it.action !is GameAction.EndTurn } && !(effect?.kind == "counters" && effect.player == PlayerId.HUMAN))''')
change('MatchWorkspace.kt','''Button(onClick = { if (coin) workspace.showActions() else model.confirmDecision() },
                                    enabled = !busy, modifier = Modifier.weight(1.3f)) {
                                    Text(if (coin) "Informar moeda" else "Fiz o movimento")
                                }''',
       '''Button(onClick = model::confirmDecision,
                                    enabled = !busy, modifier = Modifier.weight(1.3f)) {
                                    Text(if (coin) "🪙 Jogar moeda e executar" else "Fiz o movimento")
                                }''')
change('SearchableChoice.kt','''if (needsCoin) CoinChoice("Confusão • resultado da moeda física", confusionCoin) { confusionCoin = it }''',
       '''if (needsCoin) Text("🪙 A moeda será sorteada automaticamente ao confirmar.")''')
change('SearchableChoice.kt','''val action = if (choice.action is GameAction.Attack) choice.action.copy(confusionHeads = confusionCoin) else choice.action''',
       '''val action = choice.action''')
change('SearchableChoice.kt','''(!needsCoin || confusionCoin != null)''','''true''',count=2)
change('BotConductionControls.kt','''if (coin) CoinChoice("Confusão • resultado da moeda física", heads) { heads = it }''',
       '''if (coin) Text("🪙 O aplicativo sorteará a moeda de Confusão ao confirmar.")''')
change('BotConductionControls.kt','''(!coin || heads != null)''','''true''')
change('BotConductionControls.kt','''model.confirmDecisionWithCoin(heads)''','''model.confirmDecision()''')
change('DirectMatchActions.kt','''    var coin by remember(state, selected) { mutableStateOf<Boolean?>(null) }
''','')
change('DirectMatchActions.kt','''if (needsCoin) CoinChoice("Confusão • moeda física", coin) { coin = it }''',
       '''if (needsCoin) Text("🪙 A moeda de Confusão será sorteada automaticamente ao confirmar.")''')
change('DirectMatchActions.kt','''if (!busy && (!needsCoin || coin != null)) {
                        val applied = if (choice.action is GameAction.Attack)
                            choice.action.copy(confusionHeads = coin) else choice.action
                        selected = null
                        submit(choice.copy(action = applied))
                    }''',
       '''if (!busy) {
                        selected = null
                        submit(choice)
                    }''')
change('DirectMatchActions.kt','''enabled = !busy && (!needsCoin || coin != null),''','''enabled = !busy,''')
change('DirectMatchActions.kt','''modifier = Modifier.testTag("action-confirm")) { Text("Confirmar") }''',
       '''modifier = Modifier.testTag("action-confirm")) {
                    Text(if (needsCoin) "🪙 Jogar moeda e confirmar" else "Confirmar")
                }''')
print('All visible coin controls now use app-generated outcomes.')
