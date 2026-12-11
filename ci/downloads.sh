#!/usr/bin/env bash
# Rebuilds the downloads pages from the newest GitHub Actions artifacts of main, per Minecraft version:
#
#   ci/downloads.sh                    -> DOWNLOADS.md here, and DOWNLOADS.md in ../Kirmod-Extras (if checked out)
#   ci/downloads.sh kirmod [OUT]       -> only Kirmod's page (default OUT: DOWNLOADS.md in this repo)
#   ci/downloads.sh extras [OUT]       -> only Kirmod Extras' page (default OUT: DOWNLOADS.md in the Extras checkout)
#
# The tables are written by ci/downloads.py. The Extras checkout is $EXTRAS_DIR, or ../Kirmod-Extras. A token
# ($GITHUB_TOKEN, $GH_TOKEN, or `gh auth token` when gh is installed) lifts the API's limit of 60 requests an hour.
set -euo pipefail

KIRMOD_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
EXTRAS_DIR="${EXTRAS_DIR:-$KIRMOD_DIR/../Kirmod-Extras}"
PY="$KIRMOD_DIR/ci/downloads.py"

if [[ -z "${GITHUB_TOKEN:-}${GH_TOKEN:-}" ]] && command -v gh >/dev/null 2>&1; then
    GITHUB_TOKEN="$(gh auth token 2>/dev/null || true)"
    export GITHUB_TOKEN
fi

kirmod() {
    local out="${1:-$KIRMOD_DIR/DOWNLOADS.md}"
    python3 "$PY" kirmod --out "$out"
    echo "Kirmod downloads -> $out"
}

extras() {
    local out="${1:-$EXTRAS_DIR/DOWNLOADS.md}"
    if [[ ! -d "$EXTRAS_DIR/versions" ]]; then
        echo "No Kirmod Extras checkout at $EXTRAS_DIR (set EXTRAS_DIR)" >&2
        return 1
    fi
    python3 "$PY" extras --repo "${EXTRAS_REPO:-Korwith/Kirmod-Extras}" --versions "$EXTRAS_DIR/versions" --out "$out"
    echo "Kirmod Extras downloads -> $out"
}

case "${1:-all}" in
    kirmod) kirmod "${2:-}" ;;
    extras) extras "${2:-}" ;;
    all)
        kirmod
        if [[ -d "$EXTRAS_DIR/versions" ]]; then extras; else echo "Skipping Kirmod Extras: no checkout at $EXTRAS_DIR"; fi
        ;;
    *) sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2 ;;
esac
