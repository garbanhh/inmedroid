import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "app.cartucho"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "app.cartucho"
        minSdk = 26
        targetSdk = 36
        versionCode = 24
        versionName = "0.24"
    }
    // Todas las versiones llevan la misma firma: sin ella, Android no deja poner una encima de otra. Ni la firma ni su contraseña están en el código publicado.
    val safe = File(System.getProperty("user.home"), "Android/firma-cartucho")
    val secret = Properties().apply { File(safe, "firma.properties").takeIf { it.exists() }?.reader()?.use(::load) }
    if (secret.getProperty("clave") != null) signingConfigs.create("cartucho") { storeFile = File(safe, "cartucho.keystore"); storePassword = secret.getProperty("clave"); keyAlias = secret.getProperty("alias"); keyPassword = storePassword }
    buildTypes {
        // La de pruebas lleva la misma, para poder ponerla encima de la publicada.
        debug { signingConfigs.findByName("cartucho")?.let { signingConfig = it } }
        release {
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("cartucho")
            // Los procesadores de las consolas portátiles, y x86_64 para probarla en un PC.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        }
    }
    ndkVersion = "29.0.14206865"
    externalNativeBuild { ndkBuild { path = file("src/main/cpp/Android.mk"); buildStagingDirectory = file(System.getProperty("user.home") + "/Android/build/cartucho/nativo") } }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("com.github.Swordfish90:LibretroDroid:0.13.2")
    // Para abrir juegos comprimidos en .7z
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.tukaani:xz:1.10")
    // Para abrir juegos comprimidos en .rar
    implementation("me.zhanghai.android.libarchive:library:1.1.7")
    // Dibuja el código QR para entrar en Telegram
    implementation("com.google.zxing:core:3.5.3")
    testImplementation("junit:junit:4.13.2")
}
