#!/bin/zsh
# 0.21.0 PR C (Kiwi PoC): downloads Kiwi v0.26.0 (Apache-2.0, code and model) into third_party/kiwi/ (git-ignored):
# the Android AAR and the base model, flattened to third_party/kiwi/assets/kiwi_model/. Checked by SHA-256.
# Then: ./gradlew -Pkiwi ...   (without -Pkiwi the app is built without Kiwi, as before).
set -euo pipefail
V=v0.26.0
ROOT=${0:A:h:h:h}
OUT=$ROOT/third_party/kiwi
TMP=$(mktemp -d)
trap 'rm -rf $TMP' EXIT
mkdir -p $OUT
gh release download $V -R bab2min/Kiwi -D $TMP -p "kiwi-android-$V.aar" -p "kiwi_model_${V}_base.tgz"
cd $TMP
shasum -a 256 -c - <<SUMS
72a80227added45e2ad10b3436f29b2bef0beed84eac94b3f7c87f4dd572c672  kiwi-android-$V.aar
544210d3570ab29d7de1bc9b0f386a7bc1858c795a7ae0db7b0000671aabe198  kiwi_model_${V}_base.tgz
SUMS
mkdir model && tar xzf kiwi_model_${V}_base.tgz -C model
rm -rf $OUT/assets && mkdir -p $OUT/assets/kiwi_model
cp model/models/cong/base/* $OUT/assets/kiwi_model/
cp kiwi-android-$V.aar $OUT/
ls -l $OUT $OUT/assets/kiwi_model
