import urllib.request,json
url='https://api.tcgdex.net/v2/en/sets'
with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'SoloTrainer-v0.20.14'}),timeout=25) as f:sets=json.load(f)
for item in sets:
 if any(term in str(item).lower() for term in ['30th','celebration','30c','anniversary']):print(item)
