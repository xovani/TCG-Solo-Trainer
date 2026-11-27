from pathlib import Path
r=Path(__file__).resolve().parents[1]
for p in (r/"scripts").rglob("*.py"):
 s=p.read_text(encoding="utf-8-sig")
 if "app/src/main/java/br/com/solotrainer/domain" in s or "app\\src\\main\\java\\br\\com\\solotrainer\\domain" in s:
  print(p.relative_to(r))