package be.niels.billen.whistscore.feature.roundinput

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.niels.billen.whistscore.feature.core.DEFAULT_PLAYERS
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.RoundType
import be.niels.billen.whistscore.feature.core.RoundType.Abandonce
import be.niels.billen.whistscore.feature.core.RoundType.AbandonceInTrump
import be.niels.billen.whistscore.feature.core.RoundType.Misere
import be.niels.billen.whistscore.feature.core.RoundType.OpenMisere
import be.niels.billen.whistscore.feature.core.RoundType.Pass
import be.niels.billen.whistscore.feature.core.RoundType.Regular
import be.niels.billen.whistscore.feature.core.RoundType.SoloSlim
import be.niels.billen.whistscore.feature.core.RoundType.Treble
import be.niels.billen.whistscore.feature.core.WinCondition
import be.niels.billen.whistscore.feature.game.Game
import be.niels.billen.whistscore.feature.game.GameRepository
import be.niels.billen.whistscore.feature.players.PlayerRepository
import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.plus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class RoundInputViewModel(
    gameRepository: GameRepository,
    playerRepository: PlayerRepository,
    initialState: RoundInputState = RoundInputState(),
) : ViewModel() {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<RoundInputState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RoundInputEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<RoundInputEffect> = _effects.asSharedFlow()

    val game =
        gameRepository.game.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = Game.DEFAULT,
        )

    val players =
        playerRepository.players.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = DEFAULT_PLAYERS,
        )

    fun onAction(action: RoundInputAction) {
        when (action) {
            is RoundInputAction.SetRoundType -> {
                setRoundType(action)
            }

            is RoundInputAction.SetSlams -> {
                setSlams(action)
            }

            is RoundInputAction.SetBidAchieved -> {
                setBidAchieved(action)
            }

            is RoundInputAction.PreviousScreen -> {
                navigateToPreviousScreen()
            }

            is RoundInputAction.SetPlayerSelected -> {
                setPlayerSelected(
                    playerId = action.playerId,
                    selected = action.selected,
                )
            }

            is RoundInputAction.ConfirmPlayers -> {
                confirmPlayers()
            }
        }
    }

    private fun setPlayerSelected(
        playerId: PlayerId,
        selected: Boolean,
    ) {
        _state.update { oldState ->
            requireNotNull(oldState.roundType)

            val singlePlayer = oldState.roundType.singlePlayer

            val newPlayers =
                when (selected) {
                    true -> if (singlePlayer) persistentSetOf(playerId) else oldState.players + playerId
                    false -> oldState.players - playerId
                }

            if (singlePlayer && selected) {
                advanceFromPlayersScreen(oldState.roundType)
            }

            oldState.copy(players = newPlayers)
        }
    }

    private fun setRoundType(action: RoundInputAction.SetRoundType) {
        _state.update { oldState ->
            val singlePlayer = action.roundType.singlePlayer
            // Re-selecting the pre-filled type (as the edit flow does to advance) keeps the
            // downstream input; a different type invalidates it.
            if (oldState.roundType == action.roundType) {
                oldState
            } else {
                oldState.copy(
                    roundType = action.roundType,
                    players =
                        if (singlePlayer != oldState.roundType?.singlePlayer) {
                            persistentSetOf()
                        } else {
                            oldState.players
                        },
                    slams = null,
                    bidAchieved = null,
                )
            }
        }

        when (action.roundType) {
            Pass -> _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))

            Regular,
            Abandonce,
            AbandonceInTrump,
            Misere,
            Treble,
            OpenMisere,
            SoloSlim,
            -> _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS))
        }
    }

    private fun confirmPlayers() {
        val roundType = _state.value.roundType
        requireNotNull(roundType)
        advanceFromPlayersScreen(roundType = roundType)
    }

    private fun advanceFromPlayersScreen(roundType: RoundType) {
        when (roundType.winCondition) {
            WinCondition.SLAMS -> {
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS))
            }

            WinCondition.BID_ACHIEVED -> {
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED))
            }

            WinCondition.NONE -> {
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
            }
        }
    }

    private fun setSlams(action: RoundInputAction.SetSlams) {
        _state.update { it.copy(slams = action.slams) }

        _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
    }

    private fun setBidAchieved(action: RoundInputAction.SetBidAchieved) {
        _state.update { it.copy(bidAchieved = action.bidAchieved) }

        _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
    }

    private fun navigateToPreviousScreen() {
        _effects.tryEmit(RoundInputEffect.PreviousScreen)
    }
}
