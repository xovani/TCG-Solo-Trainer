from pathlib import Path
r=Path(__file__).resolve().parents[1]/"app/src/main/java/br/com/solotrainer/domain"
for p in r.rglob("*.kt"):
 for i,line in enumerate(p.read_text(encoding="utf-8").splitlines(),1):
  if any(k in line for k in ["is GameAction.RecordDraw","is GameAction.TakePrize","data class EffectStep","data class PlayerBoard","RecordDraw ->","fun draw("]):
   print(p.relative_to(r),i,line[:230])
