"""Writes the PoC's androidTest assets (app/src/androidTest/assets/meaning-poc/) from corpus.py and queries.py.
Usage: python3 -I tools/meaning_poc/build.py   (from the repo root)"""
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
import corpus, queries

out = Path("app/src/androidTest/assets/meaning-poc"); out.mkdir(parents=True, exist_ok=True)
entries = corpus.entries()
ids = {ko: i for i, _, ko, _ in entries}
(out / "corpus.json").write_text(json.dumps([{"id": i, "topic": t, "korean": ko, "text": x} for i, t, ko, x in entries], ensure_ascii=False, indent=0))
rows = []
for kind in ("english", "korean", "missing"):
    for n, (q, ans) in enumerate(getattr(queries, kind.upper())):
        # the threshold is set with the even ones and measured with the odd ones (D021-5: no cheating)
        rows.append({"kind": kind, "query": q, "answers": [ids[w] for w in ans.split()], "half": "set" if n % 2 == 0 else "measure"})
for n, q in enumerate(queries.NOTHING):
    rows.append({"kind": "nothing", "query": q, "answers": [], "half": "set" if n % 2 == 0 else "measure"})
# second round: only measured, never used to set a threshold or a margin
for q, ans in queries.NEW_RELATED:
    rows.append({"kind": "new_related", "query": q, "answers": [ids[w] for w in ans.split()], "half": "new"})
for q in queries.NEW_NOTHING:
    rows.append({"kind": "new_nothing", "query": q, "answers": [], "half": "new"})
(out / "queries.json").write_text(json.dumps(rows, ensure_ascii=False, indent=0))
print(len(entries), "entries,", len(rows), "queries")
