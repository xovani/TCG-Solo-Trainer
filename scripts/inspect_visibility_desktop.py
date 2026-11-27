from pathlib import Path
r=Path(__file__).resolve().parents[1] / "shared/src/main/kotlin/br/com/solotrainer/domain/effects"
for p in r.rglob("*.kt"):
 for i,l in enumerate(p.read_text(encoding="utf-8").splitlines(),1):
  if "ApprovedEffectRevision" in l: print(p.name,i,l)