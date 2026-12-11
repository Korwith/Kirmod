#!/usr/bin/env bash
# Writes the downloads tables (see ci/downloads.py). EXTRAS_DIR defaults to ../Kirmod-Extras.
#   ci/downloads.sh [kirmod|extras [OUT]]    (default: both, as DOWNLOADS.md in each repo)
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
    *) sed -n '2,3p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2 ;;
esac
