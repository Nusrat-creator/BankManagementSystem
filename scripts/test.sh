#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
BUILD="$ROOT/.test-build"
MAIN_OUT="$BUILD/main"
TEST_OUT="$BUILD/test"
rm -rf "$BUILD"
mkdir -p "$MAIN_OUT" "$TEST_OUT"
find "$ROOT/src" -name '*.java' -print > "$BUILD/main-sources.txt"
javac --release 21 --add-modules jdk.httpserver -d "$MAIN_OUT" @"$BUILD/main-sources.txt"
cp -R "$ROOT/resources/." "$MAIN_OUT/"
find "$ROOT/test" -name '*.java' -print > "$BUILD/test-sources.txt"
javac --release 21 --add-modules jdk.httpserver -cp "$MAIN_OUT" -d "$TEST_OUT" @"$BUILD/test-sources.txt"
java --add-modules jdk.httpserver -ea -cp "$MAIN_OUT:$TEST_OUT" com.bankapp.AllTests
rm -rf "$BUILD"
