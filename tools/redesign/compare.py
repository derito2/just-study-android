"""Phase 19A: before (the app's own screenshot tests, app/src/test/screenshots) and after (this project's mockups),
side by side, into qa/inbox/fase-19/out/compare/ (outside git).

    ./gradlew -p tools/redesign recordRoborazziDebug && python3 tools/redesign/compare.py
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
BEFORE, AFTER = ROOT / "app/src/test/screenshots", ROOT / "tools/redesign/build/outputs/roborazzi"
OUT = ROOT / "qa/inbox/fase-19/out/compare"
# after name -> (before light, before dark): the closest current capture of the same screen
PAIRS = {
    "dashboard": ("dashboard_studied", "dashboard_dark"), "library": ("library_ready", "library_empty_dark"),
    "flashcards_decks": ("flashcards_decks", "flashcards_decks_dark"), "flashcards_front": ("flashcards_front", "flashcards_listen_front_dark"),
    "flashcards_back": ("flashcards_back", "flashcards_listen_back_dark"), "quiz_home": ("quiz_home", "quiz_form_speak_off_dark"),
    "quiz_question": ("quiz_question", "quiz_options_dark"), "quiz_correct": ("quiz_speak_matches", "quiz_speak_matches_dark"),
    "quiz_wrong": ("quiz_wrong", "quiz_typed_dark"), "quiz_results": ("quiz_results", "quiz_results_spoken_dark"),
    "grammar": ("grammar_open", None), "teacher": ("teacher_answer", None),
    "games_board": ("games_word_match", "games_word_match_dark"), "settings": ("settings_reminder_light", "settings_reminder_dark"),
}
W, H, PAD, HEAD = 540, 1188, 24, 70


def tile(path):
    if path is None or not path.exists():
        im = Image.new("RGB", (W, H), (235, 238, 244))
        ImageDraw.Draw(im).text((W // 2 - 90, H // 2), "no current capture", fill=(90, 100, 120))
        return im
    return Image.open(path).convert("RGB").resize((W, H), Image.LANCZOS)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    font = ImageFont.load_default(size=28)
    for name, (bl, bd) in PAIRS.items():
        for mode, before in (("light", bl), ("dark", bd)):
            after = AFTER / f"{name}_{mode}.png"
            if not after.exists():
                continue
            canvas = Image.new("RGB", (W * 2 + PAD * 3, H + HEAD + PAD), (24, 28, 40))
            d = ImageDraw.Draw(canvas)
            d.text((PAD, 20), f"BEFORE · {before or '—'}", fill=(200, 210, 230), font=font)
            d.text((W + PAD * 2, 20), f"AFTER · {name} ({mode})", fill=(255, 255, 255), font=font)
            canvas.paste(tile(BEFORE / f"{before}.png" if before else None), (PAD, HEAD))
            canvas.paste(tile(after), (W + PAD * 2, HEAD))
            canvas.save(OUT / f"{name}_{mode}.png")
    print(len(list(OUT.glob("*.png"))), "comparisons in", OUT.relative_to(ROOT))


if __name__ == "__main__":
    main()
