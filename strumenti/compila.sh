#!/bin/bash
# Prove e APK firmato: strumenti/compila.sh [compiti di Gradle]. La chiave sta fuori dal repository.
cd "$(dirname "$0")/.."
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.cache/ortix-launcher/gradle}"
export JAVA_HOME="${JAVA_HOME:-$HOME/Android/jdk-21}" ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
f="$HOME/.config/ortix-launcher/firma.env"; [ -f "$f" ] && . "$f"
[ $# = 0 ] && set -- :app:testDebugUnitTest :app:assembleRelease
exec strumenti/pesante.sh ./gradlew --max-workers=4 "$@"
