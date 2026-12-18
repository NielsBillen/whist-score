package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.runtime.Immutable
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.Round.Abandonce
import be.niels.billen.whistscore.feature.core.Round.AbandonceInTrump
import be.niels.billen.whistscore.feature.core.Round.Misere
import be.niels.billen.whistscore.feature.core.Round.OpenMisere
import be.niels.billen.whistscore.feature.core.Round.PassRound
import be.niels.billen.whistscore.feature.core.Round.Regular
import be.niels.billen.whistscore.feature.core.Round.SoloSlim
import be.niels.billen.whistscore.feature.core.Round.Treble
import be.niels.billen.whistscore.feature.core.RoundType
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf

// The wizard's current position plus the inputs gathered so far. One variant per position,
// so an invalid combination of inputs is unrepresentable.
@Immutable
sealed interface RoundInputState {
    val screen: RoundInputScreen

    @Immutable
    data class SelectRoundType(
        val prefilled: Round? = null,
    ) : RoundInputState {
        override val screen = RoundInputScreen.SELECT_ROUND_TYPE
    }

    @Immutable
    data class SelectPlayers(
        val roundType: RoundType,
        val players: PersistentSet<PlayerId> = persistentSetOf(),
    ) : RoundInputState {
        override val screen = RoundInputScreen.SELECT_PLAYERS
    }

    @Immutable
    data class SelectSlams(
        val roundType: RoundType,
        val players: PersistentSet<PlayerId>,
        val slams: Int? = null,
    ) : RoundInputState {
        override val screen = RoundInputScreen.SELECT_SLAMS
    }

    @Immutable
    data class SelectBidAchieved(
        val roundType: RoundType,
        val players: PersistentSet<PlayerId>,
        val bidAchieved: Boolean? = null,
    ) : RoundInputState {
        override val screen = RoundInputScreen.SELECT_BID_ACHIEVED
    }

    @Immutable
    data class Summary(
        val round: Round,
    ) : RoundInputState {
        override val screen = RoundInputScreen.SUMMARY
    }

    companion object {
        // Add starts empty; edit restarts at the round type with the existing round pre-filled.
        fun from(round: Round?): RoundInputState = SelectRoundType(prefilled = round)
    }
}

// Builds the round once every input the type needs has been gathered.
internal fun assembleRound(
    roundType: RoundType,
    players: PersistentSet<PlayerId>,
    slams: Int?,
    bidAchieved: Boolean?,
): Round =
    when (roundType) {
        RoundType.Pass -> PassRound
        RoundType.Regular -> Regular(players, requireNotNull(slams))
        RoundType.Treble -> Treble(players, requireNotNull(slams))
        RoundType.Abandonce -> Abandonce(players.first(), requireNotNull(bidAchieved))
        RoundType.AbandonceInTrump -> AbandonceInTrump(players.first(), requireNotNull(bidAchieved))
        RoundType.Misere -> Misere(players.first(), requireNotNull(bidAchieved))
        RoundType.OpenMisere -> OpenMisere(players.first(), requireNotNull(bidAchieved))
        RoundType.SoloSlim -> SoloSlim(players.first(), requireNotNull(bidAchieved))
    }

// The round type a finished round was played as; the inverse of assembleRound.
internal fun typeOf(round: Round): RoundType =
    when (round) {
        is Round.PassRound -> RoundType.Pass
        is Round.Regular -> RoundType.Regular
        is Round.Treble -> RoundType.Treble
        is Round.Abandonce -> RoundType.Abandonce
        is Round.AbandonceInTrump -> RoundType.AbandonceInTrump
        is Round.Misere -> RoundType.Misere
        is Round.OpenMisere -> RoundType.OpenMisere
        is Round.SoloSlim -> RoundType.SoloSlim
    }

// The players a finished round involved, as the set the wizard carries.
internal fun playersOf(round: Round): PersistentSet<PlayerId> =
    when (round) {
        is Round.PassRound -> persistentSetOf()
        is Round.MultiPlayerRound -> round.playerIds
        is Round.SinglePlayerRound -> persistentSetOf(round.playerId)
    }
