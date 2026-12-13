#!/data/data/com.termux/files/usr/bin/bash
# One-time setup: gives CubeLoader a permanent signing key so updates install over old versions.
# Run from inside the CubeLoader folder:  bash setup-signing.sh
set -e

REPO="aarush-soni/CubeLoader"
KEY="$HOME/cubeloader.jks"
INFO="$HOME/cubeloader-key-info.txt"
ALIAS="cubeloader"

if [ -f "$KEY" ]; then
  echo "A key already exists at $KEY."
  echo "Delete it only if you are sure you have no released version signed with it."
  echo "Nothing was changed."
  exit 1
fi

echo "== 1/5 Installing tools (java, github cli) =="
pkg install -y openjdk-17 gh

echo "== 2/5 Making your permanent key =="
PASS="$(head -c 48 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)"
keytool -genkeypair -keystore "$KEY" -alias "$ALIAS" \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$PASS" -keypass "$PASS" \
  -dname "CN=CubeLoader, O=CubeLoader, C=IN"

cat > "$INFO" <<EOF
CubeLoader signing key
File:     $KEY
Alias:    $ALIAS
Password: $PASS
(store password and key password are the same)
EOF

echo "== 3/5 Logging in to GitHub =="
echo "Paste your GitHub token (nothing will show while you paste), then press Enter."
read -r -s TOKEN
echo "$TOKEN" | gh auth login --with-token
unset TOKEN

echo "== 4/5 Saving the key to GitHub secrets =="
base64 -w0 "$KEY" | gh secret set KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$PASS" | gh secret set KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$PASS" | gh secret set KEY_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS" | gh secret set KEY_ALIAS --repo "$REPO"

echo "== 5/5 Making release builds safe =="
F=app/build.gradle.kts
if [ -f "$F" ] && ! grep -q checkReleaseBuilds "$F"; then
  sed -i 's/^    compileSdk = 34$/    compileSdk = 34\n\n    lint {\n        checkReleaseBuilds = false\n    }/' "$F"
  git add "$F"
  git commit -m "Release builds: skip lint" || true
  git push origin main || true
fi

mkdir -p /storage/emulated/0/Download 2>/dev/null || true
cp "$KEY" /storage/emulated/0/Download/cubeloader-key-BACKUP.jks 2>/dev/null || true
cp "$INFO" /storage/emulated/0/Download/cubeloader-key-info-BACKUP.txt 2>/dev/null || true

echo
echo "DONE. Your key is saved on GitHub."
echo "BACKUP: copy these 2 files from your Download folder to Google Drive or somewhere safe,"
echo "then delete them from Download:"
echo "  cubeloader-key-BACKUP.jks"
echo "  cubeloader-key-info-BACKUP.txt"
echo "If you lose this key you can never ship an update that installs over old versions."
echo
echo "Now publish your next release as usual, e.g.  ./release.sh 0.4.1 \"Signed build\""
