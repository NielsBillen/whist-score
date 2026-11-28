package be.niels.billen.whistscore.feature.app

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.editplayers.EditPlayersViewModel
import be.niels.billen.whistscore.feature.game.FakeGameRepository
import be.niels.billen.whistscore.feature.game.Game
import be.niels.billen.whistscore.feature.game.GameRepository
import be.niels.billen.whistscore.feature.overview.OverviewViewModel
import be.niels.billen.whistscore.feature.players.FakePlayerRepository
import be.niels.billen.whistscore.feature.players.PlayerRepository
import be.niels.billen.whistscore.feature.players.PlayersViewModel
import be.niels.billen.whistscore.feature.roundinput.RoundInputViewModel
import be.niels.billen.whistscore.feature.rounds.Rounds
import io.kotest.core.spec.style.FreeSpec
import kotlinx.collections.immutable.persistentListOf
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

@OptIn(ExperimentalTestApi::class)
class AppTest : FreeSpec() {
    init {
        "shows the overview at startup" {
            withApp {
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "add round shows the add round screen" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Select round type").assertIsDisplayed()
            }
        }

        "cancelling add round returns to the overview" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Back").performClick()
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "saving a full regular round returns to the overview" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()

                onNodeWithText("Player 1").performClick()
                onNodeWithText("Player 2").performClick()
                waitForIdle()
                onNodeWithText("Next").performClick()

                waitForIdle()
                onNodeWithText("Select slams").assertIsDisplayed()
                onNodeWithText("8").performClick()
                waitForIdle()
                onNodeWithText("Summary").assertIsDisplayed()
                onNodeWithText("Save").performClick()
                waitForIdle()
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "saving a pass round returns to the overview" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Pass", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Summary").assertIsDisplayed()
                onNodeWithText("Save").performClick()
                waitForIdle()
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "saving a misere round returns to the overview" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Misere").performClick()
                waitForIdle()

                onNodeWithText("Player 1").performClick()
                waitForIdle()
                onNodeWithText("Bid Achieved").assertIsDisplayed()
                onNodeWithText("Yes").performClick()
                waitForIdle()
                onNodeWithText("Summary").assertIsDisplayed()
                onNodeWithText("Save").performClick()
                waitForIdle()
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "backing out of the player selection returns to the round type selection" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Back").performClick()
                waitForIdle()
                onNodeWithText("Select round type").assertIsDisplayed()
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Player 1").assertIsDisplayed()
            }
        }

        "backing out of the summary returns to the slams selection" {
            withApp {
                onNodeWithText("Add round").performClick()
                onNodeWithText("Regular", substring = true).performClick()
                waitForIdle()
                onNodeWithText("Player 1").performClick()
                onNodeWithText("Player 2").performClick()
                waitForIdle()
                onNodeWithText("Next").performClick()
                waitForIdle()
                onNodeWithText("8").performClick()
                waitForIdle()
                onNodeWithText("Back").performClick()
                waitForIdle()
                onNodeWithText("Select slams").assertIsDisplayed()
            }
        }

        "edit players shows the edit players screen" {
            withApp {
                onNodeWithContentDescription("Edit players").performClick()
                onNodeWithText("Edit player names").assertIsDisplayed()
            }
        }

        "saving the players returns to the overview" {
            withApp {
                onNodeWithContentDescription("Edit players").performClick()
                onNodeWithText("Save").performClick()
                onNodeWithText("Whist score").assertIsDisplayed()
            }
        }

        "saving an edited round updates the overview" {
            withApp(initialGame = gameWithRound(Round.SoloSlim(PlayerId.Player1))) {
                onNodeWithText("+45").assertIsDisplayed()
                onNodeWithContentDescription("Edit round").performClick()
                onNodeWithText("Solo Slim").performClick()
                onNodeWithText("Player 1").performClick()
                onNodeWithText("No").performClick()
                onNodeWithText("Save").performClick()
                // The overview shows the updated round in both the per-player totals
                // (PlayersView) and the per-round table. The table cell is the node in the
                // same row as the other players' points, i.e. the second "-45".
                onAllNodesWithText("-45")[1].assertIsDisplayed()
            }
        }

        "deleting from the edit summary removes the round" {
            withApp(initialGame = gameWithRound(Round.Misere(PlayerId.Player1))) {
                onNodeWithContentDescription("Edit round").performClick()
                onNodeWithText("Misere").performClick()
                onNodeWithText("Player 1").performClick()
                onNodeWithText("Yes").performClick()
                onNodeWithText("Delete").assertIsDisplayed()
                onNodeWithText("Delete").performClick()
                onNodeWithText("No rounds have been played").assertIsDisplayed()
            }
        }
    }

    private fun gameWithRound(round: Round): Game =
        Game(rounds = Rounds(persistentListOf(round)))

    private fun withApp(
        initialGame: Game? = null,
        block: suspend ComposeUiTest.() -> Unit,
    ) {
        val gameRepository =
            if (initialGame != null) FakeGameRepository(initial = initialGame) else FakeGameRepository()
        startKoin { modules(testAppModule(gameRepository)) }
        try {
            runComposeUiTest {
                setContent { App(viewModel = AppViewModel(gameRepository)) }
                block()
            }
        } finally {
            stopKoin()
        }
    }

    // Lambda forms, not viewModelOf(::X): the reified inline overload emits an $$inlined bridge
    // class whose SourceFile points at Koin's ViewModelOf.kt, which the dependency analysis
    // plugin can't map to a source set and crashes on (upstream bug #1951).
    private fun testAppModule(gameRepository: GameRepository) =
        module {
            single { FakePlayerRepository() }.bind<PlayerRepository>()
            single { gameRepository }.bind<GameRepository>()
            viewModel { OverviewViewModel(get()) }
            viewModel { EditPlayersViewModel(get(), get()) }
            viewModel { PlayersViewModel(get(), get()) }
            viewModel { RoundInputViewModel(get(), get(), get()) }
        }
}
