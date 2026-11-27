from pathlib import Path
root=Path(__file__).resolve().parents[1]
ui=root/"app/src/main/java/br/com/solotrainer/ui"

def change(file,old,new):
 p=ui/file
 s=p.read_text(encoding="utf-8")
 assert s.count(old)==1,(file,s.count(old),old[:120])
 p.write_text(s.replace(old,new),encoding="utf-8")
 print("EDIT",file)

p=ui/"MatchScreen.kt"
s=p.read_text(encoding="utf-8")
begin=s.index('    BoxWithConstraints(Modifier.fillMaxWidth()) {')
end=s.index('    state.result?.let { result -> InfoCard(',begin)
old=s[begin:end]
new='''    val workspace = LocalMatchWorkspace.current
    LaunchedEffect(session.botAcknowledgement, state.actingPlayer) {
        if (session.botAcknowledgement != null || state.actingPlayer == PlayerId.BOT) workspace?.close()
    }
    if (workspace == null) {
'''+old+'''    } else {
        CompactBattleTable(state) { pokemon ->
            selectedPokemonId = pokemon.instanceId
            workspace.showActions()
        }
    }
'''
s=s[:begin]+new+s[end:]
begin=s.index('    AdaptiveMatchSections(primary = { MatchActionArea {')
end=s.index('    confirmedAction?.let { action ->',begin)
controls=s[begin:end]
controls=controls.replace('AdaptiveMatchSections(primary = { MatchActionArea {',
    'AdaptiveMatchSections(primary = { if (workspace == null || workspace.panel == MatchPanel.ACTIONS) MatchActionArea {',1)
controls=controls.replace('secondary = { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {',
    'secondary = { if (workspace == null || workspace.panel == MatchPanel.TOOLS) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {',1)
marker='    CollapsibleMatchSection("Informações do baralho e assistência") {'
assert controls.count(marker)==1
controls=controls.replace(marker,'    if (workspace == null || workspace.panel == MatchPanel.TOOLS) {\n'+marker,1)
controls+='    }\n'
replacement='''    val matchControls: @Composable () -> Unit = {
'''+controls+'''    }
    if (workspace == null) {
        matchControls()
    } else if (workspace.panel != MatchPanel.NONE) {
        ModalBottomSheet(
            onDismissRequest = workspace::close,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.88f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (workspace.panel == MatchPanel.ACTIONS) "Ações e resoluções" else "Controles e histórico",
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                matchControls()
            }
        }
    }
'''
s=s[:begin]+replacement+s[end:]
p.write_text(s,encoding="utf-8")
print("EDIT MatchScreen.kt",len(s))

p=ui/"SoloTrainerApp.kt"
s=p.read_text(encoding="utf-8")
old='''            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = if (screen == Screen.MATCH) 1200.dp else 840.dp).fillMaxWidth()'''
assert s.count(old)==1
new='''            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
                if (screen == Screen.MATCH && active != null && active?.isRetiredGenerative != true && active?.state?.physicalBot == null) {
                    MatchWorkspace(model, active!!, preferences.guidance, busy) { model.navigate(Screen.HOME) }
                } else Column(Modifier.widthIn(max = if (screen == Screen.MATCH) 1200.dp else 840.dp).fillMaxWidth()'''
s=s.replace(old,new)
p.write_text(s,encoding="utf-8")
print("EDIT SoloTrainerApp.kt")
p=root/"app/build.gradle.kts";s=p.read_text(encoding="utf-8")
assert s.count("versionCode = 38")==1 and s.count('versionName = "0.20.7"')==1
p.write_text(s.replace("versionCode = 38","versionCode = 39").replace('versionName = "0.20.7"','versionName = "0.20.8"'),encoding="utf-8")
print("EDIT Gradle 0.20.8")
