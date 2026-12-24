#!/usr/bin/env bash
# Usage: hotspots.sh <git-repo> [since]   Lists the most changed Java files and
# the pairs of files that change in the same commit.
set -euo pipefail
repo=${1:?usage: hotspots.sh <git-repo> [since]}
since=${2:-"12 months ago"}
log() { git -C "$repo" log --since="$since" --name-only --pretty=format:'@@'; }

echo "== Hotspots (commits touching the file)"
log | grep '\.java$' | sort | uniq -c | sort -rn | head -15 || true

echo "== Change coupling (commits touching both files)"
log | awk '
  function flush(   i, j) {
    if (n > 1 && n <= 30)
      for (i = 1; i <= n; i++)
        for (j = i + 1; j <= n; j++) {
          a = f[i]; b = f[j]
          if (a > b) { t = a; a = b; b = t }
          pair[a "  <->  " b]++
        }
    n = 0
  }
  /^@@/    { flush(); next }
  /\.java$/ { f[++n] = $0 }
  END      { flush(); for (p in pair) if (pair[p] > 1) print pair[p], p }
' | sort -rn | head -15 || true
