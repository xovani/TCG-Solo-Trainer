from pathlib import Path
from collections import Counter
import re, json, subprocess
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/br/com/solotrainer'
files=list(src.rglob('*.kt'))
print('KOTLIN SOURCE FILES',len(files),'BY PACKAGE',Counter(str(p.parent.relative_to(src)) for p in files))
print('DOMAIN')
for p in sorted((src/'domain').glob('*.kt')):
 s=p.read_text(encoding='utf-8-sig')
 imports=[x for x in s.splitlines() if x.startswith('import ')]
 android=[x for x in imports if any(v in x for v in ('android.','androidx.','br.com.solotrainer.ui','br.com.solotrainer.data'))]
 serialization=[x for x in imports if 'kotlinx.' in x]
 print(f'{p.name:36} {len(s.splitlines()):4} AndroidDeps={android} OtherDeps={serialization[:5]}')
print('ALL PACKAGES')
for p in sorted(files):
 if '/domain/' not in p.as_posix() and ('android.' not in p.read_text(encoding='utf-8-sig') or p.name in ['AppDatabase.kt']):
  print(str(p.relative_to(src)),'imports',','.join(x for x in p.read_text(encoding='utf-8-sig').splitlines() if x.startswith('import br.com.solotrainer.'))[:200])
print('ASSETS',sum(1 for x in (root/'app/src/main/assets').rglob('*') if x.is_file()),'BYTES',sum(x.stat().st_size for x in (root/'app/src/main/assets').rglob('*') if x.is_file()))
print('RES RAW',[(x.name,x.stat().st_size) for x in (root/'app/src/main/res/raw').glob('*')])
print('CURRENT RELEASE',[(p.name,p.stat().st_size) for p in sorted((root/'artifacts/releases').glob('*0.20.16*'))])
