// A pluginokat itt csak "bejelentjük", a tényleges használat az app/build.gradle.kts-ben van.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
