from pathlib import Path
r=Path(__file__).resolve().parents[1]/'app/src/test/java/br/com/solotrainer'
items={"data/RocketReferencesTest.kt":[33,34],"domain/AutomaticRulesTest.kt":[40],"domain/DialgaDeckEffectsTest.kt":[161,163,164],"domain/FourDeckEffectsTest.kt":[225,226],"domain/NovemberRulesTest.kt":[297],"domain/RocketDeckEffectsTest.kt":[234,340],"domain/SessionLifecycleTest.kt":[19,29],"domain/SoloGuidedTest.kt":[123],"domain/TableCorrectionTest.kt":[74],"domain/VirtualBotTest.kt":[71,86,131,152,177],"domain/effects/SessionKnowledgeTest.kt":[117,119,120]}
for f,nums in items.items():
 lines=(r/f).read_text(encoding='utf-8').splitlines()
 print('##',f)
 for n in nums: print(n,lines[n-1].strip())