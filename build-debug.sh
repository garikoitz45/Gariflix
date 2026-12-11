#!/bin/bash
set -e
cd "$(dirname "$0")"
chmod +x gradlew 2>/dev/null || true
echo ">>> Compilando APK Debug..."
./gradlew :app:assembleDebug --no-daemon
echo ""
echo ">>> APK generado:"
ls -lh app/build/outputs/apk/debug/*.apk 2>/dev/null || echo "No se encontró el APK. Revisa los logs."
