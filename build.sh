#!/bin/bash
set -eu
cd "$(dirname "$0")"
BT=${BUILD_TOOLS:-${ANDROID_HOME:-}/build-tools/35.0.0}
JAR=${ANDROID_JAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}
if [[ -z "${KEYSTORE:-}" ]]; then
  mkdir -p build
  if [[ ! -e build/debug.p12 ]]; then
    keytool -genkeypair -keystore build/debug.p12 -storetype PKCS12 -storepass android \
      -alias debug -dname "CN=Local debug" -keyalg RSA -keysize 2048 -validity 3650
  fi
  export KEYSTORE="$PWD/build/debug.p12" KS_PASS=android
  echo 'Using a local debug signature. Do not distribute this APK.'
fi
: "${KS_PASS:?Set keystore password}"
bash test.sh
# Compile into fresh directories so removed classes cannot leak into the APK.
stage=$(mktemp -d build/compile.XXXXXX)
mkdir -p "$stage"/{classes,dex,generated}
"$BT/aapt2" compile --dir app/res -o "$stage"/resources.zip
"$BT/aapt2" link -o "$stage"/raw.apk -I "$JAR" --manifest app/AndroidManifest.xml --java "$stage"/generated "$stage"/resources.zip
javac -Xlint:-options -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -cp "$BT/core-lambda-stubs.jar" -d "$stage"/classes app/src/cn/local/parcels/*.java "$stage"/generated/cn/local/parcels/R.java
jar cf "$stage"/code.jar -C "$stage"/classes .
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$JAR" --output "$stage"/dex "$stage"/code.jar
(cd "$stage"/dex; zip -q -j ../raw.apk classes.dex)
"$BT/zipalign" -f 4 "$stage"/raw.apk "$stage"/aligned.apk
export KS_PASS
java -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out build/ParcelNote.apk "$stage"/aligned.apk
java -jar "$BT/lib/apksigner.jar" verify --verbose build/ParcelNote.apk
"$BT/aapt2" dump permissions build/ParcelNote.apk
