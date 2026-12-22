#!/bin/sh
# Renueva las listas de carátulas que van dentro de la app. Uso, desde la carpeta cartucho: sh herramientas/listas.sh carpeta_temporal
# Después hay que cambiar la fecha LISTED de Covers.kt.
out="$(pwd)/app/src/main/assets/listas"; tmp="$1"; mkdir -p "$tmp"
for f in "$out"/*.titulos.txt; do
  s="$(basename "$f" .titulos.txt)"; d="$tmp/$s"
  [ -d "$d" ] || git clone -q --depth 1 --filter=blob:none --no-checkout "https://github.com/libretro-thumbnails/$s.git" "$d" || continue
  for k in Boxarts Titles; do
    n="$s"; [ $k = Titles ] && n="$s.titulos"
    git -C "$d" -c core.quotepath=off ls-tree HEAD "Named_$k/" --name-only | sed -n 's#^Named_[A-Za-z]*/\(.*\)\.png$#\1#p' > "$out/$n.txt"
  done
done
