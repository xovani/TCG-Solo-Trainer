from pathlib import Path
p=Path(__file__).resolve().parents[1]/"app/src/main/java/br/com/solotrainer/ui/DirectMatchActions.kt"
s=p.read_text(encoding="utf-8")
a=s.index("    visible.singleOrNull { it.id == selected }?.let { choice ->")
b=s.index("\ninternal fun directCategory(",a)
new='''    visible.singleOrNull { it.id == selected }?.let { choice ->
        val needsCoin = choice.action is GameAction.Attack &&
            SpecialCondition.CONFUSED in state.board(state.actingPlayer).active?.conditions.orEmpty()
        AlertDialog(onDismissRequest = { selected = null },
            title = { Text("Confirmar jogada") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectedActionDetails(choice.instruction, actionCard(state, choice.action))
                    if (needsCoin) CoinChoice("Confusão • moeda física", coin) { coin = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (!busy && (!needsCoin || coin != null)) {
                        val applied = if (choice.action is GameAction.Attack)
                            choice.action.copy(confusionHeads = coin) else choice.action
                        selected = null
                        submit(choice.copy(action = applied))
                    }
                }, enabled = !busy && (!needsCoin || coin != null),
                    modifier = Modifier.testTag("action-confirm")) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }, modifier = Modifier.testTag("action-cancel")) {
                    Text("Cancelar")
                }
            })
    }
}
'''
p.write_text(s[:a]+new+s[b:],encoding="utf-8")
print("Dialog de confirmação direta inserido")
