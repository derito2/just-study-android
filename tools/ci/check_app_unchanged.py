"""Phase 18 (D18-3): the bench (tools/aibench) leaves :app as it was in 0.18.0. Fails (exit 1) if :app's release
dependencies or its merged release manifest differ from the baseline (tools/aibench/baseline/, taken before the bench
existed; the version attributes are ignored), or if a merged manifest of the bench asks for INTERNET.
Phase 19B (D19-21): the dependency baseline was refreshed once to add app.rive:rive-android, on purpose; the manifest is unchanged.
0.21.0 PR E (D021-4, reverts D18-3): refreshed once more to add litertlm-android 0.18.0 (with gson and kotlin-reflect), for embeddings only; the manifest is unchanged.
0.21.0 PR F (D021-17): the manifest baseline was refreshed once to add NlpService (android:process=":nlp", not exported, no permission).
0.22.0 header PR (#177): the dependency baseline was refreshed for Compose BOM 2026.11.01 (androidx only); the manifest is unchanged.
0.21.5 splash (D0234-7): the manifest baseline was refreshed once to add android:configChanges="uiMode" to MainActivity; no permission changes.

    ./gradlew -q :app:dependencies --configuration releaseRuntimeClasspath > build/app_release_deps.txt
    ./gradlew :app:processReleaseMainManifest :tools:aibench:processDebugMainManifest
    python3 tools/ci/check_app_unchanged.py

Standard library only.
"""

from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ROOT = Path(__file__).resolve().parents[2]
BASELINE = ROOT / "tools/aibench/baseline"
VERSION_ATTRS = {f"{ANDROID}versionCode", f"{ANDROID}versionName"}


def dependency_tree(path: Path) -> list[str]:
    """The tree lines of a `gradle dependencies` report (no headers, timings or footnotes)."""
    return [line.rstrip() for line in path.read_text().splitlines() if line.startswith(("+---", "\\---", "|"))]


def manifest(path: Path) -> str:
    """The merged manifest, canonical and without its version attributes."""
    root = ET.parse(path).getroot()
    for attr in VERSION_ATTRS:
        root.attrib.pop(attr, None)
    return ET.canonicalize(ET.tostring(root, encoding="unicode"), strip_text=True)


def permissions(path: Path) -> set[str]:
    return {e.get(f"{ANDROID}name", "") for e in ET.parse(path).getroot().iter("uses-permission")}


def problems(base_deps: Path, deps: Path, base_manifest: Path, app_manifest: Path, bench_manifests: list[Path]) -> list[str]:
    out = []
    if dependency_tree(base_deps) != dependency_tree(deps):
        out.append(":app release dependencies differ from the 0.18.0 baseline")
    if manifest(base_manifest) != manifest(app_manifest):
        out.append(":app merged release manifest differs from the 0.18.0 baseline")
    if not bench_manifests:
        out.append("no merged manifest of tools/aibench (build it first)")
    for m in bench_manifests:
        if "android.permission.INTERNET" in permissions(m):
            out.append(f"tools/aibench asks for INTERNET: {m.relative_to(ROOT) if m.is_relative_to(ROOT) else m}")
    return out


def main() -> int:
    app_manifests = sorted(ROOT.glob("app/build/intermediates/merged_manifest/release/*/AndroidManifest.xml"))
    if not app_manifests:
        print("no merged release manifest of :app (build it first)")
        return 1
    found = problems(
        BASELINE / "app_release_deps.txt", ROOT / "build/app_release_deps.txt",
        BASELINE / "app_release_manifest.xml", app_manifests[0],
        sorted(ROOT.glob("tools/aibench/build/intermediates/merged_manifest/*/*/AndroidManifest.xml")),
    )
    for p in found:
        print(p)
    if not found:
        print(":app unchanged (dependencies and merged manifest); tools/aibench without INTERNET")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
