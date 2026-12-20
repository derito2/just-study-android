"""0.21.1 PR B (D0211-2): threshold and margin for Word Sort by meaning, from the phone's sims.tsv (invented words).

The threshold and margin are chosen with half "tune" only: the most words found with precision >= 97 % and no "none"
word placed (ties: the stricter pair). Then they are measured, once, on half "measure". Words a fixed list already places
are left out (the list always wins). Run: python3 -I tools/word_sort_poc/tune.py sims.tsv
"""
import csv
import sys

rows = list(csv.DictReader(open(sys.argv[1]), delimiter="\t"))
cats = list(rows[0].keys())[6:]


def decide(r, t, m):
    s = sorted(((float(r[c]), c) for c in cats), reverse=True)
    return s[0][1] if s[0][0] >= t and s[0][0] - s[1][0] >= m else None


def score(half, method, t, m):
    rs = [r for r in rows if r["half"] == half and r["method"] == method and r["fixed"] == "-"]
    placed = [(r, decide(r, t, m)) for r in rs]
    placed = [(r, c) for r, c in placed if c]
    right = sum(c == r["expected"] for r, c in placed)
    themes = [r for r in rs if r["expected"] != "none"]
    found = sum(1 for r, c in placed if r["expected"] != "none" and c == r["expected"])
    nones = sum(1 for r, c in placed if r["expected"] == "none")
    return dict(placed=len(placed), precision=right / len(placed) if placed else 1.0, recall=found / len(themes), nones=nones, themes=len(themes))


grid_t = [x / 100 for x in range(30, 90)]
grid_m = [x / 200 for x in range(0, 41)]
best = None
for method in ("centroid", "text"):
    for t in grid_t:
        for m in grid_m:
            s = score("tune", method, t, m)
            if s["precision"] >= 0.97 and s["nones"] == 0:
                key = (s["recall"], t, m)
                if best is None or key > best[0]:
                    best = (key, method, t, m, s)
if best is None:
    sys.exit("no threshold reaches 97 % on the tune half")
_, method, t, m, s = best
print(f"chosen on tune: method={method} threshold={t:.2f} margin={m:.3f} -> {s}")
print(f"measure half:   {score('measure', method, t, m)}")
for other in ("centroid", "text"):
    print(f"(both halves, {other}, same pair) tune={score('tune', other, t, m)} measure={score('measure', other, t, m)}")
fixed = sum(1 for r in rows if r["method"] == method and r["fixed"] != "-")
print(f"left out because a fixed list places them: {fixed}")
