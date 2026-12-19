#!/bin/zsh
# D021-16: fills the benchmark app (com.dero.juststudykorean.benchmark, never your app) from a backup, the way
# Settings → Import backup does, and fails if it ends up empty. Prints counts only.
# Usage: tools/benchmark/import_backup.sh <file.jsbackup.zip>   (the benchmark app installed; the file is deleted from the phone)
set -eu
f=${1:?usage: import_backup.sh <file.jsbackup.zip>}
[ -f "$f" ] && [ -s "$f" ] || { echo "No such backup (or empty): $f" >&2; exit 1; }
adb=${ADB:-adb}
P=com.dero.juststudykorean.benchmark
A=$P/com.dero.juststudykorean.benchmark.BenchDataActivity
D=/sdcard/Android/data/$P/files
$adb shell am start -W -n $A >/dev/null # creates its files dir
$adb push "$f" $D/import.jsbackup.zip >/dev/null
$adb shell rm -f $D/bench_data.txt
$adb shell am start -W -n $A --es import import.jsbackup.zip >/dev/null
for i in {1..240}; do s=$($adb shell cat $D/bench_data.txt 2>/dev/null || true); [ -n "$s" ] && break; sleep 1; done
$adb shell rm -f $D/import.jsbackup.zip
echo "${s:-no answer}"
[[ "$s" =~ "^notes_fts=[1-9][0-9]* cards=([0-9]+) backup_cards=([0-9]+)" ]] && (( match[1] >= match[2] )) || { echo "The import failed: nothing to measure." >&2; exit 1; }
echo "Teacher words: $($adb shell cat $D/bench_teacher.txt | grep -c .) of 3"
