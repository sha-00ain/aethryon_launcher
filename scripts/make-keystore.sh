#!/usr/bin/env bash
# Creates a release keystore and the files/secrets needed to sign Aethryon releases.
# Run this on YOUR machine. The key must never be committed or shared.
set -euo pipefail
OUT="${1:-release.jks}"
ALIAS="${2:-aethryon}"
if [ -e "$OUT" ]; then echo "$OUT already exists, refusing to overwrite" >&2; exit 1; fi
read -r -s -p "Choose a keystore password (min 8 chars): " PASS; echo
read -r -s -p "Repeat it: " PASS2; echo
[ "$PASS" = "$PASS2" ] || { echo "Passwords differ" >&2; exit 1; }
keytool -genkeypair -v -keystore "$OUT" -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PASS" -keypass "$PASS" -dname "CN=Aethryon, O=Aethryon, C=US"
cat > keystore.properties <<PROPS
storeFile=$(cd "$(dirname "$OUT")" && pwd)/$(basename "$OUT")
storePassword=$PASS
keyAlias=$ALIAS
keyPassword=$PASS
PROPS
echo
echo "Created $OUT and keystore.properties (both are git-ignored). BACK THE KEYSTORE UP: losing it means you cannot update an installed release."
echo
echo "To sign in GitHub Actions, add these repository secrets (gh CLI shown):"
echo "  base64 -w0 $OUT | gh secret set AETHRYON_KEYSTORE_B64"
echo "  gh secret set AETHRYON_KEYSTORE_PASSWORD   # the password you typed"
echo "  gh secret set AETHRYON_KEY_ALIAS           # $ALIAS"
echo "  gh secret set AETHRYON_KEY_PASSWORD        # the same password"
echo "Then push a tag, e.g.: git tag v1.0.0 && git push origin v1.0.0"
