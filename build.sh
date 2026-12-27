#!/usr/bin/env bash
# Compila Vape Pro senza Gradle: javac + d8 + aapt2 + zipalign + apksigner.
# Permessi: solo notifiche maturazione + avvio. Niente rete/pubblicità/cloud.
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${TOOLS:-$PWD/../.tools}"
export JAVA_HOME="${JAVA_HOME:-$TOOLS/jdk-17.0.21.1+2}"
ANDROID_SDK="${ANDROID_SDK:-$TOOLS/android-sdk}"
BT="$ANDROID_SDK/build-tools/android-14"
[ -d "$BT" ] || BT="$ANDROID_SDK/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_SDK/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

python3 tools/make_icon.py
OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 14 --version-name 1.4.1 "$OUT/res.zip"
find src -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Vape Pro,C=IT"
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/Vape-Pro-v1.4.1.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/Vape-Pro-v1.4.1.apk"
"$BT/aapt2" dump badging "$OUT/Vape-Pro-v1.4.1.apk"
mkdir -p ~/workspace/your_files
cp "$OUT/Vape-Pro-v1.4.1.apk" ~/workspace/your_files/Vape-Pro-v1.4.1.apk
ls -lh ~/workspace/your_files/Vape-Pro-v1.4.1.apk
sha256sum ~/workspace/your_files/Vape-Pro-v1.4.1.apk
