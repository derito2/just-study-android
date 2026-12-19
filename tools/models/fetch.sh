#!/bin/zsh
# D021-5: which model goes in models/ (git-ignored) and whether the one there is right. It downloads nothing:
# the owner downloads it in the browser (Apache-2.0, no login) and moves it to models/, never leaving it in Downloads.
# Usage: tools/models/fetch.sh        (from the repo root)
set -eu
cd "$(dirname "$0")/../.."
while read -r name sha size; do
  [ -n "$name" ] || continue
  f=models/$name
  if [ ! -f "$f" ]; then
    echo "MISSING $f"
    echo "  download: https://huggingface.co/litert-community/embeddinggemma-2-text-270m-litert-lm/resolve/main/$name"
    echo "  then move it to $f (without it the app builds the same, with the search by meaning off)"
    continue
  fi
  got_size=$(stat -f %z "$f" 2>/dev/null || stat -c %s "$f")
  got_sha=$(shasum -a 256 "$f" | cut -d' ' -f1)
  if [ "$got_size" = "$size" ] && [ "$got_sha" = "$sha" ]; then echo "OK $f"; else echo "WRONG $f: $got_size bytes, sha256 $got_sha (expected $size, $sha)"; exit 1; fi
done < tools/models/models.sha256
