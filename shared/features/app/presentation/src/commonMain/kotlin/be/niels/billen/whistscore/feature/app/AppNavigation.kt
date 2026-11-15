package be.niels.billen.whistscore.feature.app

import androidx.navigation3.runtime.NavKey

sealed interface AppNavigation : NavKey {
    data object OverviewRoute : AppNavigation

    data class RoundInputRoute(
        val index: Int? = null,
    ) : AppNavigation

    data object EditPlayersRoute : AppNavigation
}
