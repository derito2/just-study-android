#!/usr/bin/env python3
"""0.21.0 delivery: a copy of a backup with 300 INVENTED flashcards (never your data) in 5 custom decks, with an invented
review history, for the Flashcards macrobenchmark (decks screen and a 20-card session) on every version: each one imports
them with its own importer (0.20.2 with SM-2, 0.21.0 replays them into FSRS). The backup's own tables are kept as they are.
Per deck: 20 new, 20 due (reviewed 3 times, due 1-5 days ago) and 20 learned (due in 3-30 days).
Usage: python3 -I tools/benchmark/invented_cards.py <backup.zip> <out.zip>   (then tools/benchmark/import_backup.sh <out.zip>)
Prints counts only.
"""
import hashlib, json, sys, zipfile
from datetime import datetime, timedelta, timezone

DECKS, PER_DECK = 5, 60
SYL = "가나다라마바사아자차카타파하노루미소우지키토피"


def iso(t):
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def tables(now):
    created = now - timedelta(days=40)
    decks = [{"id": d, "name": f"Bench deck {d}", "created_at": iso(created)} for d in range(1, DECKS + 1)]
    cards, reviews = [], []
    for i in range(DECKS * PER_DECK):
        cid, deck, kind = i + 1, i // PER_DECK + 1, (i % PER_DECK) // 20  # 0 new, 1 due, 2 learned
        word = SYL[i % len(SYL)] + SYL[(i * 7 + 3) % len(SYL)] + SYL[(i * 13 + 5) % len(SYL)]
        history = [] if kind == 0 else [(30, "good", 0, 24), (20, "good", 24, 144), (9 + i % 3, "hard" if i % 4 == 0 else "good", 144, 216)]
        if kind == 2:
            history.append((2, "easy" if i % 5 == 0 else "good", 216, 720))
        due = created if kind == 0 else now - timedelta(days=1 + i % 5) if kind == 1 else now + timedelta(days=3 + i % 28)
        for days, rating, prev, new in history:
            reviews.append({"id": len(reviews) + 1, "flashcard_id": cid, "rating": rating, "reviewed_at": iso(now - timedelta(days=days, minutes=i)),
                            "previous_interval": prev, "new_interval": new})
        cards.append({"id": cid, "vocabulary_id": None, "front": word, "back": f"bench word {cid}", "korean_word": word,
                      "translation": f"bench word {cid}", "romanization": None, "example_sentence": None, "topic_id": None,
                      "difficulty": 0, "ease": 2.5, "interval_hours": history[-1][3] if history else 0,
                      "repetitions": len(history), "due_at": iso(due), "source_chunk_id": None, "example_translation": None,
                      "created_at": iso(created), "custom_deck_id": deck})
    return {"custom_decks": decks, "flashcards": cards, "flashcard_reviews": reviews}


def main(src, dst):
    new = tables(datetime.now(timezone.utc).replace(microsecond=0))
    with zipfile.ZipFile(src) as zin:
        manifest = json.loads(zin.read("manifest.json"))
        for t in new:
            if manifest["tables"][t]["rows"] != 0:
                sys.exit(f"{t} is not empty in the backup: nothing written")
        with zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
            for t, rows in new.items():
                cols = manifest["tables"][t]["columns"]
                data = "".join(json.dumps({c: r[c] for c in cols}, ensure_ascii=False) + "\n" for r in rows).encode()
                zout.writestr(f"tables/{t}.jsonl", data)
                manifest["tables"][t].update(rows=len(rows), sha256=hashlib.sha256(data).hexdigest())
            for item in zin.infolist():
                if item.filename != "manifest.json" and item.filename.removeprefix("tables/").removesuffix(".jsonl") not in new:
                    zout.writestr(item, zin.read(item))
            zout.writestr("manifest.json", json.dumps(manifest, indent=1, ensure_ascii=False))
    print(" ".join(f"{t}={len(r)}" for t, r in new.items()))


if __name__ == "__main__":
    main(*sys.argv[1:3])
