#!/data/data/com.termux/files/usr/bin/bash
set -e
VER="$1"
NOTES="${2:-Release v$VER}"
if [ -z "$VER" ]; then
  echo 'Usage: ./release.sh 0.2.0 "what changed"'
  exit 1
fi
F=app/build.gradle.kts
CODE=$(grep -o 'versionCode = [0-9]*' $F | grep -o '[0-9]*')
sed -i "s/versionCode = $CODE/versionCode = $((CODE+1))/" $F
sed -i "s/versionName = \".*\"/versionName = \"$VER\"/" $F
git add -A
git commit -m "Release v$VER" || true
git tag -a "v$VER" -m "$NOTES"
git push origin main
git push origin "v$VER"
echo "Done. Check the Actions tab, then the Releases page."
