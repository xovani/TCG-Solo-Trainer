from pathlib import Path
r=Path(__file__).resolve().parents[1]/"app/src/main/java/br/com/solotrainer"
terms=["hammer","martelo","CoinChoice(","flipCoin(","Random.nextBoolean","coin-toss","coin-flip","coin_flip","moeda virtual"]
for p in r.rglob("*.kt"):
 for i,line in enumerate(p.read_text(encoding='utf-8').splitlines(),1):
  if any(x.lower() in line.lower() for x in terms):
   print(str(p.relative_to(r)),i,line.strip()[:250])
