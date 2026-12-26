#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Builds PayCal with only the Android SDK command-line tools (aapt2, javac, d8, zipalign).
# No Gradle. JDK 17 + Android SDK 35 build-tools 35.0.0.
# v0.1.1: bundles Tesseract4Android 4.9.0 (libs/tesseract4android/classes.jar + JNI .so) and the
#         tessdata_fast kor/eng models (assets/tessdata/) for on-device OCR.
# Output: paycal-unsigned.apk
set -euo pipefail

cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/workspace/.cache/toolchain/sdk}}"
tools="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
t4a_classes="libs/tesseract4android/classes.jar"
JAVAC="${JAVAC:-javac}"
if ! command -v "$JAVAC" >/dev/null 2>&1 && [ -x /workspace/.cache/toolchain/jdk/bin/javac ]; then
  JAVAC=/workspace/.cache/toolchain/jdk/bin/javac
fi
# aapt2/d8 are shell wrappers that call `java`; put the cached JDK on PATH when needed.
if ! command -v java >/dev/null 2>&1 && [ -d /workspace/.cache/toolchain/jdk/bin ]; then
  export JAVA_HOME=/workspace/.cache/toolchain/jdk
  export PATH="$JAVA_HOME/bin:$PATH"
fi
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/dex" "$work/gen"

# 1) Resources + manifest + bundled assets (assets/tessdata/{kor,eng}.traineddata), generates R.java.
"$tools/aapt2" compile --dir res -o "$work/res.zip"
"$tools/aapt2" link -I "$jar" --java "$work/gen" --manifest AndroidManifest.xml -A assets -o "$work/base.apk" "$work/res.zip"

# 2) Compile Java sources + R.java against android.jar and the Tesseract4Android wrapper classes.
find src -name '*.java' > "$work/sources.txt"
find "$work/gen" -name '*.java' >> "$work/sources.txt"
"$JAVAC" -encoding UTF-8 --release 8 -nowarn -cp "$jar:$t4a_classes" -d "$work/classes" @"$work/sources.txt"

# 3) D8 → classes.dex (app classes + Tesseract4Android wrapper classes from classes.jar).
"$tools/d8" --min-api 28 --lib "$jar" --output "$work/dex" $(find "$work/classes" -name '*.class') "$t4a_classes"

# 4) Put classes.dex and the ARM JNI libraries (lib/<abi>/*.so) into the APK and align.
python3 - "$work/base.apk" "$work/dex/classes.dex" <<'PY'
import os, sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
abis = ('arm64-v8a', 'armeabi-v7a')
nimble = ('libjpeg.so', 'libleptonica.so', 'libpngx.so', 'libtesseract.so')
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
    for abi in abis:
        for name in nimble:
            src = os.path.join('libs', 'tesseract4android', abi, name)
            if not os.path.isfile(src):
                raise SystemExit('missing native library: ' + src)
            z.write(src, 'lib/%s/%s' % (abi, name))
PY

"$tools/zipalign" -f 4 "$work/base.apk" paycal-unsigned.apk
"$tools/aapt" dump badging paycal-unsigned.apk | head -c 1400 || true
echo
ls -l paycal-unsigned.apk
