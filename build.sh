#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Point ANDROID_HOME at an Android SDK with platform 35 and build-tools 35.0.0}"
BT="$ANDROID_HOME/build-tools/35.0.0"
SDK="$ANDROID_HOME/platforms/android-35/android.jar"
src="app/src/main"
mkdir -p build/deps
python3 tools/deps.py
rm -rf build/classes build/gen build/dex
mkdir -p build/classes build/gen build/dex
"$BT/aapt2" compile --dir "$src/res" -o build/res.zip
"$BT/aapt2" link -o build/base.apk --manifest "$src/AndroidManifest.xml" -I "$SDK" --java build/gen \
    --min-sdk-version 21 --target-sdk-version 35 -A "$src/assets" -A build/deps/assets build/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -Xlint:-options \
  -bootclasspath "$SDK:$BT/core-lambda-stubs.jar" -cp build/deps/jna.jar:build/deps/vosk.jar \
  -d build/classes $(find "$src/java" build/gen -name '*.java')
java -m jdk.jartool/sun.tools.jar.Main cf build/code.jar -C build/classes .
"$BT/d8" --min-api 21 --lib "$SDK" --output build/dex build/code.jar build/deps/jna.jar build/deps/vosk.jar
(cd build/dex && zip -q ../base.apk classes*.dex)
(cd build/deps && zip -qr ../base.apk lib/)
"$BT/zipalign" -P 16 -f 4 build/base.apk build/aligned.apk
umask 077
SIGN_DIR="${KITTY_SIGN_DIR:-.local}"
if [ -n "${KITTY_SIGN_DIR:-}" ]; then
  test -s "$SIGN_DIR/signing.p12" && test -s "$SIGN_DIR/password" || { echo "Missing signing files"; exit 1; }
fi
mkdir -p "$SIGN_DIR"
if [ ! -e "$SIGN_DIR/signing.p12" ]; then
  python3 -c 'import secrets;print(secrets.token_hex(24))' > "$SIGN_DIR/password"
  keytool -genkeypair -alias kitty -keystore "$SIGN_DIR/signing.p12" -dname "CN=Kitty Personal Build" -keyalg RSA -keysize 3072 -validity 10000 -storepass:file "$SIGN_DIR/password"
fi
"$BT/apksigner" sign --ks "$SIGN_DIR/signing.p12" --ks-pass file:"$SIGN_DIR/password" --out build/Kitty.apk build/aligned.apk
"$BT/apksigner" verify --verbose build/Kitty.apk
"$BT/aapt" dump badging build/Kitty.apk | grep -E 'package:|sdkVersion:|targetSdkVersion:|native-code:|launchable-activity:'
ls -lh build/Kitty.apk
