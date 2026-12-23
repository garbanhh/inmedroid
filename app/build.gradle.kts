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
        versionCode = 12
        versionName = "0.12"
    }
    // Todas las versiones llevan la misma firma: sin ella, Android no deja poner una encima de otra. No está en el código publicado.
    val key = File(System.getProperty("user.home"), "Android/firma-cartucho/cartucho.keystore")
    if (key.exists()) signingConfigs.create("cartucho") { storeFile = key; storePassword = "android"; keyAlias = "androiddebugkey"; keyPassword = "android" }
    buildTypes {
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
