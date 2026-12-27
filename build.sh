#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ANDROID_JAR="${ANDROID_JAR:-$PREFIX/share/java/android.jar}"
R8_JAR="${R8_JAR:-$HOME/r8/r8.jar}"

# ===== 固定签名配置（工程内 keystore，首次自动生成）=====
KEYSTORE="./keystore.jks"
KS_ALIAS="jian"
KS_PASS="jian123"
KS_DNAME="CN=Jian,OU=Jian,O=Jian,L=City,S=Province,C=CN"

MANIFEST="AndroidManifest.xml"
SRC="src"; RES="res"; OUT="build"
MIN_SDK=21; TARGET_SDK=34; APP="app"
PG_CONF="proguard-rules.pro"

rm -rf "$OUT" && mkdir -p "$OUT"/{gen,classes,dex}

VERSION_CODE=$(grep -oP 'android:versionCode="\K[0-9]+' "$MANIFEST" || echo 1)
VERSION_NAME=$(grep -oP 'android:versionName="\K[^"]+' "$MANIFEST" || echo "1.0")

echo "[1/7] aapt2 compile"
aapt2 compile --dir "$RES" -o "$OUT/res.zip"

echo "[2/7] aapt2 link"
aapt2 link -I "$ANDROID_JAR" --manifest "$MANIFEST" \
  --min-sdk-version $MIN_SDK --target-sdk-version $TARGET_SDK \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --java "$OUT/gen" -o "$OUT/unsigned.apk" "$OUT/res.zip"

echo "[3/7] javac"
javac -source 8 -target 8 -nowarn \
  -bootclasspath "$ANDROID_JAR" -classpath "$ANDROID_JAR" \
  -d "$OUT/classes" \
  $(find "$SRC" "$OUT/gen" -name '*.java')

echo "[4/7] r8 (release + shrink + optimize + obfuscate)"
if [ ! -f "$R8_JAR" ]; then
  echo "ERROR: r8.jar not found at $R8_JAR" >&2
  exit 1
fi

java -cp "$R8_JAR" com.android.tools.r8.R8 \
  --release \
  --min-api $MIN_SDK \
  --lib "$ANDROID_JAR" \
  --pg-conf "$PG_CONF" \
  --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

echo "[5/7] inject dex"
python3 - "$OUT/unsigned.apk" "$OUT/dex/classes.dex" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1], 'a') as z:
    z.write(sys.argv[2], 'classes.dex')
PY

echo "[6/7] zipalign"
zipalign -p -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[7/7] apksigner"
if [ ! -f "$KEYSTORE" ]; then
  echo "  keystore 不存在，首次生成固定签名密钥..."
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias "$KS_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "$KS_DNAME"
fi

apksigner sign --ks "$KEYSTORE" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --ks-key-alias "$KS_ALIAS" \
  --out "$OUT/$APP.apk" "$OUT/aligned.apk"

apksigner verify --print-certs "$OUT/$APP.apk"

echo "done: $OUT/$APP.apk"