"""D19-19: the owner's photos (picsIcons/) never go to git, only the logo; the old photo-based splash files are gone."""
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def tracked():
    return subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True, check=True).stdout.splitlines()


def test_only_the_logo_is_tracked_from_picsicons():
    assert [f for f in tracked() if f.startswith("picsIcons/")] in ([], ["picsIcons/icono.png"])


def test_no_old_photo_splash_file_is_tracked():
    assert [f for f in tracked() if f.endswith(".svg") and "assets/splash/photo_" in f or "splash_photo_" in f] == []
