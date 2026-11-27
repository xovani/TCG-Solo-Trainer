from pathlib import Path
import zipfile,hashlib
root=Path(__file__).resolve().parents[1]
folder=root/"scripts"
names=[p for p in folder.glob("*.py") if p.name.startswith("generate_") or p.name in {
  "integrate_four_native.py","update_four_card_rules.py","enable_verified_four_deck_cards.py",
  "patch_four_deck_core.py","package_deck_library.py"}]
old="app/src/main/java/br/com/solotrainer/domain"
new="shared/src/main/kotlin/br/com/solotrainer/domain"
changed=[]
backup=root/"artifacts/backups/desktop-engine-generator-paths-before.zip"
assert not backup.exists()
with zipfile.ZipFile(backup,"x",zipfile.ZIP_DEFLATED) as z:
 for p in names:
  s=p.read_text(encoding="utf-8-sig")
  if old in s:
   z.write(p,p.relative_to(root).as_posix())
   p.write_text(s.replace(old,new),encoding="utf-8")
   changed.append(p.name)
print("Updated generators",len(changed),changed)
print("Backup",backup,"SHA256",hashlib.sha256(backup.read_bytes()).hexdigest())
