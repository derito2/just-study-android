# tools/aibench — Gemma 4 bench (phase 18)

A separate app (`com.dero.aibench`, never `INTERNET`; only ML Kit's AICore binding, as :app) that runs a `.litertlm` model with LiteRT-LM on the
three uses Nano does badly (docs/FASE_18_PLAN.md §1): Teacher (20), the judge (20) and Korean examples (30). The prompts
and validators are the app's own (`:core:korean`); the sets are invented (`BenchSets.kt`), never the owner's notes.
`:app` does not depend on it: `tools/ci/check_app_unchanged.py` (CI) compares :app's release dependencies and merged
manifest with `baseline/` (0.18.0, taken before the bench existed; version attributes ignored).

    ./gradlew :tools:aibench:assembleDebug
    adb install -r tools/aibench/build/outputs/apk/debug/aibench-debug.apk
    # the model, one exact file (D18-4): JustStudyApp/models/<file>.litertlm
    adb push models/<file>.litertlm /data/local/tmp/<file>.litertlm
    adb shell run-as com.dero.aibench cp /data/local/tmp/<file>.litertlm files/
    adb shell rm /data/local/tmp/<file>.litertlm
    adb shell am start -n com.dero.aibench/.BenchActivity --es model <file>.litertlm [--es use teacher|judge|examples] [--ez gpu true] [--ei repeat 1]
    adb shell am start -n com.dero.aibench/.BenchActivity --es model nano   # the reference: the app's Gemini Nano (MlKitNano)
    adb logcat -s AiBench            # counts and times only
    adb shell run-as com.dero.aibench cat files/<model>_cpu.csv > build/<model>_cpu.csv
    adb uninstall com.dero.aibench   # at the end, with its models (D18-6)
