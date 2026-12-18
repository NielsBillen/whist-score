package be.niels.billen.whistscore.feature.roundinput

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.niels.billen.whistscore.feature.core.DEFAULT_PLAYERS
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.RoundType
import be.niels.billen.whistscore.feature.core.WinCondition
import be.niels.billen.whistscore.feature.game.Game
import be.niels.billen.whistscore.feature.game.GameRepository
import be.niels.billen.whistscore.feature.players.PlayerRepository
import kotlinx.collections.immutable.PersistentSet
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
    initialState: RoundInputState = RoundInputState.SelectRoundType(),
) : ViewModel() {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<RoundInputState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RoundInputEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<RoundInputEffect> = _effects.asSharedFlow()

    // The round being edited (null when adding). Kept so going back to the round-type screen
    // restores the pre-fill and advancing can carry the pre-filled inputs forward.
    private val initialRound: Round? = (initialState as? RoundInputState.SelectRoundType)?.prefilled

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
                setRoundType(action.roundType)
            }

            is RoundInputAction.SetPlayerSelected -> {
                setPlayerSelected(
                    playerId = action.playerId,
                    selected = action.selected,
                )
            }

            is RoundInputAction.SetSlams -> {
                setSlams(action.slams)
            }

            is RoundInputAction.SetBidAchieved -> {
                setBidAchieved(action.bidAchieved)
            }

            is RoundInputAction.ConfirmPlayers -> {
                advanceFromPlayers()
            }

            is RoundInputAction.GoBack -> {
                goBack()
            }
        }
    }

    private fun setRoundType(roundType: RoundType) {
        if (roundType == RoundType.Pass) {
            _state.update {
                RoundInputState.Summary(assembleRound(RoundType.Pass, persistentSetOf(), null, null))
            }
            _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
        } else {
            _state.update { RoundInputState.SelectPlayers(roundType, playersFor(roundType)) }
            _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_PLAYERS))
        }
    }

    // Players that ride along when the type changes: the pre-filled round's players (edit)
    // when the single-player-ness matches, otherwise none.
    private fun playersFor(roundType: RoundType): PersistentSet<PlayerId> {
        val prefilled = initialRound
        return if (prefilled != null && roundType.singlePlayer == typeOf(prefilled).singlePlayer) {
            playersOf(prefilled)
        } else {
            persistentSetOf()
        }
    }

    private fun setPlayerSelected(
        playerId: PlayerId,
        selected: Boolean,
    ) {
        val current =
            requireNotNull(_state.value as? RoundInputState.SelectPlayers) {
                "player selection requires the player-selection screen"
            }
        val roundType = current.roundType
        val singlePlayer = roundType.singlePlayer

        val newPlayers =
            when {
                selected && singlePlayer -> persistentSetOf(playerId)
                selected -> current.players + playerId
                else -> current.players - playerId
            }

        _state.update { current.copy(players = newPlayers) }

        if (selected && singlePlayer) {
            advanceFromPlayers()
        }
    }

    // Where the player selection leads, according to how the round is won.
    private fun advanceFromPlayers() {
        val current =
            requireNotNull(_state.value as? RoundInputState.SelectPlayers) {
                "advancing from the player selection requires that screen"
            }
        when (current.roundType.winCondition) {
            WinCondition.SLAMS -> {
                _state.update {
                    RoundInputState.SelectSlams(
                        roundType = current.roundType,
                        players = current.players,
                        slams = prefilledSlams(current.roundType),
                    )
                }
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_SLAMS))
            }

            WinCondition.BID_ACHIEVED -> {
                _state.update {
                    RoundInputState.SelectBidAchieved(
                        roundType = current.roundType,
                        players = current.players,
                        bidAchieved = prefilledBid(current.roundType),
                    )
                }
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SELECT_BID_ACHIEVED))
            }

            WinCondition.NONE -> {
                _state.update {
                    RoundInputState.Summary(
                        assembleRound(current.roundType, current.players, null, null),
                    )
                }
                _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
            }
        }
    }

    private fun prefilledSlams(roundType: RoundType): Int? =
        when (val prefilled = initialRound) {
            is Round.Regular -> prefilled.slams.takeIf { roundType == RoundType.Regular }
            is Round.Treble -> prefilled.slams.takeIf { roundType == RoundType.Treble }
            else -> null
        }

    private fun prefilledBid(roundType: RoundType): Boolean? {
        val prefilled = initialRound as? Round.SinglePlayerRound ?: return null
        return prefilled.playerWon.takeIf { typeOf(prefilled) == roundType }
    }

    private fun setSlams(slams: Int) {
        val current =
            requireNotNull(_state.value as? RoundInputState.SelectSlams) {
                "choosing slams requires the slam-selection screen"
            }
        _state.update {
            RoundInputState.Summary(assembleRound(current.roundType, current.players, slams, null))
        }
        _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
    }

    private fun setBidAchieved(bidAchieved: Boolean) {
        val current =
            requireNotNull(_state.value as? RoundInputState.SelectBidAchieved) {
                "choosing the bid outcome requires the bid-achieved screen"
            }
        _state.update {
            RoundInputState.Summary(assembleRound(current.roundType, current.players, null, bidAchieved))
        }
        _effects.tryEmit(RoundInputEffect.NextScreen(RoundInputScreen.SUMMARY))
    }

    private fun goBack() {
        _state.update { old ->
            when (old) {
                is RoundInputState.SelectRoundType -> {
                    old
                }

                is RoundInputState.SelectPlayers -> {
                    RoundInputState.SelectRoundType(prefilled = initialRound)
                }

                is RoundInputState.SelectSlams -> {
                    RoundInputState.SelectPlayers(old.roundType, old.players)
                }

                is RoundInputState.SelectBidAchieved -> {
                    RoundInputState.SelectPlayers(old.roundType, old.players)
                }

                is RoundInputState.Summary -> {
                    backFromSummary(old.round)
                }
            }
        }
    }

    private fun backFromSummary(round: Round): RoundInputState =
        when (round) {
            is Round.PassRound -> {
                RoundInputState.SelectRoundType(prefilled = initialRound)
            }

            is Round.Regular -> {
                RoundInputState.SelectSlams(RoundType.Regular, round.playerIds, round.slams)
            }

            is Round.Treble -> {
                RoundInputState.SelectSlams(RoundType.Treble, round.playerIds, round.slams)
            }

            is Round.Abandonce -> {
                RoundInputState.SelectBidAchieved(
                    RoundType.Abandonce,
                    persistentSetOf(round.playerId),
                    round.playerWon,
                )
            }

            is Round.AbandonceInTrump -> {
                RoundInputState.SelectBidAchieved(
                    RoundType.AbandonceInTrump,
                    persistentSetOf(round.playerId),
                    round.playerWon,
                )
            }

            is Round.Misere -> {
                RoundInputState.SelectBidAchieved(
                    RoundType.Misere,
                    persistentSetOf(round.playerId),
                    round.playerWon,
                )
            }

            is Round.OpenMisere -> {
                RoundInputState.SelectBidAchieved(
                    RoundType.OpenMisere,
                    persistentSetOf(round.playerId),
                    round.playerWon,
                )
            }

            is Round.SoloSlim -> {
                RoundInputState.SelectBidAchieved(
                    RoundType.SoloSlim,
                    persistentSetOf(round.playerId),
                    round.playerWon,
                )
            }
        }
}
