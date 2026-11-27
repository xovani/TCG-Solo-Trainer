from pathlib import Path
root=Path(__file__).resolve().parents[1]/'shared/src/main/kotlin/br/com/solotrainer/domain'
def patch(f,old,new):
 p=root/f;t=p.read_text(encoding='utf-8')
 if t.count(old)!=1:raise ValueError(f'{f} {old} => {t.count(old)}')
 p.write_text(t.replace(old,new),encoding='utf-8')
 print(f,old[:60])
a='TwoNewDeckCatalog.kt'
for old,new in {
 'pending-two-deck-dlr-84-0':'storm-emerald',
 'pending-two-deck-dlr-88-0':'talon-hunt',
 'pending-two-deck-dri-39-0':'healing-feathers',
 'pending-two-deck-meg-104-0':'rapid-fire-combo',
 'pending-two-deck-ssp-56-0':'icicle-loop',
 'pending-two-deck-tef-25-0':'no-attack',
 'pending-two-deck-twm-25-0':'myriad-leaf-shower',
 'pending-two-deck-twm-64-0':'corner',
 'pending-two-deck-twm-64-1':'return-3-and-snipe'
}.items():patch(a,old,new)
b='RemainingDeckCatalog.kt'
# The regular post-attack self-switch is already represented in the model.
for old,new in {
 '"mew-teleport"':'"mew-teleport"',
 '"memory-helix"':'"memory-helix"',
}.items():pass
# Mark accurate Tera flags, since the Stadium checks the printed Tera classification.
patch(a,'ability = "teal-dance", attacks =','ability = "teal-dance", tera = true, attacks =')
patch(a,'CardId("TWM", "64"), "Wellspring Mask Ogerpon ex", CardCategory.POKEMON, copyLimit = 4, validated = false, prizeValue = 2, basic = true, stage = 0, hp = 210, retreatCost = 1, type = EnergyType.WATER, attacks =','CardId("TWM", "64"), "Wellspring Mask Ogerpon ex", CardCategory.POKEMON, copyLimit = 4, validated = false, prizeValue = 2, basic = true, stage = 0, hp = 210, retreatCost = 1, type = EnergyType.WATER, tera = true, attacks =')
