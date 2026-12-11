#!/bin/bash
set -e
cd /downloads/work/apk
KS=/downloads/advanced-translator-signing/at-release.jks
PWFILE=/downloads/advanced-translator-signing/at-release-password.txt

if [ ! -f "$KS" ]; then
  mkdir -p /downloads/advanced-translator-signing
  python3 -c "import secrets,sys; open('$PWFILE','w').write(secrets.token_urlsafe(24))"
  keytool -genkeypair -keystore "$KS" -alias atrelease -keyalg RSA -keysize 2048 \
    -validity 10950 -dname "CN=Advanced Translator, O=Ahmed Dargham, C=EG" \
    -storepass:file "$PWFILE" -keypass:file "$PWFILE"
  echo "created keystore $KS"
fi

./bt/android-14/zipalign -p -f 4 unsigned-renamed.apk aligned.apk
echo "aligned"

./bt/android-14/apksigner sign --ks "$KS" --ks-key-alias atrelease \
  --ks-pass "file:$PWFILE" --key-pass "file:$PWFILE" \
  --out Advanced-Translator-0.8.7-arm64.apk aligned.apk
echo "signed"

./bt/android-14/apksigner verify --print-certs --verbose Advanced-Translator-0.8.7-arm64.apk | head -25
ls -l Advanced-Translator-0.8.7-arm64.apk
sha256sum Advanced-Translator-0.8.7-arm64.apk
