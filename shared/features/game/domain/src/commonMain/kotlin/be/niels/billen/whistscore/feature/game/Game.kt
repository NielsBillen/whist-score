package be.niels.billen.whistscore.feature.game

import androidx.compose.runtime.Immutable
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.rounds.Rounds
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class Game(
    val rounds: Rounds = Rounds.EMPTY,
    val order: PersistentList<PlayerId> = DEFAULT_ORDER,
) {
    init {
        require(order.toSet().size == 4) { "Each game must have 4 players" }
    }

    fun hasRounds() = rounds.isNotEmpty()

    fun clearRounds() = copy(rounds = Rounds.EMPTY)

    operator fun plus(round: Round) = copy(rounds = rounds + round)

    fun removeAt(index: Int): Game {
        if (index in rounds.indices) {
            return copy(rounds = rounds.removeAt(index))
        }
        return this
    }

    fun withRoundAt(
        index: Int,
        round: Round,
    ): Game =
        if (index in rounds.indices) {
            copy(rounds = rounds.withAt(index, round))
        } else {
            this
        }

    fun score(playerId: PlayerId) = rounds.score(playerId)

    // Points the round would contribute if appended to this game, i.e. scored against the
    // last existing round's multiplier.
    fun pointsForAdding(
        round: Round,
        playerId: PlayerId,
    ): Int {
        val next = rounds + round
        return next.points(rounds.size, playerId)
    }

    companion object {
        val DEFAULT_ORDER =
            persistentListOf(
                PlayerId.Player1,
                PlayerId.Player2,
                PlayerId.Player3,
                PlayerId.Player4,
            )

        val DEFAULT = Game()
    }
}
