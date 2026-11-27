from pathlib import Path
import shutil,hashlib
root=Path(__file__).resolve().parents[1]
source=root/"Pokémon TCG Trainer Music.mp3"
target=root/"app/src/main/res/raw/pokemon_tcg_trainer_music.mp3"
assert source.is_file() and source.stat().st_size>1000000
target.parent.mkdir(parents=True,exist_ok=True)
assert not target.exists(),"Music asset already present; do not overwrite without checking."
shutil.copy2(source,target)
assert hashlib.sha256(source.read_bytes()).digest()==hashlib.sha256(target.read_bytes()).digest()
print("Bundled music",target,target.stat().st_size)
