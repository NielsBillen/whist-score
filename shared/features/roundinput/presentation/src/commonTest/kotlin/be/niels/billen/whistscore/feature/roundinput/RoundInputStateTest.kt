package be.niels.billen.whistscore.feature.roundinput

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.RoundType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

class RoundInputStateTest : FreeSpec() {
    private val twoPlayers = persistentSetOf(PlayerId.Player1, PlayerId.Player2)
    private val playerOne = persistentSetOf(PlayerId.Player1)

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
        "each position exposes its own screen" {
            RoundInputState.SelectRoundType().screen shouldBe RoundInputScreen.SELECT_ROUND_TYPE
            RoundInputState.SelectPlayers(RoundType.Regular).screen shouldBe RoundInputScreen.SELECT_PLAYERS
            RoundInputState.SelectSlams(RoundType.Regular, twoPlayers).screen shouldBe RoundInputScreen.SELECT_SLAMS
            RoundInputState.SelectBidAchieved(RoundType.Misere, playerOne).screen shouldBe
                RoundInputScreen.SELECT_BID_ACHIEVED
            RoundInputState.Summary(Round.PassRound).screen shouldBe RoundInputScreen.SUMMARY
        }

        "adding starts at the round type with nothing pre-filled" {
            RoundInputState.from(null) shouldBe RoundInputState.SelectRoundType(prefilled = null)
        }

        "editing restarts at the round type with the round pre-filled" {
            for (existingRound in existingRounds) {
                RoundInputState.from(existingRound) shouldBe
                    RoundInputState.SelectRoundType(prefilled = existingRound)
            }
        }

        "assembleRound builds each round type from the inputs it needs" - {
            "a pass round needs no input" {
                assembleRound(RoundType.Pass, persistentSetOf(), null, null) shouldBe Round.PassRound
            }

            "a regular round builds from its players and slam count" {
                assembleRound(RoundType.Regular, twoPlayers, slams = 8, bidAchieved = null) shouldBe
                    Round.Regular(twoPlayers, slams = 8)
            }

            "a treble round builds from its players and slam count" {
                assembleRound(RoundType.Treble, twoPlayers, slams = 8, bidAchieved = null) shouldBe
                    Round.Treble(twoPlayers, slams = 8)
            }

            "an abandonce round builds from its first player and the bid outcome" - {
                "a made bid builds a won abandonce" {
                    assembleRound(RoundType.Abandonce, playerOne, null, true) shouldBe
                        Round.Abandonce(PlayerId.Player1, playerWon = true)
                }

                "a missed bid builds a failed abandonce" {
                    assembleRound(RoundType.Abandonce, playerOne, null, false) shouldBe
                        Round.Abandonce(PlayerId.Player1, playerWon = false)
                }
            }

            "an abandonce in trump round builds the in-trump variant from its first player" {
                assembleRound(RoundType.AbandonceInTrump, playerOne, null, true) shouldBe
                    Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)
            }

            "a misere round builds from its first player and the bid outcome" {
                assembleRound(RoundType.Misere, playerOne, null, true) shouldBe
                    Round.Misere(PlayerId.Player1, playerWon = true)
            }

            "an open misere round builds from its first player and the bid outcome" {
                assembleRound(RoundType.OpenMisere, playerOne, null, true) shouldBe
                    Round.OpenMisere(PlayerId.Player1, playerWon = true)
            }

            "a solo slim round builds from its first player and the bid outcome" {
                assembleRound(RoundType.SoloSlim, playerOne, null, true) shouldBe
                    Round.SoloSlim(PlayerId.Player1, playerWon = true)
            }
        }

        "assembleRound refuses a type whose input is missing" - {
            "a regular round without a slam count" {
                shouldThrow<IllegalArgumentException> {
                    assembleRound(RoundType.Regular, twoPlayers, slams = null, bidAchieved = null)
                }
            }

            "a single-player round without a bid outcome" {
                shouldThrow<IllegalArgumentException> {
                    assembleRound(RoundType.Misere, playerOne, slams = null, bidAchieved = null)
                }
            }
        }

        "typeOf names the round type a finished round was played as" {
            typeOf(Round.PassRound) shouldBe RoundType.Pass
            typeOf(Round.Regular(twoPlayers, slams = 8)) shouldBe RoundType.Regular
            typeOf(Round.Treble(twoPlayers, slams = 8)) shouldBe RoundType.Treble
            typeOf(Round.Abandonce(PlayerId.Player1, playerWon = true)) shouldBe RoundType.Abandonce
            typeOf(Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)) shouldBe
                RoundType.AbandonceInTrump
            typeOf(Round.Misere(PlayerId.Player1, playerWon = true)) shouldBe RoundType.Misere
            typeOf(Round.OpenMisere(PlayerId.Player1, playerWon = true)) shouldBe RoundType.OpenMisere
            typeOf(Round.SoloSlim(PlayerId.Player1, playerWon = true)) shouldBe RoundType.SoloSlim
        }

        "playersOf carries the players a finished round involved" - {
            "a pass round involves no players" {
                playersOf(Round.PassRound).isEmpty() shouldBe true
            }

            "a multi-player round carries its player set" {
                playersOf(Round.Regular(twoPlayers, slams = 8)) shouldBe twoPlayers
            }

            "a single-player round carries its one player" {
                playersOf(Round.Abandonce(PlayerId.Player1, playerWon = true)) shouldBe playerOne
            }
        }
    }
}
