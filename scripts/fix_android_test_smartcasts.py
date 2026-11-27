from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]/'app/src/test/java/br/com/solotrainer'
items={"data/RocketReferencesTest.kt":[33,34],"domain/AutomaticRulesTest.kt":[40],"domain/DialgaDeckEffectsTest.kt":[161,163,164],"domain/FourDeckEffectsTest.kt":[225,226],"domain/NovemberRulesTest.kt":[297],"domain/RocketDeckEffectsTest.kt":[234,340],"domain/SessionLifecycleTest.kt":[19,29],"domain/SoloGuidedTest.kt":[123],"domain/TableCorrectionTest.kt":[74],"domain/VirtualBotTest.kt":[71,86,131,152,177],"domain/effects/SessionKnowledgeTest.kt":[117,119,120]}
pattern=re.compile(r'\.(virtualBot|physicalBot|effectKnowledge|result|portuguese|automaticRule|cardId)\b(?![!?])')
updates=0
for name,numbers in items.items():
 p=root/name
 lines=p.read_text(encoding='utf-8').splitlines(keepends=True)
 for number in numbers:
  line=lines[number-1]
  modified,count=pattern.subn(lambda m:'.'+m.group(1)+'!!',line)
  if count:lines[number-1]=modified;updates+=count
  else: print('UNCHANGED',name,number,line.strip())
 p.write_text(''.join(lines),encoding='utf-8')
print('FIXED JVM cross-module smart casts in Android TEST ONLY:',updates)