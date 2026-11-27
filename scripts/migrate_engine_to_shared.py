"""Stages 1–2: migrate only Android-free Kotlin source files into canonical shared JVM module."""
from pathlib import Path
import re,shutil
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/br/com/solotrainer/domain'
dest=root/'shared/src/main/kotlin/br/com/solotrainer/domain'
assert not dest.exists() and src.exists()
files=[p for p in src.rglob('*.kt') if p.is_file()]
assert len(files)==60,len(files)
# A physical move (NOT copy) leaves one authoritative engine source.
assert all(not re.search(r'(?m)^\s*import\s+(?:android|androidx|br\.com\.solotrainer\.(?:ui|data))\b',
                            p.read_text(encoding='utf-8-sig')) for p in files)
assert (root/'artifacts/backups/before-desktop-foundation-20261114-091415.zip').is_file()
dest.mkdir(parents=True)
changed_visibility=[]
for p in files:
 target=dest/p.relative_to(src)
 target.parent.mkdir(parents=True,exist_ok=True)
 shutil.move(str(p),str(target))
 text=target.read_text(encoding='utf-8-sig')
 updated,count=re.subn(r'(?m)^(\s*)internal\s+',r'\1',text)
 if count:
  target.write_text(updated,encoding='utf-8')
  changed_visibility.append((str(target.relative_to(root)),count))
assert len(list(dest.rglob('*.kt')))==60
assert not list(src.rglob('*.kt'))
(root/'shared/build.gradle.kts').write_text('''plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin { jvmToolchain(17) }

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
''',encoding='utf-8')
rootbuild=root/'build.gradle.kts'
txt=rootbuild.read_text(encoding='utf-8')
assert 'id("org.jetbrains.kotlin.jvm")' not in txt
txt=txt.replace('    id("org.jetbrains.kotlin.android") version "2.1.20" apply false',
'''    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.jvm") version "2.1.20" apply false''')
rootbuild.write_text(txt,encoding='utf-8')
settings=root/'settings.gradle.kts'
txt=settings.read_text(encoding='utf-8')
assert 'include(":app")' in txt
settings.write_text(txt.replace('include(":app")','include(":app", ":shared")'),encoding='utf-8')
appbuild=root/'app/build.gradle.kts'
txt=appbuild.read_text(encoding='utf-8')
assert 'implementation(project(":shared"))' not in txt
txt=txt.replace('dependencies {','dependencies {\n    implementation(project(":shared"))')
appbuild.write_text(txt,encoding='utf-8')
print('MIGRATED',len(files),'source files, API visibility modifiers adjusted in',len(changed_visibility),'files.')
print('VISIBILITY',changed_visibility)
print('MODULE shared: kotlin-jvm 2.1.20 + serialization; Android app depends on :shared.')
print('NO ASSET CHANGES, NO ANDROID VERSION BUMP, NO CLEAN')
