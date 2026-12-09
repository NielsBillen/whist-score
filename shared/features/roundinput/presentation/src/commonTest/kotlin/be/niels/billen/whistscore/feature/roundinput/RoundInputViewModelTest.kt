// detekt alpha.7's type-resolution UnusedImport falsely reports turbine's testIn
// extension unused; it is used in withFixture below.
@file:Suppress("UnusedImport")

package be.niels.billen.whistscore.feature.roundinput

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.testIn
import app.cash.turbine.turbineScope
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.RoundType
import be.niels.billen.whistscore.feature.game.FakeGameRepository
import be.niels.billen.whistscore.feature.players.FakePlayerRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FreeSpec
import io.kotest.core.test.TestScope
import io.kotest.engine.coroutines.backgroundScope
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RoundInputViewModelTest : FreeSpec() {
    init {
        coroutineTestScope = true
        beforeSpec { Dispatchers.setMain(StandardTestDispatcher()) }
        afterSpec { Dispatchers.resetMain() }

        "selecting a round type clears the old selection and advances to its first screen" - {
            "a regular round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))

                    viewModel.state.value.roundType shouldBe RoundType.Regular
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "a pass round skips straight to the summary" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Pass))

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }

            "a solo slim round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.SoloSlim))

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "an abandonce round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Abandonce))

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "an abandonce in trump round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.AbandonceInTrump))

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "a treble round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Treble))

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "switching from a regular to a single-player round clears the players" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))

                    viewModel.state.value.players
                        .isEmpty() shouldBe true
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "switching between two multi-player rounds keeps the players" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Treble))

                    viewModel.state.value.players.size shouldBe 2
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "re-selecting an unchanged round type keeps the downstream input" {
                withFixture(
                    initialState = RoundInputState.from(Round.Abandonce(PlayerId.Player1, playerWon = true)),
                ) {
                    // The edit flow restarts at the round type selection; the user
                    // re-selects the pre-filled type to advance to the player screen.
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Abandonce))
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED)

                    viewModel.state.value.bidAchieved shouldBe true
                }
            }
        }

        "a single-player selection is exclusive and advances immediately" - {
            "selecting a second player replaces the first" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player3, true))

                    viewModel.state.value.players shouldBe persistentSetOf(PlayerId.Player3)
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED)
                }
            }

            "deselecting the only player removes it without advancing" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, false))

                    viewModel.state.value.players
                        .isEmpty() shouldBe true
                    effects.expectNoEvents()
                }
            }
        }

        "confirming the players advances according to how the round is won" - {
            "a regular round goes to the slam selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.onAction(RoundInputAction.ConfirmPlayers)

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS)
                }
            }

            "an abandonce round goes to the bid-achieved selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Abandonce))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.ConfirmPlayers)

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED)
                }
            }

            "a treble round goes to the slam selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Treble))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.onAction(RoundInputAction.ConfirmPlayers)

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS)
                }
            }

            "a pass round goes straight to the summary" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Pass))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.ConfirmPlayers)

                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }
        }

        "choosing the outcome completes the round state" - {
            "choosing the slam count goes to the summary with a regular round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetSlams(8))

                    viewModel.state.value.round shouldBe
                        Round.Regular(
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            slams = 8,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }

            "a missed abandonce bid builds a failed single-player round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Abandonce))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetBidAchieved(false))

                    viewModel.state.value.round shouldBe Round.Abandonce(PlayerId.Player1, playerWon = false)
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }

            "a zero slam count builds a failed regular round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetSlams(0))

                    viewModel.state.value.round shouldBe
                        Round.Regular(
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            slams = 0,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }

            "a full deck of slams builds a won regular round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetSlams(13))

                    viewModel.state.value.round shouldBe
                        Round.Regular(
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            slams = 13,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }
        }

        "backing out emits the previous-screen effect" {
            withFixture {
                viewModel.onAction(RoundInputAction.PreviousScreen)

                effects.awaitItem() shouldBe RoundInputEffect.PreviousScreen
            }
        }

        "a slam count outside the legal range is rejected" - {
            "below zero" {
                shouldThrow<IllegalArgumentException> {
                    RoundInputAction.SetSlams(-1)
                }
            }

            "above thirteen" {
                shouldThrow<IllegalArgumentException> {
                    RoundInputAction.SetSlams(14)
                }
            }
        }

        "acting before a round type is chosen is rejected" - {
            "confirming the players" {
                withFixture {
                    shouldThrow<IllegalArgumentException> {
                        viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    }
                }
            }

            "selecting a player" {
                withFixture {
                    shouldThrow<IllegalArgumentException> {
                        viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    }
                }
            }
        }

        "an unfinished round does not build a round" - {
            "a regular round without slams builds nothing" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.state.value.round shouldBe null
                }
            }

            "a single-player round without a bid outcome builds nothing" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.state.value.round shouldBe null
                }
            }

            "a pass round builds a pass round without any input" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Pass))
                    effects.awaitItem()

                    viewModel.state.value.round shouldBe Round.PassRound
                }
            }
        }
    }

    private class Fixture(
        initialState: RoundInputState = RoundInputState(),
    ) {
        val gameRepository = FakeGameRepository()
        val playerRepository = FakePlayerRepository()
        val viewModel = RoundInputViewModel(gameRepository, playerRepository, initialState)
        lateinit var effects: ReceiveTurbine<RoundInputEffect>
    }

    private suspend fun TestScope.withFixture(
        initialState: RoundInputState = RoundInputState(),
        block: suspend Fixture.() -> Unit,
    ) {
        turbineScope {
            val fixture = Fixture(initialState)
            fixture.effects = fixture.viewModel.effects.testIn(backgroundScope)
            fixture.block()
        }
    }
}
