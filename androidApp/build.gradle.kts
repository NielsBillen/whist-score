import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id(libs.plugins.androidApplication.get().pluginId)
    id(libs.plugins.composeMultiplatform.get().pluginId)
    id(libs.plugins.composeCompiler.get().pluginId)
}


kotlin {
    jvmToolchain(25)

    target {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    dependencies {
        implementation(projects.shared.features.app.presentation)
        implementation(projects.shared.features.game.data)
        implementation(projects.shared.features.players.data)
        implementation(projects.shared.features.overview.presentation)
        implementation(projects.shared.features.roundinput.presentation)
        implementation(projects.shared.features.editplayers.presentation)
        implementation(projects.shared.features.players.presentation)
        implementation(projects.shared.features.rounds.presentation)

        implementation(libs.androidx.activity)
        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.compose.ui)
        implementation(libs.androidx.compose.ui.tooling.preview)
        implementation(libs.compose.runtime)
        implementation(libs.koin)
        implementation(libs.multiplatform.settings)
        debugImplementation(libs.multiplatform.settings.android.debug)
    }
}

android {
    namespace = "be.niels.billen.whistscore"
    // CMP 1.13.0 needs API 37.1; android-37.1 is installed in the SDK.
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "be.niels.billen"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
