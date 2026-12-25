package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.RoundType
import be.niels.billen.whistscore.feature.game.FakeGameRepository
import be.niels.billen.whistscore.feature.game.GameRepository
import be.niels.billen.whistscore.feature.players.FakePlayerRepository
import be.niels.billen.whistscore.feature.players.PlayerRepository
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentSetOf
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

@OptIn(ExperimentalTestApi::class)
class RoundInputViewTest : FreeSpec() {
    private val selectPlayersRegular =
        RoundInputState.SelectPlayers(RoundType.Regular, persistentSetOf())

    private val selectPlayersMisere =
        RoundInputState.SelectPlayers(RoundType.Misere, persistentSetOf())

    private val summaryRegular =
        RoundInputState.Summary(
            Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8),
        )

    init {
        "backing out of the round type screen cancels the round" {
            var canceled = false
            withRoundInput(onCancel = { canceled = true }) {
                onNodeWithText("Back").performClick()
                waitForIdle()
            }
            canceled shouldBe true
        }

        "the round type selection offers every round type" {
            withRoundInput {
                onNodeWithText("Regular", substring = true).assertIsDisplayed()
                onNodeWithText("Treble", substring = true).assertIsDisplayed()
                onNodeWithText("Misere").assertIsDisplayed()
                onNodeWithText("Pass", substring = true).assertIsDisplayed()
            }
        }

        "changing the round type navigates to the player selection" {
            withRoundInput {
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Player 1").assertIsDisplayed()
            }
        }

        "the outgoing round type screen stays visible while the slide to player selection runs" {
            withRoundInput {
                mainClock.autoAdvance = false
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                // Mid-transition: the round type screen is leaving, so it must still show its content.
                mainClock.advanceTimeBy(ANIMATION_DURATION.toLong() / 2)
                waitForIdle()
                onNodeWithText("Select round type").assertIsDisplayed()

                // After the transition: the round type screen is gone, players are shown.
                mainClock.advanceTimeBy(ANIMATION_DURATION.toLong())
                waitForIdle()
                onNodeWithText("Select round type").assertDoesNotExist()
                onNodeWithText("Select players").assertIsDisplayed()
            }
        }

        "the outgoing player screen stays visible while the slide back to round type runs" {
            withRoundInput {
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Player 1").assertIsDisplayed()

                mainClock.autoAdvance = false
                onNodeWithText("Back").performClick()
                waitForIdle()
                // Mid-transition: the player selection screen is leaving, so it must still show
                // its content.
                mainClock.advanceTimeBy(ANIMATION_DURATION.toLong() / 2)
                waitForIdle()
                onNodeWithText("Select players").assertIsDisplayed()
                onNodeWithText("Player 1").assertIsDisplayed()

                // After the transition: the player screen is gone, round type is shown.
                mainClock.advanceTimeBy(ANIMATION_DURATION.toLong())
                waitForIdle()
                onNodeWithText("Select players").assertDoesNotExist()
                onNodeWithText("Select round type").assertIsDisplayed()
            }
        }

        "selecting a round type that skips player selection lands directly on the summary" {
            withRoundInput {
                onNodeWithText("Pass", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Summary").assertIsDisplayed()
            }
        }

        "a multi-player selection offers a next button that confirms the players" {
            var confirmed = false
            withRoundInput(
                initialState = selectPlayersRegular,
                onAction = { action -> confirmed = action == RoundInputAction.ConfirmPlayers },
            ) {
                onNodeWithText("Player 1").performClick()
                waitForIdle()
                onNodeWithText("Next").performClick()
                waitForIdle()
            }
            confirmed shouldBe true
        }

        "the next button is disabled while no player is selected" {
            withRoundInput(initialState = selectPlayersRegular) {
                onNodeWithText("Next").assertIsNotEnabled()
            }
        }

        "the next button stays disabled for treble until two players are selected" {
            withRoundInput(
                initialState =
                    RoundInputState.SelectPlayers(RoundType.Treble, persistentSetOf(PlayerId.Player1)),
            ) {
                onNodeWithText("Next").assertIsNotEnabled()
            }
        }

        "the next button enables for treble once two players are selected" {
            withRoundInput(
                initialState =
                    RoundInputState.SelectPlayers(
                        RoundType.Treble,
                        persistentSetOf(PlayerId.Player1, PlayerId.Player2),
                    ),
            ) {
                onNodeWithText("Next").assertIsEnabled()
            }
        }

        "a single-player selection shows no next button" {
            withRoundInput(initialState = selectPlayersMisere) {
                onNodeWithText("Next").assertDoesNotExist()
            }
        }

        "changing the player selection re-renders the current screen" {
            withRoundInput(initialState = selectPlayersRegular) {
                onNodeWithText("Player 1").assertIsEnabled()
                onNodeWithText("Player 2").assertIsEnabled()
                onNodeWithText("Player 3").assertIsEnabled()

                onNodeWithText("Player 1").performClick()
                waitForIdle()
                onNodeWithText("Player 2").performClick()
                waitForIdle()
                onNodeWithText("Player 3").assertIsNotEnabled()

                onNodeWithText("Player 1").performClick()
                waitForIdle()
                onNodeWithText("Player 3").assertIsEnabled()
            }
        }

        "selecting a single player advances to the bid achieved screen" {
            withRoundInput(initialState = selectPlayersMisere) {
                onNodeWithText("Player 1").performClick()
                waitForIdle()
                onNodeWithText("Bid Achieved").assertIsDisplayed()
            }
        }

        "the outgoing player screen renders its snapshot while the live state has advanced" {
            withViewModel(
                initialState =
                    RoundInputState.SelectSlams(
                        RoundType.Misere,
                        persistentSetOf(PlayerId.Player1),
                    ),
                content = { viewModel ->
                    PlayerSelectionScreen(
                        onSelectionChange = { _, _ -> },
                        viewModel = viewModel,
                        snapshot = selectPlayersMisere,
                    )
                },
            ) {
                onNodeWithText("Player 1").assertIsDisplayed()
            }
        }

        "the summary saves the built round" {
            var saved: Round? = null
            withRoundInput(
                initialState = summaryRegular,
                onSave = { saved = it },
            ) {
                onNodeWithText("Save").performClick()
                waitForIdle()
            }
            saved shouldBe Round.Regular(persistentSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8)
        }

        "the summary shows the round points for every player in the game" {
            withRoundInput(initialState = summaryRegular) {
                for (name in listOf("Player 1", "Player 2", "Player 3", "Player 4")) {
                    onNodeWithText(name).assertIsDisplayed()
                }
            }
        }
    }

    private fun withRoundInput(
        initialState: RoundInputState = RoundInputState.SelectRoundType(),
        onCancel: () -> Unit = {},
        onSave: (Round) -> Unit = {},
        onAction: (RoundInputAction) -> Unit = {},
        block: suspend ComposeUiTest.() -> Unit,
    ) {
        withViewModel(
            initialState = initialState,
            content = { viewModel ->
                RoundInputView(
                    actions = RoundInputActions(onCancel = onCancel, onSave = onSave),
                    onAction = { action ->
                        onAction(action)
                        viewModel.onAction(action)
                    },
                    viewModel = viewModel,
                )
            },
            block = block,
        )
    }

    private fun withViewModel(
        initialState: RoundInputState,
        content: @Composable (RoundInputViewModel) -> Unit,
        block: suspend ComposeUiTest.() -> Unit,
    ) {
        val testModule =
            module {
                single { FakeGameRepository() }.bind<GameRepository>()
                single { FakePlayerRepository() }.bind<PlayerRepository>()
                viewModel { RoundInputViewModel(get(), get(), initialState) }
            }

        startKoin { modules(testModule) }
        try {
            runComposeUiTest {
                setContent { content(koinViewModel<RoundInputViewModel>()) }
                block()
            }
        } finally {
            stopKoin()
        }
    }
}
