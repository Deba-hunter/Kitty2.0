#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Need Android platform 35}"
export KITTY_TEST_CACHE="${KITTY_TEST_CACHE:-$PWD/build/robo}"
out="build/android-tests"
mkdir -p "$out/com/android/tools" "$out/out"
test -f build/Kitty.apk || bash build.sh
cat > "$out/com/android/tools/test_config.properties" <<EOF
android_merged_manifest=$PWD/app/src/main/AndroidManifest.xml
android_resource_apk=$PWD/build/Kitty.apk
android_custom_package=in.kitty.voice
android_merged_resources=$PWD/app/src/main/res
android_merged_assets=$PWD/app/src/main/assets
EOF
jars="$(python3 tools/robo.py)"
cp="$out:build/classes:build/deps/vosk.jar:build/deps/jna.jar:$jars"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options -encoding UTF-8 \
  -cp "$cp:$ANDROID_HOME/platforms/android-35/android.jar" -d "$out" tests/Smoke.java
java -Xmx1800m -Drobolectric.offline=true -Drobolectric.dependency.dir="$KITTY_TEST_CACHE" \
  -cp "$cp:$KITTY_TEST_CACHE/android-all-instrumented-15-robolectric-12650502-i7.jar" org.junit.runner.JUnitCore in.kitty.voice.Smoke
