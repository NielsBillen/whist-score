import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("kmp")
    alias(libs.plugins.androidMultiplatformLibrary)
}


kotlin {
    android {
        // CMP 1.13.0 needs API 37.1; android-37.1 is installed in the SDK.
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = 1
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }
}
