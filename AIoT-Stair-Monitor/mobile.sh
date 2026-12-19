#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
case "${1:-}" in android|ios) platform=$1;; *) echo "Run bash mobile.sh android or bash mobile.sh ios"; exit 2;; esac
if [[ ! -e package.json ]]; then
  echo '{"name":"stair-assistant","private":true,"version":"1.0.0"}' >package.json
fi
npm install @capacitor/core@7 @capacitor/cli@7 @capacitor/"$platform"@7 @capacitor-community/text-to-speech@6
echo '{"appId":"io.github.khacollab.stairs","appName":"Stair Assistant","webDir":"www"}' >capacitor.config.json
if [[ ! -d "$platform" ]]; then npx cap add "$platform"; fi
npx cap sync "$platform"
if [[ "$platform" == android ]]; then
  cd android
  ./gradlew assembleDebug
  echo "$PWD/app/build/outputs/apk/debug/app-debug.apk"
else
  npx cap open ios
fi
