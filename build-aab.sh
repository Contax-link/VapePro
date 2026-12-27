#!/usr/bin/env bash
# Prepara un Android App Bundle (AAB) firmato release per Google Play.
#
# NON contiene chiavi o password: le legge da variabili d'ambiente.
# La chiave release va generata e conservata FUORI dal repository.
#
# Requisiti:
#   - JDK 17, Android SDK build-tools 34 (aapt2, d8, zipalign, apksigner)
#   - bundletool (https://github.com/google/bundletool/releases):
#       export BUNDLETOOL_JAR=/percorso/bundletool.jar
#   - chiave release (upload key per Play App Signing):
#       export RELEASE_KEYSTORE=/percorso/vapepro-upload.jks
#       export RELEASE_KEY_ALIAS=upload
#       export RELEASE_STORE_PASS=...   # meglio da password manager/CI secret
#       export RELEASE_KEY_PASS=...
#
# Generazione chiave (una volta sola, fuori dal repo, backup sicuro!):
#   keytool -genkeypair -keystore vapepro-upload.jks -alias upload \
#     -keyalg RSA -keysize 2048 -validity 10000
set -euo pipefail
cd "$(dirname "$0")"

: "${BUNDLETOOL_JAR:?Imposta BUNDLETOOL_JAR=/percorso/bundletool.jar}"
: "${RELEASE_KEYSTORE:?Imposta RELEASE_KEYSTORE=/percorso/chiave.jks (fuori dal repo)}"
: "${RELEASE_KEY_ALIAS:?Imposta RELEASE_KEY_ALIAS}"
: "${RELEASE_STORE_PASS:?Imposta RELEASE_STORE_PASS}"
: "${RELEASE_KEY_PASS:?Imposta RELEASE_KEY_PASS}"

TOOLS="${TOOLS:-$PWD/../.tools}"
export JAVA_HOME="${JAVA_HOME:-$TOOLS/jdk-17.0.21.1+2}"
ANDROID_SDK="${ANDROID_SDK:-$TOOLS/android-sdk}"
BT="$ANDROID_SDK/build-tools/android-14"
[ -d "$BT" ] || BT="$ANDROID_SDK/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_SDK/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

VERSION_CODE="${VERSION_CODE:-14}"
VERSION_NAME="${VERSION_NAME:-1.4.1}"
# Play richiede un targetSdk recente: alzare quando serve e ritestare.
TARGET_SDK="${TARGET_SDK:-34}"

python3 tools/make_icon.py
OUT=build-aab
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/module"

"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link --proto-format -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version "$TARGET_SDK" \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  "$OUT/res.zip"

find src -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

# Modulo base per bundletool: manifest/AndroidManifest.xml (proto),
# res/, resources.pb, dex/classes.dex
mkdir -p "$OUT/module/dex" "$OUT/module/manifest" "$OUT/unpacked"
cp "$OUT/dex/classes.dex" "$OUT/module/dex/"
(cd "$OUT/unpacked" && unzip -q -o ../base.apk)
cp "$OUT/unpacked/AndroidManifest.xml" "$OUT/module/manifest/"
cp -r "$OUT/unpacked/res" "$OUT/module/res"
cp "$OUT/unpacked/resources.pb" "$OUT/module/" 2>/dev/null || true
(cd "$OUT/module" && zip -qr ../base.zip .)

java -jar "$BUNDLETOOL_JAR" build-bundle \
  --modules="$OUT/base.zip" \
  --output="$OUT/Vape-Pro-unsigned.aab"

# Firma con jarsigner (formato AAB): chiave solo da ambiente, mai nel repo.
cp "$OUT/Vape-Pro-unsigned.aab" "$OUT/Vape-Pro.aab"
jarsigner -keystore "$RELEASE_KEYSTORE" \
  -storepass "$RELEASE_STORE_PASS" -keypass "$RELEASE_KEY_PASS" \
  -sigalg SHA256withRSA -digestalg SHA-256 \
  "$OUT/Vape-Pro.aab" "$RELEASE_KEY_ALIAS"

echo "AAB pronto: $OUT/Vape-Pro.aab (v$VERSION_NAME, code $VERSION_CODE)"
ls -lh "$OUT/Vape-Pro.aab"
sha256sum "$OUT/Vape-Pro.aab"
