buildscript { dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21") } }
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
// La carpeta del proyecto puede tener una ruta muy larga para Windows: se compila fuera de ella.
val out = File(System.getProperty("user.home"), "Android/build/cartucho")
allprojects { layout.buildDirectory.set(File(out, if (path == ":") "root" else name)) }
