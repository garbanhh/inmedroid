#!/bin/sh
# Prepara lo que se publica con cada versión. Uso, desde la carpeta cartucho, después de «gradle assembleRelease»:
#   sh herramientas/publicar.sh app-release.apk novedades.txt carpeta_de_salida
# novedades.txt lleva una novedad por línea, empezando por «- ». Después:
#   gh release create v<nombre> carpeta/Inmedroid-<nombre>.apk carpeta/Inmedroid-<nombre>.dm carpeta/version.txt --notes-file novedades.txt
# El .dm es la lista de lo que Android deja preparado al instalar (ver docs/tecnica/Rendimiento.md). Sale de la misma compilación que el apk y solo vale para él.
set -e
# La firma con la que se han publicado todas. Con otra, Android no dejaría actualizar a nadie.
CERT=edcce84d2780151813943cecb614f9c170354cf79a4d00376b4eaeca073e51ef
code="$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)"; name="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
# Antes de preparar nada se mira el propio apk: podría ser el de otra versión, el de pruebas o llevar otra firma.
tools="$(ls -d "${ANDROID_HOME:-$HOME/Android/Sdk}"/build-tools/* | sort -V | tail -1)"; stop() { echo "NO SE PUBLICA: $1" >&2; exit 1; }
sign="$tools/apksigner"; [ -f "$sign" ] || sign="$sign.bat"; what="$("$tools/aapt2" dump badging "$1")" || stop "no se puede leer $1"
echo "$what" | grep -q "^package: name='app.cartucho' versionCode='$code' versionName='$name' " || stop "el apk no es el de la $name ($code): $(echo "$what" | head -1 | cut -c1-90)"
echo "$what" | grep -q "^application-debuggable" && stop "es la versión de pruebas"
"$sign" verify --print-certs "$1" 2> /dev/null | grep -qi "SHA-256 digest: $CERT" || stop "no lleva la firma de siempre"
if command -v gh > /dev/null && gh release view "v$name" > /dev/null 2>&1; then stop "la $name ya está publicada: sube versionCode y versionName"; fi
echo "Es la $name ($code), con la firma de siempre."
mkdir -p "$3"; cp "$1" "$3/Inmedroid-$name.apk"
meta="$(dirname "$1")/output-metadata.json"; dm="$(sed -n '/"minApi": 31/,/\.dm"/s/.*"\(.*\.dm\)".*/\1/p' "$meta" | head -1)"
[ -n "$dm" ] || { echo "Falta la lista .dm junto al apk"; exit 1; }
cp "$(dirname "$1")/$dm" "$3/Inmedroid-$name.dm"
{ echo "codigo=$code"; echo "nombre=$name"; echo "archivo=Inmedroid-$name.apk"; echo "sha256=$(sha256sum "$3/Inmedroid-$name.apk" | cut -c1-64)"; echo "lista=Inmedroid-$name.dm"; echo "lista_sha256=$(sha256sum "$3/Inmedroid-$name.dm" | cut -c1-64)"; grep '^- ' "$2"; } > "$3/version.txt"
cat "$3/version.txt"
