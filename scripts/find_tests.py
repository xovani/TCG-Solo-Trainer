from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/test'
for f in ['DeckEffectAnalyzerTest.kt','SessionKnowledgeTest.kt']:
 for x in p.rglob(f):print(f,x)
