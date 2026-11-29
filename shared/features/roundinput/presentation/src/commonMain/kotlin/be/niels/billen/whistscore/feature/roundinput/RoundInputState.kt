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
import be.niels.billen.whistscore.feature.core.WinCondition
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf

@Immutable
data class RoundInputState(
    val roundType: RoundType? = null,
    val players: PersistentSet<PlayerId> = persistentSetOf(),
    val bidAchieved: Boolean? = null,
    val slams: Int? = null,
    // Editing restarts the flow at the round type selection even though the round's
    // data is pre-filled; drives where the screen and back stack are seeded.
    private val restartFromRoundType: Boolean = false,
) {
    val round: Round? by lazy {
        if (roundType == null) return@lazy null
        if (roundType == RoundType.Pass) return@lazy PassRound
        if (players.isEmpty()) return@lazy null

        return@lazy when (roundType) {
            RoundType.Regular -> {
                if (slams == null) null else Regular(players, slams)
            }

            RoundType.Treble -> {
                if (slams == null) null else Treble(players, slams)
            }

            RoundType.Abandonce -> {
                if (bidAchieved == null) null else Abandonce(players.first(), bidAchieved)
            }

            RoundType.AbandonceInTrump -> {
                if (bidAchieved == null) null else AbandonceInTrump(players.first(), bidAchieved)
            }

            RoundType.Misere -> {
                if (bidAchieved == null) null else Misere(players.first(), bidAchieved)
            }

            RoundType.OpenMisere -> {
                if (bidAchieved == null) null else OpenMisere(players.first(), bidAchieved)
            }

            RoundType.SoloSlim -> {
                if (bidAchieved == null) null else SoloSlim(players.first(), bidAchieved)
            }
        }
    }

    // The screen the flow is waiting on: each incomplete input blocks on its own screen,
    // and a complete round lands on the summary.
    val screen: RoundInputScreen
        get() =
            when {
                // A fresh add or an edit both start at the round type selection.
                roundType == null || restartFromRoundType -> {
                    RoundInputScreen.SELECT_ROUND_TYPE
                }

                roundType == RoundType.Pass -> {
                    RoundInputScreen.SUMMARY
                }

                players.isEmpty() -> {
                    RoundInputScreen.SELECT_PLAYERS
                }

                else -> {
                    when (roundType.winCondition) {
                        WinCondition.SLAMS -> {
                            if (slams == null) RoundInputScreen.SELECT_SLAMS else RoundInputScreen.SUMMARY
                        }

                        WinCondition.BID_ACHIEVED -> {
                            if (bidAchieved == null) RoundInputScreen.SELECT_BID_ACHIEVED else RoundInputScreen.SUMMARY
                        }

                        WinCondition.NONE -> {
                            RoundInputScreen.SUMMARY
                        }
                    }
                }
            }

    // The screens the flow has already passed through. Used to seed the edit flow's
    // back stack so backing out of a pre-filled round lands on a real previous screen.
    val screenHistory: List<RoundInputScreen>
        get() =
            when {
                // A fresh add or an edit both start at the round type selection.
                roundType == null || restartFromRoundType -> {
                    listOf(RoundInputScreen.SELECT_ROUND_TYPE)
                }

                roundType == RoundType.Pass -> {
                    listOf(RoundInputScreen.SELECT_ROUND_TYPE, RoundInputScreen.SUMMARY)
                }

                else -> {
                    val path =
                        mutableListOf<RoundInputScreen>(
                            RoundInputScreen.SELECT_ROUND_TYPE,
                            RoundInputScreen.SELECT_PLAYERS,
                        )
                    when (roundType.winCondition) {
                        WinCondition.SLAMS -> {
                            path += RoundInputScreen.SELECT_SLAMS
                        }

                        WinCondition.BID_ACHIEVED -> {
                            path += RoundInputScreen.SELECT_BID_ACHIEVED
                        }

                        WinCondition.NONE -> {}
                    }
                    path += RoundInputScreen.SUMMARY
                    // Seed the back stack to the screen the flow is waiting on, so
                    // "Back" from any point lands on the screen truly behind it.
                    path.take(path.indexOf(screen) + 1)
                }
            }

    companion object {
        // Editing restarts the flow from the round type selection, but keeps the
        // existing round's data so the user can adjust it from the top.
        fun from(round: Round?): RoundInputState =
            when (round) {
                null -> {
                    RoundInputState()
                }

                is Round.PassRound -> {
                    RoundInputState(roundType = RoundType.Pass)
                }

                is Round.Regular -> {
                    RoundInputState(
                        roundType = RoundType.Regular,
                        players = round.playerIds,
                        slams = round.slams,
                    )
                }

                is Round.Treble -> {
                    RoundInputState(
                        roundType = RoundType.Treble,
                        players = round.playerIds,
                        slams = round.slams,
                    )
                }

                is Round.AbandonceInTrump -> {
                    RoundInputState(
                        roundType = RoundType.AbandonceInTrump,
                        players = persistentSetOf(round.playerId),
                        bidAchieved = round.playerWon,
                    )
                }

                is Round.Abandonce -> {
                    RoundInputState(
                        roundType = RoundType.Abandonce,
                        players = persistentSetOf(round.playerId),
                        bidAchieved = round.playerWon,
                    )
                }

                is Round.Misere -> {
                    RoundInputState(
                        roundType = RoundType.Misere,
                        players = persistentSetOf(round.playerId),
                        bidAchieved = round.playerWon,
                    )
                }

                is Round.OpenMisere -> {
                    RoundInputState(
                        roundType = RoundType.OpenMisere,
                        players = persistentSetOf(round.playerId),
                        bidAchieved = round.playerWon,
                    )
                }

                is Round.SoloSlim -> {
                    RoundInputState(
                        roundType = RoundType.SoloSlim,
                        players = persistentSetOf(round.playerId),
                        bidAchieved = round.playerWon,
                    )
                }
            }.copy(restartFromRoundType = true)
    }
}
