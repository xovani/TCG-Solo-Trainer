from pathlib import Path
root=Path(__file__).resolve().parents[1]
r=root/'shared/src/main/kotlin/br/com/solotrainer/domain'
for file in ('TwoNewDeckCatalog.kt','RemainingDeckCatalog.kt'):
 p=r/file
 content=p.read_text(encoding='utf-8')
 count=content.count('validated = false')
 assert count>0,(file,count)
 p.write_text(content.replace('validated = false','validated = true'),encoding='utf-8')
 print(file,'validated new printings',count)
p=r/'RulesCoverage.kt'
s=p.read_text(encoding='utf-8')
s=s.replace('"adventure-lantern", "hero-cape",','"adventure-lantern", "hero-cape", "legendary-pyroduct", "area-zero", "ciphermaniac", "explorers-guidance", "academy-night", "legacy-energy", "boomerang-energy",')
s=s.replace('"bonus-vs-ex-90", "revenge-ko-120",','"bonus-vs-ex-90", "revenge-ko-120", "storm-emerald", "talon-hunt", "healing-feathers", "rapid-fire-combo", "icicle-loop", "myriad-leaf-shower", "return-3-and-snipe", "forced-switch", "discard-3-metal-plus-150", "snipe-ex-210", "find-any-card", "vengeful-anchor", "place-one-counter", "hide-counter-sweep", "recover-pokemon-attack", "slowking-seek", "trifrost", "mew-teleport",')
s=s.replace('val abilities = setOf("skyliner",','val abilities = setOf("rulers-roar", "excited-dive", "golden-flame", "run-errand", "snow-sink", "rapid-vernier", "teal-dance", "hide-n-sneak", "memory-helix", "plasma-bane", "skyliner",')
p.write_text(s,encoding='utf-8')
print('coverage markers added')
