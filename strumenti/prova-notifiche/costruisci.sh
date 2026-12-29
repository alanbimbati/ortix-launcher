#!/bin/bash
# App finte che mandano notifiche di prova: strumenti/prova-notifiche/costruisci.sh cartella-di-uscita [id:Nome[:categoria] ...]
# Ne esce un APK per ogni voce, firmato con una chiave usa e getta. Senza voci: le cinque del filtro delle notifiche.
# La categoria è quella di android:appCategory (game, social, news...): serve a provare le cartelle consigliate, es.
#   costruisci.sh uscita "note:Ortix Note" "carte:Carte Finte:game" "dadi:Dadi Finti:game"
set -e
qui="$(cd "$(dirname "$0")" && pwd)"; fuori="${1:?cartella di uscita}"; shift; mkdir -p "$fuori"; fuori="$(cd "$fuori" && pwd)"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"; BT="$SDK/build-tools/36.0.0"; PIATTAFORMA="$SDK/platforms/android-36/android.jar"
export JAVA_HOME="${JAVA_HOME:-$HOME/Android/jdk-21}"; PATH="$JAVA_HOME/bin:$PATH"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
# chiave e parola nascono qui, a caso, e restano nella cartella di uscita: mai nel repository
chiave="$fuori/prova.jks"; parola="$fuori/prova.parola"
[ -f "$chiave" ] && [ -f "$parola" ] || { rm -f "$chiave"; head -c 18 /dev/urandom | base64 > "$parola"; chmod 600 "$parola"
  keytool -genkeypair -keystore "$chiave" -storepass:file "$parola" -keypass:file "$parola" -alias prova \
    -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Prova" >/dev/null 2>&1; }
mkdir -p "$t/classi" "$t/dex"
javac -source 17 -target 17 -nowarn -cp "$PIATTAFORMA" -d "$t/classi" "$qui/src/prova/Manda.java" 2>/dev/null
"$BT/d8" --min-api 26 --lib "$PIATTAFORMA" --output "$t/dex" "$t"/classi/prova/*.class
[ $# -gt 0 ] || set -- "gioco:Gioco Finto" "negozio:Negozio Finto" "chat:Chat Finta" "banca:Banca Finta" "telefono:Telefono Finto"
for voce in "$@"; do
  IFS=: read -r id nome categoria <<< "$voce"
  dichiara=""; [ -n "$categoria" ] && dichiara="android:appCategory=\"$categoria\""
  cat > "$t/AndroidManifest.xml" <<M
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="it.ortix.prova.$id" android:versionCode="1" android:versionName="1">
  <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>
  <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
  <application android:label="$nome" $dichiara android:icon="@android:drawable/sym_def_app_icon">
    <activity android:name="prova.Manda" android:exported="true" android:theme="@android:style/Theme.NoDisplay" android:excludeFromRecents="true">
      <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
    </activity>
  </application>
</manifest>
M
  "$BT/aapt2" link -o "$t/$id.apk" --manifest "$t/AndroidManifest.xml" -I "$PIATTAFORMA"
  (cd "$t/dex" && zip -q -j "$t/$id.apk" classes.dex)
  "$BT/zipalign" -f 4 "$t/$id.apk" "$fuori/prova-$id.apk"
  "$BT/apksigner" sign --ks "$chiave" --ks-pass "file:$parola" "$fuori/prova-$id.apk"
  rm -f "$fuori/prova-$id.apk.idsig"
done
ls "$fuori"
