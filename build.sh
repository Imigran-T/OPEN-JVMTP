#!/usr/bin/env bash
set -euo pipefail
KIT="$(cd "$(dirname "$0")" && pwd)"

JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"
JAR="${JAR:-jar}"

echo "== clean =="
rm -rf "$KIT/build"
mkdir -p "$KIT/build/classes" "$KIT/build/stage"

echo "== compile =="
find "$KIT/src" -name '*.java' -type f > "$KIT/build/sources.txt"
CP="$(find "$KIT/lib" -name '*.jar' -type f | paste -sd: -)"
"$JAVAC" -encoding UTF-8 -cp "$CP" -d "$KIT/build/classes" @"$KIT/build/sources.txt"

echo "== stage =="
cp -R "$KIT/build/classes/." "$KIT/build/stage/"
cp "$KIT/LICENSE" "$KIT/build/stage/"
cp -R "$KIT/src" "$KIT/build/stage/java-source"

echo "== package =="
rm -f "$KIT/jvmtp-pure-java.jar"
"$JAR" --create --file "$KIT/jvmtp-pure-java.jar" \
  --main-class me.jumanji144.jvmtp.PublicMain -C "$KIT/build/stage" .

echo "== verify =="
OUT="$("$JAVA" -jar "$KIT/jvmtp-pure-java.jar" --whoami)"
[ "$OUT" = "idk vro" ] || { echo "CLI verification failed: $OUT" >&2; exit 1; }

echo "OK  $KIT/jvmtp-pure-java.jar"
shasum -a 256 "$KIT/jvmtp-pure-java.jar" 2>/dev/null || sha256sum "$KIT/jvmtp-pure-java.jar"
