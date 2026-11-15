package be.niels.billen.whistscore.feature.roundinput

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.RoundType

sealed interface RoundInputAction {
    data class SetRoundType(
        val roundType: RoundType,
    ) : RoundInputAction

    data class SetPlayerSelected(
        val playerId: PlayerId,
        val selected: Boolean,
    ) : RoundInputAction

    data class SetSlams(
        val slams: Int,
    ) : RoundInputAction {
        init {
            require(slams in 0..13) { "the number of slams must be between [0..13]" }
        }
    }

    data class SetBidAchieved(
        val bidAchieved: Boolean,
    ) : RoundInputAction

    data object PreviousScreen : RoundInputAction

    data object ConfirmPlayers : RoundInputAction
}
