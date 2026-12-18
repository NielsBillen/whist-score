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

        "selecting a round type advances to its first screen" - {
            "a regular round goes to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(RoundType.Regular, persistentSetOf())
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "a pass round skips straight to the summary" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Pass))

                    viewModel.state.value shouldBe RoundInputState.Summary(Round.PassRound)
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
        }

        "changing the round type carries the players only when the single-player-ness matches" - {
            "switching from a multi-player to a single-player round clears the players" {
                withFixture(
                    initialState =
                        RoundInputState.from(
                            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
                        ),
                ) {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(RoundType.Misere, persistentSetOf())
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "switching between two multi-player rounds keeps the players" {
                withFixture(
                    initialState =
                        RoundInputState.from(
                            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
                        ),
                ) {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Treble))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(
                            RoundType.Treble,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                }
            }

            "re-selecting the pre-filled type keeps the downstream input" {
                withFixture(
                    initialState = RoundInputState.from(Round.Abandonce(PlayerId.Player1, playerWon = true)),
                ) {
                    // The edit flow restarts at the round type; re-selecting the pre-filled
                    // type carries its players and bid outcome forward.
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Abandonce))
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS)
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED)

                    viewModel.state.value shouldBe
                        RoundInputState.SelectBidAchieved(
                            RoundType.Abandonce,
                            persistentSetOf(PlayerId.Player1),
                            true,
                        )
                }
            }
        }

        "selecting players" - {
            "a single-player selection advances immediately to the bid-achieved screen" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Misere))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectBidAchieved(
                            RoundType.Misere,
                            persistentSetOf(PlayerId.Player1),
                            null,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED)
                }
            }

            "a multi-player selection accumulates players without advancing" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(
                            RoundType.Regular,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                        )
                    effects.expectNoEvents()
                }
            }

            "deselecting a player removes it without advancing" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))

                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, false))

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(RoundType.Regular, persistentSetOf())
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

                    viewModel.state.value shouldBe
                        RoundInputState.SelectSlams(
                            RoundType.Regular,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            null,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS)
                }
            }

            "a treble round goes to the slam selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Treble))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))

                    viewModel.onAction(RoundInputAction.ConfirmPlayers)

                    viewModel.state.value shouldBe
                        RoundInputState.SelectSlams(
                            RoundType.Treble,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            null,
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS)
                }
            }
        }

        "choosing the outcome completes the round" - {
            "choosing the slam count builds a regular round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.SetSlams(8))

                    viewModel.state.value shouldBe
                        RoundInputState.Summary(
                            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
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

                    viewModel.onAction(RoundInputAction.SetBidAchieved(false))

                    viewModel.state.value shouldBe
                        RoundInputState.Summary(Round.Abandonce(PlayerId.Player1, playerWon = false))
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

                    viewModel.state.value shouldBe
                        RoundInputState.Summary(
                            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 0),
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

                    viewModel.state.value shouldBe
                        RoundInputState.Summary(
                            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 13),
                        )
                    effects.awaitItem() shouldBe RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY)
                }
            }
        }

        "going back mirrors the state to the position behind" - {
            "from the player selection it returns to the round type" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.GoBack)

                    viewModel.state.value shouldBe RoundInputState.SelectRoundType(prefilled = null)
                }
            }

            "from the slam selection it returns to the player selection" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.GoBack)

                    viewModel.state.value shouldBe
                        RoundInputState.SelectPlayers(
                            RoundType.Regular,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                        )
                }
            }

            "from the summary it rebuilds the inputs of the round" {
                withFixture {
                    viewModel.onAction(RoundInputAction.SetRoundType(RoundType.Regular))
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player1, true))
                    viewModel.onAction(RoundInputAction.SetPlayerSelected(PlayerId.Player2, true))
                    viewModel.onAction(RoundInputAction.ConfirmPlayers)
                    effects.awaitItem()
                    viewModel.onAction(RoundInputAction.SetSlams(8))
                    effects.awaitItem()

                    viewModel.onAction(RoundInputAction.GoBack)

                    viewModel.state.value shouldBe
                        RoundInputState.SelectSlams(
                            RoundType.Regular,
                            persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                            8,
                        )
                }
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
    }

    private class Fixture(
        initialState: RoundInputState = RoundInputState.SelectRoundType(),
    ) {
        val gameRepository = FakeGameRepository()
        val playerRepository = FakePlayerRepository()
        val viewModel = RoundInputViewModel(gameRepository, playerRepository, initialState)
        lateinit var effects: ReceiveTurbine<RoundInputEffect>
    }

    private suspend fun TestScope.withFixture(
        initialState: RoundInputState = RoundInputState.SelectRoundType(),
        block: suspend Fixture.() -> Unit,
    ) {
        turbineScope {
            val fixture = Fixture(initialState)
            fixture.effects = fixture.viewModel.effects.testIn(backgroundScope)
            fixture.block()
        }
    }
}
