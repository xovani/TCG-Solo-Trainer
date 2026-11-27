"""Confere preservação dos dados reais após a atualização; não altera o aparelho."""
from pathlib import Path
import json,sys,tarfile,xml.etree.ElementTree as ET,struct
ROOT=Path(__file__).resolve().parents[1]
def main():
 before,after=map(Path,sys.argv[1:3]);a=json.loads(before.read_text(encoding='utf-8'));b=json.loads(after.read_text(encoding='utf-8'))
 assert a['serial']==b['serial']=='DEVICE_SERIAL'
 assert a['schema']==b['schema']==3 and a['roomIdentityHash']==b['roomIdentityHash']
 assert a['integrity']==b['integrity']=='ok' and a['verifiedTwoCopies'] and b['verifiedTwoCopies']
 for table,rows in a['allRows'].items():
  for key,digest in rows.items():assert b['allRows'][table].get(key)==digest,(table,key,'Registro anterior alterado')
 private={p:h for p,h in a['files'].items() if p.startswith(('files/','shared_prefs/'))}
 changes=[p for p,h in private.items() if b['files'].get(p)!=h]
 allowed={'files/profileInstalled','shared_prefs/android.app.ActivityThread.IDS.xml'}
 assert set(changes)<=allowed,'Arquivo privado inesperadamente alterado'
 assert b['files']['files/datastore/trainer_preferences.preferences_pb']==a['files']['files/datastore/trainer_preferences.preferences_pb']
 # Metadados de ProfileInstaller/ActivityThread, não preferências do produto.
 with tarfile.open(ROOT/a['archive']) as x,tarfile.open(ROOT/b['archive']) as y:
  if 'files/profileInstalled' in changes:
   old=x.extractfile('files/profileInstalled').read();new=y.extractfile('files/profileInstalled').read()
   assert len(old)==len(new)==24 and old[:8]==new[:8]
   assert struct.unpack('>iiqq',new)[2]>=struct.unpack('>iiqq',old)[2]
  if 'shared_prefs/android.app.ActivityThread.IDS.xml' in changes:
   for archive in [x,y]:
    doc=ET.fromstring(archive.extractfile('shared_prefs/android.app.ActivityThread.IDS.xml').read())
    assert doc.tag=='map' and len(doc)==1 and doc[0].tag=='int' and doc[0].get('name')=='IDSCount'
    assert int(doc[0].get('value'))>=0
 addedDecks=set(b['rows']['decks'])-set(a['rows']['decks'])
 assert addedDecks=={'preset-dragapult-dudunsparce-v1'},addedDecks
 assert set(b['allRows'])==set(a['allRows'])
 for table,rows in b['allRows'].items():
  added=set(rows)-set(a['allRows'][table])
  if table not in ['decks','card_catalog']:assert not added,table
 addedCatalog=set(b['rows']['card_catalog'])-set(a['rows']['card_catalog'])
 assert len(addedCatalog)==2 and 'preset:dragapult-dudunsparce-0205-restore-v2' in addedCatalog
 assert any(k.startswith('bundle:standard-decks:') for k in addedCatalog)
 assert a['rows']['sessions']==b['rows']['sessions']
 result=dict(serial=a['serial'],versionName='0.20.5',versionCode=36,room=3,installed=True,
  beforeBackup=a['archive'],afterBackup=b['archive'],beforeSHA256=a['sha256'],afterSHA256=b['sha256'],
  allOriginalDatabaseRowsPreserved=True,userPreferencesPreserved=True,allOtherPrivateFilesPreserved=True,allSavedSessionsByteIdentical=True,
  frameworkMetadataChanges=changes,
  beforeCounts={t:len(v) for t,v in a['rows'].items()},afterCounts={t:len(v) for t,v in b['rows'].items()},
  validation='Backup consistente, integridade SQLite e comparação por registro/arquivo; testes usam dados isolados')
 p=ROOT/'artifacts/audits/0205-tablet-after-final-install.json'
 with p.open('x',encoding='utf-8') as f:json.dump(result,f,ensure_ascii=False,indent=2)
 print(json.dumps(result,ensure_ascii=False,indent=2))
if __name__=='__main__':main()
