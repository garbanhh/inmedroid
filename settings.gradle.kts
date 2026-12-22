pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories {
    google(); mavenCentral()
    // Solo para LibretroDroid, la pieza que ejecuta los núcleos.
    exclusiveContent { forRepository { maven("https://jitpack.io") }; filter { includeGroup("com.github.Swordfish90") } }
} }
rootProject.name = "cartucho"
include(":app")
