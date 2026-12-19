"""D021-16: the 한국어기초사전 dump (LMF XML, krdict "사전 내려받기") -> app/src/main/assets/dictionary.db.

Read-only SQLite, apart from juststudy.db. Only entries with an English translation go in.

    python3 tools/dictionary/build_dictionary.py <folder with the *.xml> [--out app/src/main/assets/dictionary.db]

Prints a report: entries read, entries with English, by level, and the file size.
"""

import argparse
import os
import sqlite3
import sys
import unicodedata
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

POS = {
    "명사": "noun", "의존 명사": "noun", "대명사": "pronoun", "수사": "numeral", "동사": "verb", "보조 동사": "verb",
    "형용사": "adjective", "보조 형용사": "adjective", "부사": "adverb", "관형사": "determiner", "감탄사": "interjection",
    "조사": "particle", "어미": "ending", "접사": "affix",
}
UNIT = {"관용구": "idiom", "속담": "proverb", "구": "phrase", "문법‧표현": "expression"}
LEVELS = {"초급", "중급", "고급"}
MAX_SENSES = 5  # the app shows 3; a few more keep English -> Korean search rich

SCHEMA = """
CREATE TABLE entries (
  id INTEGER PRIMARY KEY,
  krdict_id INTEGER NOT NULL, -- an idiom repeats its headword's id
  lemma TEXT NOT NULL,
  homonym INTEGER NOT NULL,
  pos TEXT,                 -- noun, verb... (null: none)
  level TEXT,               -- 초급, 중급, 고급 (null: none)
  hanja TEXT,
  example TEXT              -- the first sentence example, if any
);
CREATE TABLE senses (
  entry_id INTEGER NOT NULL,
  n INTEGER NOT NULL,
  english TEXT NOT NULL,    -- the translation ("edge; verge")
  definition TEXT,          -- the English definition
  PRIMARY KEY (entry_id, n)
) WITHOUT ROWID;
CREATE INDEX entries_lemma ON entries(lemma);
CREATE VIRTUAL TABLE lemma_fts USING fts4(content="entries", lemma);
CREATE VIRTUAL TABLE english_fts USING fts4(entry_id, n, english, notindexed=entry_id, notindexed=n);
"""


def feats(el):
    return {f.get("att"): f.get("val") for f in el.findall("feat")}


def nfc(s):
    return unicodedata.normalize("NFC", s.strip()) if s else s


def parse_entry(e):
    """One LexicalEntry -> (row, senses) or None when it has no English."""
    f = feats(e)
    lemma = nfc(feats(e.find("Lemma")).get("writtenForm", ""))
    senses, example = [], None
    for s in e.findall("Sense"):
        for eq in s.findall("Equivalent"):
            q = feats(eq)
            if q.get("language") == "영어" and (q.get("lemma") or "").strip():
                senses.append((nfc(q["lemma"]), nfc(q.get("definition")) or None))
                break
        if example is None:
            for ex in s.findall("SenseExample"):
                x = feats(ex)
                if x.get("type") == "문장" and x.get("example"):
                    example = nfc(x["example"])
                    break
    if not lemma or not senses:
        return None
    unit = f.get("lexicalUnit")
    pos = UNIT.get(unit) or POS.get(f.get("partOfSpeech"))
    # An idiom (관용구, 속담) sits after its headword with the same id and its own Lemma and Sense.
    level = f.get("vocabularyLevel") if f.get("vocabularyLevel") in LEVELS else None
    row = (int(e.get("val")), lemma, int(f.get("homonym_number") or 0), pos, level, nfc(f.get("origin")) or None, example)
    return row, senses[:MAX_SENSES]


def build(src: Path, out: Path) -> dict:
    files = sorted(src.glob("*.xml"))
    if not files:
        sys.exit(f"no *.xml in {src}")
    tmp = out.with_suffix(".tmp")
    tmp.unlink(missing_ok=True)
    db = sqlite3.connect(tmp)
    db.executescript(SCHEMA)
    read, levels = 0, Counter()
    for path in files:
        for _, el in ET.iterparse(path, events=("end",)):
            if el.tag != "LexicalEntry":
                continue
            read += 1
            parsed = parse_entry(el)
            el.clear()
            if parsed is None:
                continue
            row, senses = parsed
            levels[row[4] or "none"] += 1
            eid = db.execute("INSERT INTO entries VALUES (NULL,?,?,?,?,?,?,?)", row).lastrowid
            db.executemany("INSERT INTO senses VALUES (?,?,?,?)", [(eid, i + 1, en, d) for i, (en, d) in enumerate(senses)])
            db.executemany("INSERT INTO english_fts(entry_id, n, english) VALUES (?,?,?)", [(eid, i + 1, en) for i, (en, _) in enumerate(senses)])
    db.execute("INSERT INTO lemma_fts(lemma_fts) VALUES ('rebuild')")
    db.execute("INSERT INTO english_fts(english_fts) VALUES ('optimize')")
    db.execute("INSERT INTO lemma_fts(lemma_fts) VALUES ('optimize')")
    db.commit()
    english = db.execute("SELECT count(*) FROM entries").fetchone()[0]
    db.execute("VACUUM")
    db.close()
    os.replace(tmp, out)
    return {"read": read, "with_english": english, "levels": dict(levels), "bytes": out.stat().st_size}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("src", type=Path)
    ap.add_argument("--out", type=Path, default=Path(__file__).resolve().parents[2] / "app/src/main/assets/dictionary.db")
    a = ap.parse_args()
    r = build(a.src, a.out)
    print(f"entries read: {r['read']}")
    print(f"with English: {r['with_english']} ({100 * r['with_english'] / r['read']:.1f} %)")
    print("by level: " + ", ".join(f"{k} {v}" for k, v in sorted(r["levels"].items())))
    print(f"size: {r['bytes'] / 1e6:.1f} MB -> {a.out}")


if __name__ == "__main__":
    main()
