#!/bin/bash
# LingXuan (凌玄) v2.17.0 (Hapus Keamanan PIN: Sound Radar terbuka tanpa PIN, FeatureLock dihapus, FLAG_SECURE radar dihapus) - manual APK build (javac + d8 + aapt2, no Gradle)
# Pola terbukti dari ~/workspace/fps-unlock-120/build.sh + Shizuku API 13.1.5 AAR.
set -e
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/android-sdk}"
JAVA_HOME="${JAVA_HOME:-$HOME/jdk17}"
export PATH="$JAVA_HOME/bin:$PATH"

[ -x "$JAVA_HOME/bin/javac" ] || { echo "ERROR: no javac at $JAVA_HOME/bin/javac"; exit 1; }
[ -f "$SDK/platforms/android-34/android.jar" ] || { echo "ERROR: android-34 missing"; exit 1; }

# Pastikan AAR Shizuku 13.1.5 lengkap
mkdir -p libs
fetch_file() {
  local dst="$1" url="$2"
  if [ ! -f "$dst" ]; then
    echo "== download $dst =="
    curl -fSL -o "$dst" "$url"
  fi
}
fetch_file "libs/shizuku-api-13.1.5.aar"              "https://repo1.maven.org/maven2/dev/rikka/shizuku/api/13.1.5/api-13.1.5.aar"
fetch_file "libs/shizuku-aidl-13.1.5.aar"             "https://repo1.maven.org/maven2/dev/rikka/shizuku/aidl/13.1.5/aidl-13.1.5.aar"
fetch_file "libs/shizuku-shared-13.1.5.aar"           "https://repo1.maven.org/maven2/dev/rikka/shizuku/shared/13.1.5/shared-13.1.5.aar"
fetch_file "libs/shizuku-provider-13.1.5.aar"         "https://repo1.maven.org/maven2/dev/rikka/shizuku/provider/13.1.5/provider-13.1.5.aar"

OUT="build/manual-apk"
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/libs"

echo "== 0. extract classes.jar from Shizuku AARs =="
python3 - "$OUT/libs" <<'PYEOF'
import os, sys, zipfile
dst_jar = sys.argv[1]
aars = [
    ("shizuku-api", "libs/shizuku-api-13.1.5.aar"),
    ("shizuku-aidl", "libs/shizuku-aidl-13.1.5.aar"),
    ("shizuku-shared", "libs/shizuku-shared-13.1.5.aar"),
    ("shizuku-provider", "libs/shizuku-provider-13.1.5.aar"),
]
for name, aar in aars:
    out_jar = os.path.join(dst_jar, f"{name}.jar")
    with zipfile.ZipFile(aar, "r") as z:
        with z.open("classes.jar") as src, open(out_jar, "wb") as f:
            f.write(src.read())
        print("extracted", out_jar)
PYEOF

LIB_CP="$OUT/libs/shizuku-api.jar:$OUT/libs/shizuku-aidl.jar:$OUT/libs/shizuku-shared.jar:$OUT/libs/shizuku-provider.jar"

echo "== 1. javac =="
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 17 -target 17 -nowarn \
  -classpath "$SDK/platforms/android-34/android.jar:$LIB_CP" \
  -d "$OUT/classes" \
  app/src/main/java/com/tiiezhu/gamebooster/*.java

echo "== 2. d8 =="
"$SDK/build-tools/34.0.0/d8" --release --min-api 24 --output "$OUT/dex" \
  --lib "$SDK/platforms/android-34/android.jar" \
  "$OUT/classes/com/tiiezhu/gamebooster/"*.class \
  "$OUT/libs/shizuku-api.jar" \
  "$OUT/libs/shizuku-aidl.jar" \
  "$OUT/libs/shizuku-shared.jar" \
  "$OUT/libs/shizuku-provider.jar"

echo "== 3a. aapt2 compile res =="
"$SDK/build-tools/34.0.0/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"

echo "== 3b. aapt2 link =="
"$SDK/build-tools/34.0.0/aapt2" link -o "$OUT/base.apk" \
  --manifest app/src/main/AndroidManifest.xml \
  -I "$SDK/platforms/android-34/android.jar" \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code 32 --version-name "2.17.0" \
  --auto-add-overlay \
  "$OUT/res.zip"

echo "== 4. add dex, align, sign =="
python3 - "$OUT/base.apk" "$OUT/dex/classes.dex" <<'PYEOF'
import sys, zipfile
apk, dex = sys.argv[1:3]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
    print("added classes.dex")
PYEOF

"$SDK/build-tools/34.0.0/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

KEYSTORE="game-booster-debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass gamebooster-debug \
    -keypass gamebooster-debug -alias gamebooster -keyalg RSA -keysize 2048 \
    -validity 3650 -dname "CN=GameBooster, OU=Tiiezhu, O=Tiiezhu, C=ID" >/dev/null 2>&1
fi

OUT_APK="game-booster-v2.17.apk"
"$SDK/build-tools/34.0.0/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:gamebooster-debug \
  --key-pass pass:gamebooster-debug --out "$OUT_APK" "$OUT/aligned.apk"

echo
"$SDK/build-tools/34.0.0/apksigner" verify --verbose "$OUT_APK"
"$SDK/build-tools/34.0.0/aapt2" dump badging "$OUT_APK" | head -n 25
ls -lh "$OUT_APK"
echo
echo "OK: $OUT_APK"
