#!/bin/sh
# Prepara lo que se publica con cada versión. Uso, desde la carpeta cartucho, después de «gradle assembleRelease»:
#   sh herramientas/publicar.sh app-release.apk novedades.txt carpeta_de_salida
# novedades.txt lleva una novedad por línea, empezando por «- ». Después:
#   gh release create v<nombre> carpeta/Inmedroid-<nombre>.apk carpeta/version.txt --notes-file novedades.txt
set -e
code="$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)"; name="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
mkdir -p "$3"; cp "$1" "$3/Inmedroid-$name.apk"
{ echo "codigo=$code"; echo "nombre=$name"; echo "archivo=Inmedroid-$name.apk"; echo "sha256=$(sha256sum "$3/Inmedroid-$name.apk" | cut -c1-64)"; grep '^- ' "$2"; } > "$3/version.txt"
cat "$3/version.txt"
