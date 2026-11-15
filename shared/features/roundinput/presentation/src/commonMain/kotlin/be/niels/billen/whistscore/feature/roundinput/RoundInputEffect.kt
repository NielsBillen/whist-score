package be.niels.billen.whistscore.feature.roundinput

sealed interface RoundInputEffect {
    data class NextScreen(
        val screen: RoundInputScreen,
    ) : RoundInputEffect

    data object PreviousScreen : RoundInputEffect
}
