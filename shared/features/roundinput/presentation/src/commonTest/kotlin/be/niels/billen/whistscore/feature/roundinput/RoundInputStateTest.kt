package be.niels.billen.whistscore.feature.roundinput

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.RoundType
import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

class RoundInputStateTest : FreeSpec() {
    private val twoPlayers = persistentSetOf(PlayerId.Player1, PlayerId.Player2)
    private val playerOne = persistentSetOf(PlayerId.Player1)
    private val regularPlayers =
        RoundInputState(
            roundType = RoundType.Regular,
            players = twoPlayers,
        )

    private val existingRounds =
        persistentListOf(
            Round.PassRound,
            Round.Regular(twoPlayers, slams = 8),
            Round.Treble(twoPlayers, slams = 8),
            Round.Abandonce(PlayerId.Player1, playerWon = true),
            Round.AbandonceInTrump(PlayerId.Player1, playerWon = true),
            Round.Misere(PlayerId.Player1, playerWon = true),
            Round.OpenMisere(PlayerId.Player1, playerWon = true),
            Round.SoloSlim(PlayerId.Player1, playerWon = true),
        )

    init {
        "an empty state builds no round" {
            val state = RoundInputState()

            state.round shouldBe null
        }

        "a pass round type builds the pass round regardless of the other input" {
            val state = RoundInputState(roundType = RoundType.Pass)

            state.round shouldBe Round.PassRound
        }

        "a round type without any selected player builds no round" {
            val state = RoundInputState(roundType = RoundType.Regular)

            state.round shouldBe null
        }

        "a regular round builds once its slam count is known" - {
            "with a slam count it builds the regular round" {
                val state = RoundInputState(roundType = RoundType.Regular, players = twoPlayers, slams = 8)

                state.round shouldBe Round.Regular(twoPlayers, slams = 8)
            }

            "without a slam count it builds nothing" {
                val state = RoundInputState(roundType = RoundType.Regular, players = twoPlayers)

                state.round shouldBe null
            }
        }

        "a treble round builds once its slam count is known" - {
            "with a slam count it builds the treble round" {
                val state = RoundInputState(roundType = RoundType.Treble, players = twoPlayers, slams = 8)

                state.round shouldBe Round.Treble(twoPlayers, slams = 8)
            }

            "without a slam count it builds nothing" {
                val state = RoundInputState(roundType = RoundType.Treble, players = twoPlayers)

                state.round shouldBe null
            }
        }

        "an abandonce round builds once the bid outcome is known" - {
            "a made bid builds a won abandonce" {
                val state =
                    RoundInputState(
                        roundType = RoundType.Abandonce,
                        players = playerOne,
                        bidAchieved = true,
                    )

                state.round shouldBe Round.Abandonce(PlayerId.Player1, playerWon = true)
            }

            "a missed bid builds a failed abandonce" {
                val state =
                    RoundInputState(
                        roundType = RoundType.Abandonce,
                        players = playerOne,
                        bidAchieved = false,
                    )

                state.round shouldBe Round.Abandonce(PlayerId.Player1, playerWon = false)
            }

            "without a bid outcome it builds nothing" {
                val state = RoundInputState(roundType = RoundType.Abandonce, players = playerOne)

                state.round shouldBe null
            }
        }

        "an abandonce in trump round builds the in-trump variant from its first player" {
            val state =
                RoundInputState(
                    roundType = RoundType.AbandonceInTrump,
                    players = playerOne,
                    bidAchieved = true,
                )

            state.round shouldBe Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)
        }

        "a misere round builds once the bid outcome is known" - {
            "taking no slams builds a won misere" {
                val state = RoundInputState(roundType = RoundType.Misere, players = playerOne, bidAchieved = true)

                state.round shouldBe Round.Misere(PlayerId.Player1, playerWon = true)
            }

            "taking a slam builds a failed misere" {
                val state = RoundInputState(roundType = RoundType.Misere, players = playerOne, bidAchieved = false)

                state.round shouldBe Round.Misere(PlayerId.Player1, playerWon = false)
            }

            "without a bid outcome it builds nothing" {
                val state = RoundInputState(roundType = RoundType.Misere, players = playerOne)

                state.round shouldBe null
            }
        }

        "an open misere round builds once the bid outcome is known" - {
            "taking no slams builds a won open misere" {
                val state =
                    RoundInputState(
                        roundType = RoundType.OpenMisere,
                        players = playerOne,
                        bidAchieved = true,
                    )

                state.round shouldBe Round.OpenMisere(PlayerId.Player1, playerWon = true)
            }

            "taking a slam builds a failed open misere" {
                val state =
                    RoundInputState(
                        roundType = RoundType.OpenMisere,
                        players = playerOne,
                        bidAchieved = false,
                    )

                state.round shouldBe Round.OpenMisere(PlayerId.Player1, playerWon = false)
            }

            "without a bid outcome it builds nothing" {
                val state = RoundInputState(roundType = RoundType.OpenMisere, players = playerOne)

                state.round shouldBe null
            }
        }

        "a solo slim round builds once the bid outcome is known" - {
            "taking all slams builds a won solo slim" {
                val state = RoundInputState(roundType = RoundType.SoloSlim, players = playerOne, bidAchieved = true)

                state.round shouldBe Round.SoloSlim(PlayerId.Player1, playerWon = true)
            }

            "missing the slams builds a failed solo slim" {
                val state = RoundInputState(roundType = RoundType.SoloSlim, players = playerOne, bidAchieved = false)

                state.round shouldBe Round.SoloSlim(PlayerId.Player1, playerWon = false)
            }

            "without a bid outcome it builds nothing" {
                val state = RoundInputState(roundType = RoundType.SoloSlim, players = playerOne)

                state.round shouldBe null
            }
        }

        "the screen to resume on is derived from how much of the round is complete" - {
            "an empty state resumes on the round type selection" {
                RoundInputState().screen shouldBe RoundInputScreen.SELECT_ROUND_TYPE
            }

            "an unfinished regular round resumes on the player selection" {
                RoundInputState(roundType = RoundType.Regular).screen shouldBe RoundInputScreen.SELECT_PLAYERS
            }

            "a regular round with players but no slam count resumes on the slam selection" {
                regularPlayers.screen shouldBe RoundInputScreen.SELECT_SLAMS
            }

            "an unfinished single-player round resumes on the bid selection" {
                RoundInputState(roundType = RoundType.Misere, players = playerOne).screen shouldBe
                    RoundInputScreen.SELECT_BID_ACHIEVED
            }

            "a pass round resumes on the summary" {
                RoundInputState(roundType = RoundType.Pass).screen shouldBe RoundInputScreen.SUMMARY
            }

            "a complete round resumes on the summary" {
                RoundInputState(
                    roundType = RoundType.Misere,
                    players = playerOne,
                    bidAchieved = true,
                ).screen shouldBe RoundInputScreen.SUMMARY
            }
        }

        "editing an existing round resumes on the round type selection, keeping the round" - {
            for (existingRound in existingRounds) {
                assertSoftly(RoundInputState.from(existingRound)) { state ->
                    state.screen shouldBe RoundInputScreen.SELECT_ROUND_TYPE
                    state.round shouldBe existingRound
                }
            }
        }
    }
}
