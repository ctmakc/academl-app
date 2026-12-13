#!/usr/bin/env bash
# The iOS build runs on GitHub's macOS runners. ai-academy-ru is private and its
# macOS minutes are blocked by billing, so the app shell (mobile/ + the workflow,
# no site code, no secrets) is mirrored to the public repo ctmakc/academl-app,
# where macOS minutes are free. Run from the ai-academy-ru checkout:
#   bash mobile/scripts/ios-mirror.sh            -> push; the push builds a signed IPA (artifact)
#   gh workflow run ios-build.yml -R ctmakc/academl-app -f upload=true   -> build + upload to App Store Connect
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
MIRROR=${MIRROR:-ctmakc/academl-app}
BRANCH=${BRANCH:-main}
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
git archive HEAD mobile .github/workflows/ios-build.yml | tar -x -C "$TMP"
SRC=$(git rev-parse --short HEAD)
cd "$TMP"
git init -q -b "$BRANCH"
git remote add origin "https://github.com/$MIRROR.git"
if git fetch -q --depth 1 origin "$BRANCH" 2>/dev/null; then git reset -q --soft FETCH_HEAD; fi
git add -A
git -c user.name="$(git -C "$OLDPWD" config user.name)" -c user.email="$(git -C "$OLDPWD" config user.email)" \
  commit -q -m "Academl app shell from ai-academy-ru@$SRC" || { echo "nothing to mirror"; exit 0; }
git push -q origin "HEAD:$BRANCH"
echo "mirrored ai-academy-ru@$SRC -> $MIRROR:$BRANCH"
