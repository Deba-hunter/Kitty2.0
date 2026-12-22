#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/tests
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -Xlint:-options -d build/tests app/src/main/java/in/kitty/voice/{Languages,Commands,Actions,Recall,Draft,ChatLog}.java tests/Check.java
java -cp build/tests in.kitty.voice.Check
if [ -f build/deps/json.jar ]; then
    java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp build/tests:build/deps/json.jar -d build/tests app/src/main/java/in/kitty/voice/{Brain,Gemini}.java tests/ApiCheck.java
    java -cp build/tests:build/deps/json.jar in.kitty.voice.ApiCheck
fi
