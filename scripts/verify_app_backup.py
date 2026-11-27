"""Compare app-owned SQLite rows in two local ADB tar backups; never restore/delete data."""
import json
import sqlite3
import sys
import tarfile
from pathlib import Path


def read_backup(filename, label):
    archive = Path(filename).resolve()
    target = archive.parent / (archive.stem + "-inspection")
    target.mkdir(exist_ok=True)
    with tarfile.open(archive) as source:
        # Extract only fixed DB filenames, never arbitrary archive paths or links.
        for suffix in ("", "-wal", "-shm"):
            name = "databases/solo-trainer.db" + suffix
            try:
                member = source.getmember(name)
            except KeyError:
                continue
            if not member.isfile():
                raise ValueError("Unexpected archive entry")
            with source.extractfile(member) as contents:
                (target / ("solo-trainer.db" + suffix)).write_bytes(contents.read())
    connection = sqlite3.connect((target / "solo-trainer.db").as_uri() + "?mode=ro", uri=True)
    rows = {table: dict(connection.execute(f"SELECT id, payload FROM {table}")) for table in ("decks", "sessions")}
    version = connection.execute("PRAGMA user_version").fetchone()[0]
    print(label, "schema", version, "decks", len(rows["decks"]), "sessions", len(rows["sessions"]))
    if version >= 2:
        cards = [json.loads(row[0]) for row in connection.execute("SELECT payload FROM card_catalog WHERE key LIKE 'card:%'")]
        print("Cached identities:", len(cards), "with Portuguese:", sum(card.get("portuguese") is not None for card in cards))
    connection.close()
    return rows


before = read_backup(sys.argv[1], "Before")
after = read_backup(sys.argv[2], "After")
for table in before:
    assert all(after[table].get(key) == value for key, value in before[table].items()), f"Changed/missing original {table}"
    assert not any(key.startswith(("ui-m2-", "ui-m5-", "ui-m6-", "ui-m7-", "ui-m8-", "ui-m9-", "ui-m10-", "ui-m11-", "ui-m13-", "ui-m14-", "ui-m15-", "ui-m151-", "deck-ui-m10-", "migration-check-")) for key in after[table]), "Temporary fixture remains"
print("All original deck/session payloads preserved exactly.")
