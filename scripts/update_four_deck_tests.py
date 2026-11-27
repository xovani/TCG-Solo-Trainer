from pathlib import Path
root=Path(__file__).resolve().parents[1]
tests=root/'app/src/test/java/br/com/solotrainer'
pending=['preset-basic-box-v1','preset-mega-rayquaza-v1','preset-dhelmise-v1','preset-slowking-v1']
def update(path,old,new):
 p=tests/path;s=p.read_text(encoding='utf-8')
 assert old in s,(path,old[:60])
 p.write_text(s.replace(old,new),encoding='utf-8')
print('Expanding library and PT-BR image assertions to 16 decks, 226 references')
update('data/CardArtworkRepositoryTest.kt','assertEquals(211,index.size)','assertEquals(226,index.size)')
update('data/KnowledgeRoomTest.kt','assertEquals(14, saved.decks.first().size)','assertEquals(16, saved.decks.first().size)')
update('ui/VirtualConductionUiTest.kt','model.decks.value.size==14 && model.identities.value.size==211','model.decks.value.size==16 && model.identities.value.size==226')
p=tests/'domain/DeckLibraryTest.kt'
s=p.read_text(encoding='utf-8')
s=s.replace('fourteen decks with 840 copies and 211 bilingual references','sixteen decks with 960 copies and 226 bilingual references')
s=s.replace('"preset-basic-box-v1", "preset-mega-rayquaza-v1"), contents.decks', 
            '"preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1"), contents.decks')
s=s.replace('assertEquals(840, contents.decks.sumOf { it.total }); assertEquals(211, contents.references.size)',
            'assertEquals(960, contents.decks.sumOf { it.total }); assertEquals(226, contents.references.size)')
s=s.replace('setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1")',
            'setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1")')
s=s.replace('"preset-mega-rayquaza-v1" to "/presets/mega-rayquaza.txt").getValue(deck.id)',
            '"preset-mega-rayquaza-v1" to "/presets/mega-rayquaza.txt", "preset-dhelmise-v1" to "/presets/dhelmise.txt", "preset-slowking-v1" to "/presets/slowking.txt").getValue(deck.id)')
p.write_text(s,encoding='utf-8')
update('domain/VirtualBotTest.kt',
    'it.id in TwoNewDeckCatalog.cards.map { c -> c.id }',
    'it.id in (TwoNewDeckCatalog.cards + RemainingDeckCatalog.cards).map { c -> c.id }')
p=tests/'domain/effects/DeckEffectAnalyzerTest.kt'
s=p.read_text(encoding='utf-8').replace('setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1")',
' setOf("preset-basic-box-v1", "preset-mega-rayquaza-v1", "preset-dhelmise-v1", "preset-slowking-v1")')
p.write_text(s,encoding='utf-8')
build=root/'app/build.gradle.kts';s=build.read_text(encoding='utf-8')
assert 'versionCode = 44' in s and 'versionName = "0.20.13"' in s
build.write_text(s.replace('versionCode = 44','versionCode = 45').replace('versionName = "0.20.13"','versionName = "0.20.14"'),encoding='utf-8')
print('Tests and version bumped')
