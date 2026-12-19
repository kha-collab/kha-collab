#!/bin/bash
set -eu
cd "$(dirname "$0")"
J=${JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
B=${TOOLS:-$ANDROID_HOME/build-tools/35.0.0}
D=$(mktemp -d)
trap 'rm -rf "$D"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -classpath "$J" -d "$D" MainActivity.java Stats.java Model.java Pulse.java
"$B/d8" --min-api 24 --lib "$J" --output "$D" "$D"/io/github/khacollab/stairs/*.class
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml -A www -o "$D/app.apk"
(cd "$D" && zip -q app.apk classes.dex)
"$B/zipalign" -f 4 "$D/app.apk" "$D/aligned.apk"
export PASS=$(openssl rand -hex 16)
keytool -genkeypair -keystore "$D/test.p12" -alias pilot -storepass:env PASS -keyalg RSA -validity 3600 -dname "CN=Stair Replay Test"
"$B/apksigner" sign --ks "$D/test.p12" --ks-pass env:PASS --out StairPulse.apk "$D/aligned.apk"
"$B/apksigner" verify --verbose StairPulse.apk
