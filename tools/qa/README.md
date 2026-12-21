# The QA app

A copy of the app with its own id (`com.dero.juststudykorean.qa`), its own name on the phone (**StudyQA**, from
`app/src/qa/res/values/strings.xml`; same icon) and its own data, for testing on the phone with the
owner's backup. It never replaces the owner's app and is never shipped. It is uninstalled at the end of every test.

## Build

    tools/qa/build_qa.sh            # the QA app and its test APK
    tools/qa/build_qa.sh --picker   # the same, with the QA game picker in Games ("QA: <game> ▾", streak, lose round)

- The `qa` build type exists only with `-Pjuststudy.qa` (`app/build.gradle.kts`): release code without R8, debuggable,
  debug-signed, `testBuildType = "qa"` and UiAutomator for the tests. Normal builds and CI do not see it.
- Kept out of git (they hold the owner's data or QA-only code): the backup `app/src/androidTest/assets/qa_backup.zip`,
  the harness `app/src/androidTest/java/com/dero/juststudykorean/qa/` (`QaImport.kt`, `QaUi.kt`…) and the picker
  `qa/private/harness/picker.patch`. The script stops if the backup or `QaImport.kt` is missing, and takes the picker back
  even when the build fails.

## Use (airplane mode on, set by the owner)

    adb install -r app/build/outputs/apk/qa/app-qa.apk
    adb install -r app/build/outputs/apk/androidTest/qa/app-qa-androidTest.apk
    adb shell am instrument -w -e class com.dero.juststudykorean.qa.QaImport com.dero.juststudykorean.qa.test/androidx.test.runner.AndroidJUnitRunner
    # … the test, driving only the QA app; read only app labels, never note text …
    adb uninstall com.dero.juststudykorean.qa.test
    adb uninstall com.dero.juststudykorean.qa
