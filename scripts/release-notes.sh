#!/usr/bin/env bash
# Writes Markdown release notes for Goal Crusher to stdout.
#
#   scripts/release-notes.sh [version] [previous-tag] [repo] [commit]
#
# - version: shown in the title (defaults to versionName from app/build.gradle.kts).
# - previous-tag: notes cover commits after it (all commits when empty or unknown).
# - repo: "owner/name" for the screenshot links (defaults to $GITHUB_REPOSITORY).
# - commit: the commit the screenshots come from (defaults to HEAD).
#
# Screenshot links use github.com/<repo>/raw/<commit>/..., which also works on a
# private repo for anyone signed in with access.
set -euo pipefail

version="${1:-$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)}"
prev="${2:-}"
repo="${3:-${GITHUB_REPOSITORY:-progklb/goal-crusher}}"
sha="${4:-$(git rev-parse HEAD)}"
raw="https://github.com/$repo/raw/$sha"

if [[ -n "$prev" ]] && git rev-parse -q --verify "$prev^{commit}" >/dev/null; then
  range="$prev..$sha"; since="Since $prev:"
else
  range="$sha"; since="Everything in this first release:"
fi

echo "# Goal Crusher $version"
echo
echo "<img src=\"$raw/docs/icon.png\" width=\"72\" alt=\"Goal Crusher icon\">"
echo
echo "A bullet-journal style planner and journal for Android, inspired by JashiiCorrin."
echo
echo "## What's new"
echo
# A plain version like v1.1.1 uses CHANGELOG.md: its own section and any others newer than the
# previous release. Builds in between (v1.1.1-build.5) list their commits instead.
number() { sed -E 's/^v//; s/-build.*//' <<<"$1"; }
written=""
if [[ "$version" =~ ^v?[0-9]+(\.[0-9]+)+$ && "$(number "$version")" != "$(number "$prev")" && -f CHANGELOG.md ]]; then
  written="$(awk -v from="## $(number "$version")" -v to="## $(number "$prev")" \
    '$0 == to { exit } $0 == from { on = 1 } on { sub(/^## /, "### Version "); print }' CHANGELOG.md)"
fi
if [[ -n "$written" ]]; then
  printf '%s\n\n' "$written"
else
echo "$since"
echo
# Commit subjects, oldest first, no merges or commits that only update the notes. "feat:"/"fix:" style prefixes are grouped when present.
subjects="$(git log --reverse --no-merges --format='%s' "$range" | grep -viE '^release notes' || true)"
if grep -qE '^(feat|fix|docs|chore|refactor|style|perf|test|build|ci)(\(.+\))?!?:' <<<"$subjects"; then
  for group in "feat:New" "fix:Fixes" "perf:Performance" "docs:Docs" "refactor|style|chore|build|ci|test:Other changes"; do
    pat="${group%%:*}"; title="${group#*:}"
    lines="$(grep -E "^($pat)(\(.+\))?!?:" <<<"$subjects" | sed -E 's/^[a-z]+(\([^)]*\))?!?: */- /' || true)"
    [[ -n "$lines" ]] && printf '### %s\n\n%s\n\n' "$title" "$lines"
  done
  rest="$(grep -vE '^(feat|fix|docs|chore|refactor|style|perf|test|build|ci)(\(.+\))?!?:' <<<"$subjects" | sed 's/^/- /' || true)"
  [[ -n "$rest" ]] && printf '### More\n\n%s\n\n' "$rest"
else
  sed 's/^/- /' <<<"$subjects"
  echo
fi
fi

echo "## Screenshots"
echo
# A 3-column table per group, captioned from the file names (tablet-plan-year.png -> "Plan year").
gallery() {
  local heading="$1" prefix="$2" width="$3" n=0 f name page
  # In tab order, then anything else.
  local order=(today week plan-year plan-goals plan-quarter plan-cycle plan-reset plan-repeating habits side-quests lists year then-again letter) files=()
  for page in "${order[@]}"; do [[ -e "docs/screenshots/$prefix-$page.png" ]] && files+=("docs/screenshots/$prefix-$page.png"); done
  for f in docs/screenshots/"$prefix"-*.png; do
    [[ -e "$f" ]] || continue
    [[ " ${files[*]-} " == *" $f "* ]] || files+=("$f")
  done
  (( ${#files[@]} )) || return 0
  echo "### $heading"
  echo
  echo "<table>"
  for f in "${files[@]}"; do
    name="$(basename "$f" .png)"; name="${name#"$prefix"-}"; name="${name//-/ }"; name="$(tr '[:lower:]' '[:upper:]' <<<"${name:0:1}")${name:1}"
    (( n % 3 == 0 )) && echo "<tr>"
    echo "<td align=\"center\"><img src=\"$raw/$f\" width=\"$width\" alt=\"$name\"><br>$name</td>"
    (( n % 3 == 2 )) && echo "</tr>"
    n=$((n + 1))
  done
  (( n % 3 != 0 )) && echo "</tr>"
  echo "</table>"
  echo
}
gallery "Tablet" tablet 280
gallery "Phone" phone 160
gallery "Dark mode" dark 280

echo "## Install"
echo
echo "1. Download the \`.apk\` file attached below onto your Android phone or tablet (Android 8 or newer)."
echo "2. Open it. If Android asks, allow installs from your browser or file manager."
echo "3. Tap **Install**."
echo
echo "This is a debug build, made for testing on your own devices rather than for the Play Store."
