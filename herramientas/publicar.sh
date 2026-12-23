#!/bin/sh
# Prepara lo que se publica con cada versión. Uso, desde la carpeta cartucho, después de «gradle assembleRelease»:
#   sh herramientas/publicar.sh app-release.apk novedades.txt carpeta_de_salida
# novedades.txt lleva una novedad por línea, empezando por «- ». Después:
#   gh release create v<nombre> carpeta/Inmedroid-<nombre>.apk carpeta/Inmedroid-<nombre>.dm carpeta/version.txt --notes-file novedades.txt
# El .dm es la lista de lo que Android deja preparado al instalar (ver docs/tecnica/Rendimiento.md). Sale de la misma compilación que el apk y solo vale para él.
set -e
code="$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)"; name="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
mkdir -p "$3"; cp "$1" "$3/Inmedroid-$name.apk"
meta="$(dirname "$1")/output-metadata.json"; dm="$(sed -n '/"minApi": 31/,/\.dm"/s/.*"\(.*\.dm\)".*/\1/p' "$meta" | head -1)"
[ -n "$dm" ] || { echo "Falta la lista .dm junto al apk"; exit 1; }
cp "$(dirname "$1")/$dm" "$3/Inmedroid-$name.dm"
{ echo "codigo=$code"; echo "nombre=$name"; echo "archivo=Inmedroid-$name.apk"; echo "sha256=$(sha256sum "$3/Inmedroid-$name.apk" | cut -c1-64)"; echo "lista=Inmedroid-$name.dm"; echo "lista_sha256=$(sha256sum "$3/Inmedroid-$name.dm" | cut -c1-64)"; grep '^- ' "$2"; } > "$3/version.txt"
cat "$3/version.txt"
