import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    id(libs.plugins.kotlinMultiplatform.get().pluginId)
    id(libs.plugins.composeMultiplatform.get().pluginId)
    id(libs.plugins.composeCompiler.get().pluginId)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.features.app.presentation)
            implementation(projects.shared.features.game.data)
            implementation(projects.shared.features.players.data)
            implementation(projects.shared.features.overview.presentation)
            implementation(projects.shared.features.roundinput.presentation)
            implementation(projects.shared.features.editplayers.presentation)
            implementation(projects.shared.features.players.presentation)
            implementation(projects.shared.features.rounds.presentation)

            implementation(libs.compose.ui)
            implementation(libs.koin)
            implementation(libs.koin.compose)
            implementation(libs.multiplatform.settings)
        }
    }
}
