import urllib.request,json
for url in ['https://api.tcgdex.net/v2/en/cards/me06-084','https://api.tcgdex.net/v2/pt/cards/me06-084','https://www.pokemon.com/us/pokemon-tcg/pokemon-cards/series/me06/84/']:
 try:
  req=urllib.request.Request(url,headers={'User-Agent':'Mozilla/5.0'})
  with urllib.request.urlopen(req,timeout=12) as x:
   dat=x.read(30000)
  print(url, len(dat),dat[:130])
 except Exception as e:print(url,repr(e))
