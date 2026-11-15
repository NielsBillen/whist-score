package be.niels.billen.whistscore.feature.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.niels.billen.whistscore.feature.game.Game
import be.niels.billen.whistscore.feature.game.GameRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class AppViewModel(
    private val gameRepository: GameRepository,
) : ViewModel() {
    val game =
        gameRepository.game.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = Game.DEFAULT,
        )

    fun onAction(action: AppAction) {
        when (action) {
            is AppAction.AddRound -> addRound(action)
            is AppAction.UpdateRound -> updateRound(action)
            is AppAction.DeleteRound -> deleteRound(action)
            AppAction.ResetGame -> clearRounds()
        }
    }

    private fun addRound(action: AppAction.AddRound) {
        gameRepository.update { it + action.round }
    }

    private fun updateRound(action: AppAction.UpdateRound) {
        gameRepository.update { it.withRoundAt(action.index, action.round) }
    }

    private fun deleteRound(action: AppAction.DeleteRound) {
        gameRepository.update { it.removeAt(action.index) }
    }

    private fun clearRounds() {
        gameRepository.update(Game::clearRounds)
    }
}
