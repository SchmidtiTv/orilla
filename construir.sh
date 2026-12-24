#!/usr/bin/env bash
# Compila y firma build/orilla.apk sin Gradle.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"; BT="$SDK/build-tools/36.1.0"; JAR="$SDK/platforms/android-35/android.jar"
rm -rf build; mkdir -p build/{pc,gen,clases,dex}
javac -d build/pc src/dev/nonit0/orilla/{Escena,Paraje,Cuadro,Dibujo,Astro,Idioma}.java prueba/*.java
java -Djava.awt.headless=true -cp build/pc Dibujos res/drawable
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 35 --java build/gen build/res.zip
javac -nowarn --release 11 -cp "$JAR" -d build/clases $(find src build/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$JAR" --output build/dex $(find build/clases -name '*.class')
(cd build/dex && zip -q ../base.apk classes.dex)
"$BT/zipalign" -f 4 build/base.apk build/alineado.apk
# La clave se crea una vez y no va al repo. Sin ella no se puede actualizar la app ya instalada.
[ -f clave.pass ] || (umask 077; openssl rand -hex 16 > clave.pass)
[ -f clave.jks ] || keytool -genkeypair -keystore clave.jks -storepass:file clave.pass -alias orilla -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Orilla" 2>/dev/null
"$BT/apksigner" sign --ks clave.jks --ks-pass file:clave.pass --out build/orilla.apk build/alineado.apk
ls -l build/orilla.apk
