"""tools/ci/check_app_unchanged.py on sample files (no Android build needed). Phase 18, D18-3."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "ci"))

import check_app_unchanged as c  # noqa: E402

DEPS = """
------------------------------------------------------------
Project ':app'
------------------------------------------------------------

releaseRuntimeClasspath - Runtime classpath of '/release'.
+--- project :core:data
|    \\--- androidx.room3:room3-runtime:3.0.0
\\--- com.google.mlkit:genai-prompt:1.0.0-beta5

(*) - Indicates repeated occurrences of a transitive dependency subtree.

BUILD SUCCESSFUL in 3s
"""

MANIFEST = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.dero.juststudykorean"
    android:versionCode="15" android:versionName="0.18.0">
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <application android:allowBackup="false">
        <activity android:name="com.dero.juststudykorean.MainActivity" android:exported="true" />
    </application>
</manifest>
"""

BENCH = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.dero.aibench">
    <application android:allowBackup="false">
        <activity android:name="com.dero.aibench.BenchActivity" android:exported="true" />
    </application>
</manifest>
"""


def write(tmp_path, name, text):
    path = tmp_path / name
    path.write_text(text)
    return path


def check(tmp_path, deps=DEPS, manifest=MANIFEST, bench=BENCH):
    return c.problems(
        write(tmp_path, "base_deps.txt", DEPS), write(tmp_path, "deps.txt", deps),
        write(tmp_path, "base.xml", MANIFEST), write(tmp_path, "app.xml", manifest),
        [write(tmp_path, "bench.xml", bench)],
    )


def test_the_same_app_passes_even_with_another_version(tmp_path):
    other_version = MANIFEST.replace('"15"', '"16"').replace('"0.18.0"', '"0.18.1"')
    other_report = DEPS.replace("BUILD SUCCESSFUL in 3s", "BUILD SUCCESSFUL in 9s")
    assert check(tmp_path, deps=other_report, manifest=other_version) == []


def test_a_new_dependency_of_the_app_fails(tmp_path):
    deps = DEPS.replace("\\--- com.google.mlkit", "+--- com.google.ai.edge.litertlm:litertlm-android:0.18.0\n\\--- com.google.mlkit")
    assert [p for p in check(tmp_path, deps=deps) if "dependencies" in p]


def test_a_new_permission_of_the_app_fails(tmp_path):
    manifest = MANIFEST.replace("<application", '<uses-permission android:name="android.permission.INTERNET" />\n    <application')
    assert [p for p in check(tmp_path, manifest=manifest) if "manifest" in p]


def test_the_bench_may_not_ask_for_internet(tmp_path):
    bench = BENCH.replace("<application", '<uses-permission android:name="android.permission.INTERNET" />\n    <application')
    assert [p for p in check(tmp_path, bench=bench) if "INTERNET" in p]


def test_a_missing_bench_manifest_fails(tmp_path):
    problems = c.problems(
        write(tmp_path, "a.txt", DEPS), write(tmp_path, "b.txt", DEPS), write(tmp_path, "a.xml", MANIFEST), write(tmp_path, "b.xml", MANIFEST), [],
    )
    assert problems
