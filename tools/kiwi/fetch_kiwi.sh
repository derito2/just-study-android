#!/usr/bin/env bash
# D021-15: Kiwi v0.26.0 (Apache-2.0, code and model) into third_party/kiwi/ (git-ignored): the Android AAR, the base
# model flattened to third_party/kiwi/assets/kiwi_model/. Checked by SHA-256; does nothing if already there. Kiwi's
# LICENSE and NOTICE are in app/src/main/assets/licenses/. The app needs it to build (CI runs it first).
set -euo pipefail
V=v0.26.0
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
OUT=$ROOT/third_party/kiwi
STAMP=$OUT/.fetched-$V
[ -f "$STAMP" ] && { echo "Kiwi $V already in $OUT"; exit 0; }
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
URL=https://github.com/bab2min/Kiwi/releases/download/$V
for f in "kiwi-android-$V.aar" "kiwi_model_${V}_base.tgz"; do curl -fsSL --retry 5 --retry-all-errors --connect-timeout 30 --speed-limit 50000 --speed-time 60 --max-time 900 -o "$TMP/$f" "$URL/$f"; done
cd "$TMP"
sha256sum -c - 2>/dev/null <<SUMS || shasum -a 256 -c - <<SUMS2
72a80227added45e2ad10b3436f29b2bef0beed84eac94b3f7c87f4dd572c672  kiwi-android-$V.aar
544210d3570ab29d7de1bc9b0f386a7bc1858c795a7ae0db7b0000671aabe198  kiwi_model_${V}_base.tgz
SUMS
72a80227added45e2ad10b3436f29b2bef0beed84eac94b3f7c87f4dd572c672  kiwi-android-$V.aar
544210d3570ab29d7de1bc9b0f386a7bc1858c795a7ae0db7b0000671aabe198  kiwi_model_${V}_base.tgz
SUMS2
mkdir model && tar xzf "kiwi_model_${V}_base.tgz" -C model
rm -rf "$OUT" && mkdir -p "$OUT/assets/kiwi_model"
cp model/models/cong/base/* "$OUT/assets/kiwi_model/"
cp "kiwi-android-$V.aar" "$OUT/"
touch "$STAMP"
echo "Kiwi $V in $OUT"
