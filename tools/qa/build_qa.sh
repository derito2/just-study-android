#!/bin/zsh
# Builds the local QA app (com.dero.juststudykorean.qa, shown as "StudyQA") and its test APK; how to use it: tools/qa/README.md.
# --picker: also the QA game picker (qa/private/harness/picker.patch), applied only for this build and always taken back.
set -euo pipefail
cd "${0:A:h}/../.."
picker=qa/private/harness/picker.patch
if [[ "${1:-}" == "--picker" ]]; then
  git apply "$picker"
  trap 'git apply -R "$picker"' EXIT
fi
for f in app/src/androidTest/java/com/dero/juststudykorean/qa/QaImport.kt app/src/androidTest/assets/qa_backup.zip; do
  [[ -s "$f" ]] || { echo "missing $f (see tools/qa/README.md)"; exit 1; }
done
./gradlew -Pjuststudy.qa :app:assembleQa :app:assembleQaAndroidTest
ls -l app/build/outputs/apk/qa/app-qa.apk app/build/outputs/apk/androidTest/qa/app-qa-androidTest.apk
