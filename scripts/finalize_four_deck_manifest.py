from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
p=root/'app/src/main/assets/presets/deck-library.json'
j=json.loads(p.read_text(encoding='utf-8'))
changed=[]
for preset in j['decks']:
 if preset.pop('pendingEffects',None):changed.append(preset['name'])
assert len(changed)==4
p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('Removed temporary incomplete-deck exception',changed)
p=root/'app/src/test/java/br/com/solotrainer/domain/DeckLibraryTest.kt'
t=p.read_text(encoding='utf-8')
a='''            if (deck.id in setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1")) {
                assertTrue(deck.name, DeckValidator.validate(deck, contents.references.associateBy { catalogKey(it.id) }).errors.isEmpty())
                assertFalse(deck.name, RulesCoverage.forDeck(deck).ready)
            } else {
                assertTrue(deck.name, deck.entries.all { RulesCoverage.implemented(it.card) })
                assertTrue(DeckValidator.validate(deck).toString(), DeckValidator.validate(deck).readyForValidatedGame)
            }'''
b='''            assertTrue(deck.name + " cards with missing handlers: " + RulesCoverage.forDeck(deck).pending,
                deck.entries.all { RulesCoverage.implemented(it.card) })
            assertTrue(deck.name + " incomplete: " + DeckValidator.validate(deck),
                DeckValidator.validate(deck).readyForValidatedGame)'''
assert a in t
t=t.replace(a,b)
a='''        contents.decks.filterNot { it.id in setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1") }.forEach {
            assertEquals(60, RulesCoverage.forDeck(it).implemented); assertTrue(it.name, CardCatalog.supports(it))
        }'''
b='''        contents.decks.forEach {
            assertEquals(it.name,60,RulesCoverage.forDeck(it).implemented)
            assertTrue(it.name, CardCatalog.supports(it))
        }'''
assert a in t;t=t.replace(a,b)
a='''            if (deck.id !in setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1")) assertTrue(deck.name + checked, checked.readyForValidatedGame)'''
b='''            assertTrue(deck.name + checked, checked.readyForValidatedGame)'''
assert a in t;t=t.replace(a,b)
p.write_text(t,encoding='utf-8')
print('DeckLibraryTest now requires all sixteen to have native support.')
