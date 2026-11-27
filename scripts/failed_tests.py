from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]/'app/build/test-results/testDebugUnitTest'
for p in root.glob('TEST-*.xml'):
 t=ET.parse(p).getroot()
 if int(t.get('failures','0'))+int(t.get('errors','0'))>0:
  print('CLASS',p.name,'TESTS',t.get('tests'),'FAILURES',t.get('failures'),'ERRORS',t.get('errors'))
  for tc in t.findall('.//testcase'):
   for tag in ('failure','error'):
    z=tc.find(tag)
    if z is not None:print('  ',tc.attrib.get('name'),str(z.attrib.get('message'))[:900],str(z.text)[:1600])
