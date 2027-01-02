#!/bin/bash
# Control Launcher 3.x source build (M1 hybrid tree).
# Manual toolchain: aapt2 -> javac -> D8 -> zipalign.
# UNSIGNED / DEBUG ONLY in M2: output is NOT installable over 3.294/3.295
# (different/no signer). Release signing (3.152 signer) is an M3 step
# and is deliberately not wired here. No keystore is read by this script.
set -uo pipefail
# INSTALL-PARSE INVARIANT (3.342): post-processing must preserve entry compression;
# resources.arsc stays STORED (method 0) and aligned, signing is v2+v3 only (no v1 META-INF).
# Recompressing resources.arsc caused Android "app not installed" on 3.341.
cd "$(dirname "$0")"
source ./env.sh
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
R8JAR="$ANDROID_HOME/cmdline-tools/latest/lib/r8.jar"
VERSION_CODE=601
VERSION_NAME="3.396"
B="build/manual"
MODE="${1:-full}"
rm -rf "$B/classes" "$B/dex" "$B/gen" "$B/nativelibs"
mkdir -p "$B/flata" "$B/gen" "$B/classes" "$B/dex"
CP="$ANDROID_JAR:$(ls libs/*.jar | tr '\n' ':' | sed 's/:$//')"
echo "== aapt2 compile+link (manifest verbatim from 3.321, version $VERSION_NAME/$VERSION_CODE)"
"$BT/aapt2" compile --dir res -o "$B/flata/resources.flata" || exit 1
"$BT/aapt2" link -o "$B/control-unsigned.apk" -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --java "$B/gen" --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  -A assets "$B/flata/resources.flata" || exit 1
echo "== javac (census log: $B/javac.log)"
find src "$B/gen" -name "*.java" ! -path "src/app/control/launcher/R.java" > "$B/sources.txt"
wc -l < "$B/sources.txt"
javac -encoding UTF-8 --release 17 -proc:none -Xlint:none -Xmaxerrs 100000 \
  -cp "$CP" -d "$B/classes" @"$B/sources.txt" 2> "$B/javac.log"
JAVAC_RC=$?
grep -c ': error:' "$B/javac.log" || true
echo "javac exit=$JAVAC_RC errors above"
if [ "$MODE" = "census" ]; then exit $JAVAC_RC; fi
[ $JAVAC_RC -ne 0 ] && { echo "javac failed; see $B/javac.log"; exit $JAVAC_RC; }
echo "== D8"
(cd "$B/classes" && jar --create --file ../classes.jar .)
LIBARGS=""; for j in libs/*.jar; do LIBARGS="$LIBARGS $j"; done
"$JAVA_HOME/bin/java" -cp "$R8JAR" com.android.tools.r8.D8 \
  --min-api 26 --lib "$ANDROID_JAR" --output "$B/dex" "$B/classes.jar" $LIBARGS || exit 1
echo "== package + align (unsigned)"
(cd "$B/dex" && zip -q "../control-unsigned.apk" classes*.dex)
mkdir -p "$B/nativelibs/lib"
cp -r native-libs/arm64-v8a native-libs/armeabi-v7a "$B/nativelibs/lib/"
(cd "$B/nativelibs" && zip -9 -q "../control-unsigned.apk" -r lib)
"$BT/zipalign" -f -p 4 "$B/control-unsigned.apk" "$B/control-3.396-source-unsigned.apk" || exit 1
"$BT/aapt2" dump badging "$B/control-3.396-source-unsigned.apk" | head -3
ls -lh "$B/control-3.396-source-unsigned.apk"
echo "BUILD-OK unsigned (NOT installable over 3.294/3.295; release signing is post-M2, on Tim go)"
