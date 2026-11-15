package be.niels.billen.whistscore.feature.app

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.game.FakeGameRepository
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentHashSetOf

class AppViewModelTest : FreeSpec() {
    init {
        "adding a round adds its points to the game score" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)

            viewModel.onAction(AppAction.AddRound(Round.Abandonce(PlayerId.Player1)))

            PlayerId.entries.associateWith { gameRepository.game.value.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 9,
                    PlayerId.Player2 to -3,
                    PlayerId.Player3 to -3,
                    PlayerId.Player4 to -3,
                )
        }

        "resetting the game clears every round and score" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)

            viewModel.onAction(AppAction.AddRound(Round.Abandonce(PlayerId.Player1)))
            viewModel.onAction(AppAction.ResetGame)

            PlayerId.entries.associateWith { gameRepository.game.value.score(it) } shouldBe
                mapOf(
                    PlayerId.Player1 to 0,
                    PlayerId.Player2 to 0,
                    PlayerId.Player3 to 0,
                    PlayerId.Player4 to 0,
                )
        }

        "updating a round swaps in the new round at that slot" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)
            val replacement = Round.Misere(PlayerId.Player1, playerWon = true)

            viewModel.onAction(AppAction.AddRound(Round.PassRound))
            viewModel.onAction(AppAction.AddRound(Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)))
            viewModel.onAction(AppAction.UpdateRound(0, replacement))

            gameRepository.game.value.rounds.size shouldBe 2
            gameRepository.game.value.rounds[0] shouldBe replacement
            gameRepository.game.value.rounds[1] shouldBe Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)
        }

        "updating out of range leaves the rounds unchanged" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)
            val before = gameRepository.game.value

            viewModel.onAction(AppAction.UpdateRound(5, Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)))

            gameRepository.game.value.rounds shouldBe before.rounds
        }

        "deleting a round removes it and keeps the rest in order" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)

            viewModel.onAction(AppAction.AddRound(Round.PassRound))
            viewModel.onAction(AppAction.AddRound(Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)))
            viewModel.onAction(AppAction.AddRound(Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8)))

            viewModel.onAction(AppAction.DeleteRound(0))

            gameRepository.game.value.rounds.size shouldBe 2
            gameRepository.game.value.rounds[0] shouldBe Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)
            gameRepository.game.value.rounds[1] shouldBe Round.Regular(persistentHashSetOf(PlayerId.Player1, PlayerId.Player2), slams = 8)
        }

        "deleting out of range leaves the rounds unchanged" {
            val gameRepository = FakeGameRepository()
            val viewModel = AppViewModel(gameRepository)
            val before = gameRepository.game.value

            viewModel.onAction(AppAction.DeleteRound(5))

            gameRepository.game.value.rounds shouldBe before.rounds
        }
    }
}
