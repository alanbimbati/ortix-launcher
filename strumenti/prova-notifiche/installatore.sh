#!/bin/bash
# L'app finta che installa un APK con una sessione: strumenti/prova-notifiche/installatore.sh cartella-di-uscita
# Usa la chiave usa e getta di costruisci.sh (va lanciato prima). Uso sul telefono di prova:
#   adb install uscita/prova-installa.apk
#   adb shell "cat /data/local/tmp/x.apk | run-as it.ortix.prova.installa sh -c 'cat > files/x.apk'"
#   adb shell am start -n it.ortix.prova.installa/prova.Installa --es file x.apk --ei fonte 3
set -e
qui="$(cd "$(dirname "$0")" && pwd)"; fuori="$(cd "${1:?cartella di uscita}" && pwd)"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"; BT="$SDK/build-tools/36.0.0"; PIATTAFORMA="$SDK/platforms/android-36/android.jar"
export JAVA_HOME="${JAVA_HOME:-$HOME/Android/jdk-21}"; PATH="$JAVA_HOME/bin:$PATH"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT; mkdir -p "$t/classi" "$t/dex"
javac -source 17 -target 17 -nowarn -cp "$PIATTAFORMA" -d "$t/classi" "$qui/src/prova/Installa.java" 2>/dev/null
"$BT/d8" --min-api 33 --lib "$PIATTAFORMA" --output "$t/dex" "$t"/classi/prova/*.class
cat > "$t/AndroidManifest.xml" <<M
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="it.ortix.prova.installa" android:versionCode="1" android:versionName="1">
  <uses-sdk android:minSdkVersion="33" android:targetSdkVersion="35"/>
  <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>
  <application android:label="Installa Finto" android:debuggable="true" android:icon="@android:drawable/sym_def_app_icon">
    <activity android:name="prova.Installa" android:exported="true" android:launchMode="singleTop">
      <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
    </activity>
  </application>
</manifest>
M
"$BT/aapt2" link -o "$t/a.apk" --manifest "$t/AndroidManifest.xml" -I "$PIATTAFORMA"
(cd "$t/dex" && zip -q -j "$t/a.apk" classes.dex)
"$BT/zipalign" -f 4 "$t/a.apk" "$fuori/prova-installa.apk"
"$BT/apksigner" sign --ks "$fuori/prova.jks" --ks-pass "file:$fuori/prova.parola" "$fuori/prova-installa.apk"
rm -f "$fuori/prova-installa.apk.idsig"; ls -la "$fuori/prova-installa.apk"
