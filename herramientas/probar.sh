#!/usr/bin/env bash
# Pruebas en el PC: valida traduccion/it.json y la lógica del diccionario.
# Necesita haber compilado antes (./compilar.sh) y un JDK (JAVA_HOME).
set -euo pipefail
cd "$(dirname "$0")/.."

python3 herramientas/empaquetar.py traduccion/it.json

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
ANDROID_JAR="$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)/android.jar"
J="${JAVA_HOME:+$JAVA_HOME/bin/}"
mkdir -p build/test
"${J}javac" -nowarn -Xlint:-options -encoding UTF-8 --release 8 \
    -cp "build/classes:$ANDROID_JAR" -d build/test \
    plugin/src/test/java/it/atakit/plugin/DiccionarioTest.java
"${J}java" -cp "build/test:build/classes:$ANDROID_JAR" it.atakit.plugin.DiccionarioTest
