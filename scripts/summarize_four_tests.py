from pathlib import Path
import xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1]
root=r/'app/build/test-results/testDebugUnitTest'
s=[ET.parse(p).getroot() for p in root.glob('TEST-*.xml')]
print('SUITES',len(s))
for name in ('tests','failures','errors','skipped'):
 print(name,sum(int(x.get(name,'0')) for x in s))
for x in s:
 if x.get('name','').endswith(('FourDeckEffectsTest','DeckLibraryTest','SessionKnowledgeTest')):
  print(x.get('name'),x.get('tests'),x.get('failures'),x.get('errors'))
