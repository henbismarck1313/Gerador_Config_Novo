#!/usr/bin/env bash
set -euo pipefail

if [ ! -f "./gradlew" ]; then
  if command -v gradle >/dev/null 2>&1; then
    gradle wrapper --gradle-version 8.10.2
  else
    echo "Erro: instale o Gradle 8.10+ ou abra o projeto no Android Studio."
    exit 1
  fi
fi

chmod +x ./gradlew
./gradlew assembleDebug
echo "APK gerado em: app/build/outputs/apk/debug/app-debug.apk"
