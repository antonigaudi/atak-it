#!/usr/bin/env bash
# Compila el plugin sin Gradle: aapt2 + javac + d8 + apksigner.
#
# Necesita el Android SDK (build-tools y una plataforma) y main.jar del SDK de ATAK-CIV.
#   ANDROID_HOME   ruta del Android SDK (por defecto ~/Android/Sdk)
#   ATAK_MAIN_JAR  ruta de main.jar del SDK de ATAK-CIV 4.6 (por defecto sdk/main.jar)
#   JAVA_HOME      JDK 11 o superior (hace falta javac)
#   KEYSTORE       almacén de claves para firmar (por defecto se crea uno de depuración)
#
# Resultado: build/atak-it.apk
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/$(ls "$SDK/build-tools" | sort -V | tail -1)"
ANDROID_JAR="$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)/android.jar"
MAIN_JAR="${ATAK_MAIN_JAR:-sdk/main.jar}"
KEYSTORE="${KEYSTORE:-sdk/depuracion.keystore}"
SRC=plugin/src/main
OUT=build

[ -f "$MAIN_JAR" ] || { echo "Falta main.jar del SDK de ATAK (ATAK_MAIN_JAR=$MAIN_JAR)"; exit 1; }
[ -f traduccion/it.json ] || { echo "Falta traduccion/it.json"; exit 1; }

rm -rf "$OUT" && mkdir -p "$OUT"/{gen,classes,assets,dex}

# El diccionario va en assets/ junto a plugin.xml.
cp "$SRC"/assets/* "$OUT/assets/"
python3 herramientas/empaquetar.py traduccion/it.json "$OUT/assets/it.json"

"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/sin-firmar.apk" -I "$ANDROID_JAR" \
    --manifest "$SRC/AndroidManifest.xml" -A "$OUT/assets" \
    --java "$OUT/gen" --min-sdk-version 21 --target-sdk-version 30 "$OUT/res.zip"

find "$SRC/java" "$OUT/gen" -name '*.java' > "$OUT/fuentes.txt"
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" -nowarn -Xlint:-options -encoding UTF-8 --release 8 \
    -cp "$ANDROID_JAR:$MAIN_JAR" -d "$OUT/classes" @"$OUT/fuentes.txt"

"$BT/d8" --min-api 21 --lib "$ANDROID_JAR" --classpath "$MAIN_JAR" \
    --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q -j ../sin-firmar.apk classes.dex)

if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias depuracion -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=ATAK it (debug)" >/dev/null 2>&1
fi
"$BT/zipalign" -f 4 "$OUT/sin-firmar.apk" "$OUT/alineado.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/atak-it.apk" "$OUT/alineado.apk" 2>/dev/null
echo "OK: $OUT/atak-it.apk"
