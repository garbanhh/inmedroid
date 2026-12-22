# El código es público: los nombres se quedan como están, para entender los fallos.
-dontobfuscate
# Los llama la parte nativa por su nombre.
-keep class com.swordfish.libretrodroid.** { *; }
-keep class app.cartucho.Puente { *; }
# commons-compress nombra formatos opcionales que no usamos.
-dontwarn org.apache.commons.**
-dontwarn org.tukaani.xz.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.objectweb.asm.**
# TDLib: su parte nativa busca estas clases por su nombre.
-keep class org.drinkless.tdlib.** { *; }
