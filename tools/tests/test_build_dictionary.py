"""D021-16: build_dictionary.py on the mini fixture (the same base the Kotlin tests read)."""

import sqlite3
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "dictionary"))

from build_dictionary import build  # noqa: E402


def test_mini_fixture(tmp_path):
    out = tmp_path / "dictionary.db"
    r = build(ROOT / "tools/dictionary/fixtures", out)
    assert r["read"] == 14 and r["with_english"] == 13  # 외계어 has no English
    db = sqlite3.connect(out)
    assert db.execute("SELECT pos, level, hanja FROM entries WHERE lemma = '학교'").fetchone() == ("noun", "초급", "學校")
    # The proverb repeats 가다's krdict id and still gets its own row.
    assert db.execute("SELECT count(*) FROM entries WHERE krdict_id = 8").fetchone()[0] == 2
    assert db.execute("SELECT english FROM senses s JOIN entries e ON e.id = s.entry_id WHERE e.lemma = '먹다' AND e.homonym = 2 ORDER BY n").fetchall() == [
        ("eat; have; consume",), ("drink; have",)]
    hits = db.execute("SELECT e.lemma FROM english_fts f JOIN entries e ON e.id = f.entry_id WHERE english_fts MATCH '\"school\"'").fetchall()
    assert {h[0] for h in hits} == {"학교", "초등학교", "통학"}


def test_the_committed_mini_base_is_up_to_date(tmp_path):
    out = tmp_path / "dictionary.db"
    build(ROOT / "tools/dictionary/fixtures", out)
    committed = sqlite3.connect(ROOT / "core/data/src/test/resources/dictionary-mini.db")
    fresh = sqlite3.connect(out)
    q = "SELECT lemma, homonym, pos, level, hanja, example FROM entries ORDER BY id"
    assert committed.execute(q).fetchall() == fresh.execute(q).fetchall()
