"""golden/fsrs.json from py-fsrs (pinned: fsrs==6.3.0), for D021-14.

Invented review sequences only (ratings and the time between reviews), never anyone's notes.
Fuzz off: the Kotlin port has to give the same state and interval at every step.

    python3 -m venv /tmp/fsrsenv && /tmp/fsrsenv/bin/pip install fsrs==6.3.0
    /tmp/fsrsenv/bin/python -I tools/golden/export_fsrs_golden.py --out golden/fsrs.json
"""

import argparse
import json
import random
from datetime import datetime, timedelta, timezone
from importlib.metadata import version

from fsrs import Card, Rating, Scheduler

PINNED = "6.3.0"
RETENTIONS = (0.80, 0.90, 0.95)
SEQUENCES_PER_RETENTION = 120
START = datetime(2026, 1, 1, 9, 0, tzinfo=timezone.utc)
# minutes between reviews: same session, same day, a few days, weeks, months
GAPS = (0, 1, 10, 15, 25, 60, 300, 1440, 2 * 1440, 3 * 1440, 6 * 1440, 13 * 1440, 30 * 1440, 75 * 1440, 200 * 1440, 400 * 1440)


def scheduler(retention: float) -> Scheduler:
    return Scheduler(
        desired_retention=retention,
        learning_steps=(timedelta(minutes=10),),
        relearning_steps=(timedelta(minutes=10),),
        maximum_interval=365,
        enable_fuzzing=False,
    )


def step_row(card: Card, rating: Rating, gap: int, at: datetime) -> dict:
    return {
        "rating": rating.name.lower(),
        "gap_minutes": gap,
        "state": int(card.state),
        "step": card.step,
        "stability": card.stability,
        "difficulty": card.difficulty,
        "interval_minutes": round((card.due - at).total_seconds() / 60),
    }


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("--out", required=True)
    out = p.parse_args().out
    assert version("fsrs") == PINNED, f"needs fsrs=={PINNED}"
    rng = random.Random(21)
    sequences = []
    for retention in RETENTIONS:
        s = scheduler(retention)
        for _ in range(SEQUENCES_PER_RETENTION):
            card, at, steps = Card(), START, []
            for _ in range(rng.randint(1, 14)):
                rating = rng.choice(list(Rating))
                # mostly when it was due, sometimes early or late
                due_gap = max(0, round((card.due - at).total_seconds() / 60))
                gap = due_gap if steps and rng.random() < 0.5 else (0 if not steps else rng.choice(GAPS))
                at = at + timedelta(minutes=gap)
                card, _ = s.review_card(card, rating, at)
                steps.append(step_row(card, rating, gap, at))
            sequences.append({"retention": retention, "steps": steps})
    with open(out, "w", encoding="utf-8") as f:
        json.dump({"source": f"py-fsrs {PINNED}", "learning_steps_minutes": [10], "relearning_steps_minutes": [10],
                   "maximum_interval_days": 365, "fuzz": False, "sequences": sequences}, f, indent=1)
        f.write("\n")


if __name__ == "__main__":
    main()
