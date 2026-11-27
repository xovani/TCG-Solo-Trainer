"""Authorized device backup: stop app, read twice, verify SQLite and record private hashes.
Never restore, uninstall, clear app data, or delete device files.
"""
from pathlib import Path
import datetime, hashlib, io, json, sqlite3, subprocess, tarfile

ROOT = Path(__file__).resolve().parents[1]
ADB = Path.home() / "AndroidDev/platform-tools/adb.exe"
SERIAL = ""
PACKAGE = "br.com.solotrainer"

def adb(*args, check=True):
    return subprocess.run([str(ADB), "-s", SERIAL, *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=check, timeout=45)

def sha(data):
    return hashlib.sha256(data).hexdigest().upper()

def members(raw):
    with tarfile.open(fileobj=io.BytesIO(raw)) as archive:
        values = {}
        for member in archive:
            path = Path(member.name)
            assert not path.is_absolute() and ".." not in path.parts
            assert member.isdir() or member.isfile(), "Unexpected non-regular backup entry"
            if member.isfile():
                assert member.name not in values
                values[member.name] = archive.extractfile(member).read()
        return values

def main():
    import sys
    global SERIAL
    label, SERIAL = sys.argv[1:]
    assert label in ("before-gameplay", "after-gameplay", "final-gameplay")
    assert SERIAL in ("DEVICE_SERIAL", "DEVICE_SERIAL"), "Unexpected device"
    devices = subprocess.check_output([str(ADB), "devices"], text=True).strip().splitlines()[1:]
    assert len(devices) == 1 and devices[0].split() == [SERIAL, "device"], "Device selection changed"
    adb("shell", "am", "force-stop", PACKAGE)
    assert adb("shell", "pidof", PACKAGE, check=False).returncode != 0, "App is still running"
    arguments = ("exec-out", "run-as", PACKAGE, "tar", "-cf", "-", "databases", "files", "shared_prefs")
    first = adb(*arguments).stdout
    second = adb(*arguments).stdout
    values = members(first)
    assert {p: sha(v) for p,v in values.items()} == {p: sha(v) for p,v in members(second).items()}, "Device files changed while being copied"
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    folder = ROOT / "artifacts/backups"
    target = folder / f"{SERIAL}-{label}-{stamp}.tar"
    with target.open("xb") as output: output.write(first)
    inspection = folder / (target.stem + "-inspection")
    inspection.mkdir()
    for suffix in ("", "-wal", "-shm"):
        name = "databases/solo-trainer.db" + suffix
        if name in values: (inspection / ("solo-trainer.db" + suffix)).write_bytes(values[name])
    database = inspection / "solo-trainer.db"
    connection = sqlite3.connect(database.as_uri() + "?mode=ro", uri=True)
    assert connection.execute("PRAGMA integrity_check").fetchall() == [("ok",)]
    tables = [row[0] for row in connection.execute("SELECT name FROM sqlite_master WHERE type='table'")]
    snapshot = {}
    for table, key in (("decks", "id"), ("sessions", "id"), ("card_catalog", "key")):
        assert table in tables
        snapshot[table] = {str(k): sha(payload.encode()) for k,payload in connection.execute(f'SELECT "{key}",payload FROM "{table}"')}
    all_rows = {}
    for table in tables:
        if table in ("android_metadata", "sqlite_sequence", "room_master_table"): continue
        assert table.replace("_", "").isalnum(), "Unexpected SQL identifier"
        columns = connection.execute(f'PRAGMA table_info("{table}")').fetchall()
        pk = [index for index, col in enumerate(columns) if col[5] > 0]
        values_by_key = {}
        for row in connection.execute(f'SELECT * FROM "{table}"'):
            serializable = [v.hex() if isinstance(v, bytes) else v for v in row]
            row_key = json.dumps([serializable[i] for i in pk] if pk else serializable, ensure_ascii=True)
            assert row_key not in values_by_key
            values_by_key[row_key] = sha(json.dumps(serializable, ensure_ascii=True, separators=(",", ":")).encode())
        all_rows[table] = values_by_key
    version = connection.execute("PRAGMA user_version").fetchone()[0]
    identity = connection.execute("SELECT identity_hash FROM room_master_table WHERE id=42").fetchone()[0]
    connection.close()
    report = dict(archive=target.relative_to(ROOT).as_posix(), sha256=sha(first), serial=SERIAL,
        verifiedTwoCopies=True, integrity="ok", schema=version, roomIdentityHash=identity, tables=tables,
        files={p:sha(v) for p,v in values.items()}, rows=snapshot, allRows=all_rows)
    manifest = target.with_suffix(".json")
    with manifest.open("x", encoding="utf-8") as output: json.dump(report,output,indent=2)
    print(json.dumps(dict(manifest=manifest.relative_to(ROOT).as_posix(), sha256=report["sha256"], schema=version,
        integrity="ok", files=len(values), rows={k:len(v) for k,v in snapshot.items()})))

if __name__ == "__main__": main()
