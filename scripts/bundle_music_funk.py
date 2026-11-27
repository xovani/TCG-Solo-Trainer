from pathlib import Path
import shutil,hashlib
root=Path(__file__).resolve().parents[1]
source=root/"POKEMON FUNK.mp3"
target=root/"app/src/main/res/raw/pokemon_funk.mp3"
assert source.is_file() and source.stat().st_size>1024
with source.open("rb") as f: head=f.read(4)
assert head.startswith(b"ID3") or head[:2] in (bytes([255,251]),bytes([255,243]),bytes([255,242])),head
target.parent.mkdir(parents=True,exist_ok=True)
assert not target.exists()
shutil.copy2(source,target)
assert hashlib.sha256(source.read_bytes()).digest()==hashlib.sha256(target.read_bytes()).digest()
print("SONG 2",target.stat().st_size,hashlib.sha256(target.read_bytes()).hexdigest())
