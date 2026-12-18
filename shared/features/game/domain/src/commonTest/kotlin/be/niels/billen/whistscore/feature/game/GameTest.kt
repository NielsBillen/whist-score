package be.niels.billen.whistscore.feature.game

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentHashSetOf
import kotlinx.collections.immutable.persistentListOf

class GameTest : FreeSpec() {
    init {
        "Game.score accumulates a regular round's points and ignores the pass flag on a pass round" {
            val players = persistentHashSetOf(PlayerId.Player1, PlayerId.Player2)
            val game = Game.DEFAULT + Round.Regular(playerIds = players, slams = 8)

            PlayerId.entries.associateWith { game.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 2,
                    PlayerId.Player2 to 2,
                    PlayerId.Player3 to -2,
                    PlayerId.Player4 to -2,
                )
        }

        "a pass round contributes nothing and doubles the following round's points" {
            val game =
                Game.DEFAULT + Round.PassRound +
                    Round.Regular(playerIds = persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8)

            PlayerId.entries.associateWith { game.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 4,
                    PlayerId.Player2 to 4,
                    PlayerId.Player3 to -4,
                    PlayerId.Player4 to -4,
                )
        }

        "two consecutive pass rounds still only double the following round once" {
            val game =
                Game.DEFAULT + Round.PassRound + Round.PassRound +
                    Round.Regular(playerIds = persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8)

            PlayerId.entries.associateWith { game.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 4,
                    PlayerId.Player2 to 4,
                    PlayerId.Player3 to -4,
                    PlayerId.Player4 to -4,
                )
        }

        "a non-regular round after a pass round doubles its full split" {
            val game = Game.DEFAULT + Round.PassRound + Round.Abandonce(PlayerId.Player1)

            PlayerId.entries.associateWith { game.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 18,
                    PlayerId.Player2 to -6,
                    PlayerId.Player3 to -6,
                    PlayerId.Player4 to -6,
                )
        }

        "pointsForAdding scores a round as if it were appended, against the last round's multiplier" - {
            "on an empty game it is the round's own points" {
                Game.DEFAULT.pointsForAdding(
                    Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
                    PlayerId.Player1,
                ) shouldBe 2
            }

            "after a pass round it doubles" {
                val game = Game.DEFAULT + Round.PassRound

                game.pointsForAdding(
                    Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
                    PlayerId.Player1,
                ) shouldBe 4
            }

            "a non-player scores the round's own split" {
                Game.DEFAULT.pointsForAdding(
                    Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
                    PlayerId.Player3,
                ) shouldBe -2
            }
        }

        "clearRounds resets every score to zero" {
            val players = persistentHashSetOf(PlayerId.Player1, PlayerId.Player2)
            val game = (Game.DEFAULT + Round.Regular(playerIds = players, slams = 8)).clearRounds()
            PlayerId.entries.associateWith { game.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 0,
                    PlayerId.Player2 to 0,
                    PlayerId.Player3 to 0,
                    PlayerId.Player4 to 0,
                )
        }

        "an empty game scores zero for every player" {
            PlayerId.entries.associateWith { Game.DEFAULT.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 0,
                    PlayerId.Player2 to 0,
                    PlayerId.Player3 to 0,
                    PlayerId.Player4 to 0,
                )
        }

        "removing a round before another drops its pass-round doubling" {
            val game =
                Game.DEFAULT + Round.PassRound +
                    Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), 8)
            val removed = game.removeAt(0)

            PlayerId.entries.associateWith { removed.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 2,
                    PlayerId.Player2 to 2,
                    PlayerId.Player3 to -2,
                    PlayerId.Player4 to -2,
                )
        }

        "removing a later round re-scores the surviving rounds" {
            val game =
                Game.DEFAULT +
                    Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), 8) +
                    Round.PassRound
            val removed = game.removeAt(2)

            PlayerId.entries.associateWith { removed.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 2,
                    PlayerId.Player2 to 2,
                    PlayerId.Player3 to -2,
                    PlayerId.Player4 to -2,
                )
        }

        "removing out of range leaves the game unchanged" {
            val game = Game.DEFAULT + Round.PassRound

            game.removeAt(-1) shouldBe game
            game.removeAt(5) shouldBe game
        }

        "withRoundAt replaces only the target slot and keeps the rest" {
            val game =
                (Game.DEFAULT + Round.PassRound) +
                    Round.Regular(
                        persistentHashSetOf(PlayerId.Player1, PlayerId.Player2),
                        8,
                    )
            val replaced = game.withRoundAt(1, Round.AbandonceInTrump(PlayerId.Player1, playerWon = true))

            replaced.rounds.size shouldBe 2
            replaced.rounds[0] shouldBe Round.PassRound
            replaced.rounds[1] shouldBe Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)
        }

        "withRoundAt out of range leaves the game unchanged" {
            val game =
                (Game.DEFAULT + Round.PassRound) +
                    Round.Regular(
                        persistentHashSetOf(PlayerId.Player1, PlayerId.Player2),
                        8,
                    )

            game.withRoundAt(-1, Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)) shouldBe game
            game.withRoundAt(5, Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)) shouldBe game
        }

        "a game requires exactly four distinct players in its order" {
            shouldThrow<IllegalArgumentException> {
                Game(
                    order =
                        persistentListOf(
                            PlayerId.Player1,
                            PlayerId.Player1,
                            PlayerId.Player3,
                            PlayerId.Player4,
                        ),
                )
            }
            shouldThrow<IllegalArgumentException> {
                Game(order = persistentListOf(PlayerId.Player1, PlayerId.Player2, PlayerId.Player3))
            }
        }
    }
}
