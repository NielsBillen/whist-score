package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import be.niels.billen.whistscore.feature.core.Player
import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Players
import be.niels.billen.whistscore.feature.core.RoundType
import be.niels.billen.whistscore.feature.game.Game
import be.niels.billen.whistscore.feature.ui.SelectableCard
import be.niels.billen.whistscore.feature.ui.SelectableCardState
import be.niels.billen.whistscore.feature.ui.Style
import kotlinx.collections.immutable.PersistentSet
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlayerSelectionScreen(
    onSelectionChange: (PlayerId, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snapshot: RoundInputState.SelectPlayers? = null,
    viewModel: RoundInputViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val game by viewModel.game.collectAsState()
    val players by viewModel.players.collectAsState()
    // Live state while this screen is current; the recorded snapshot once it is leaving, so the
    // outgoing screen keeps its content while the transition animates.
    val current = (state as? RoundInputState.SelectPlayers) ?: snapshot

    if (current != null) {
        PlayerSelectionScreen(
            game = game,
            players = players,
            selection = current,
            onSelectionChange = onSelectionChange,
            modifier = modifier,
        )
    }
}

@Composable
internal fun PlayerSelectionScreen(
    game: Game,
    players: Players,
    selection: RoundInputState.SelectPlayers,
    onSelectionChange: (PlayerId, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val roundType = selection.roundType

    RoundInputPanel(
        title = "Select players",
        description =
            when (roundType) {
                RoundType.Pass -> "Everyone passed"

                RoundType.Regular -> "Select one or two players"

                RoundType.AbandonceInTrump,
                RoundType.Misere,
                RoundType.OpenMisere,
                RoundType.SoloSlim,
                RoundType.Abandonce,
                -> "Select the player"

                RoundType.Treble -> "Select the player with three aces and the player with the last ace"
            },
        modifier = modifier,
    ) {
        if (roundType.singlePlayer) {
            SinglePlayerChoice(
                game = game,
                players = players,
                selectedPlayers = selection.players,
                onSelection = { onSelectionChange(it, true) },
            )
        } else {
            MultiPlayerChoice(
                game = game,
                players = players,
                selectedPlayers = selection.players,
                onSelectionChange = onSelectionChange,
            )
        }
    }
}

@Composable
private fun MultiPlayerChoice(
    game: Game,
    players: Players,
    selectedPlayers: PersistentSet<PlayerId>,
    onSelectionChange: (PlayerId, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Style.Dimensions.paddingLarge),
    ) {
        game.order.forEach { playerId ->
            val player = players[playerId] ?: return@forEach
            val checked = playerId in selectedPlayers
            val enabled = checked || selectedPlayers.size < 2

            PlayerCheckBox(
                playerId = playerId,
                player = player,
                selected = checked,
                enabled = enabled,
                onSelectionChange = onSelectionChange,
            )
        }
    }
}

@Composable
private fun PlayerCheckBox(
    playerId: PlayerId,
    player: Player,
    selected: Boolean,
    enabled: Boolean,
    onSelectionChange: (PlayerId, Boolean) -> Unit,
) {
    SelectableCard(
        state = SelectableCardState(selected = selected, enabled = enabled, role = Role.Checkbox),
        onClick = { onSelectionChange(playerId, !selected) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = player.name,
            modifier = Modifier.padding(Style.Dimensions.paddingLarge),
        )
    }
}

@Composable
private fun SinglePlayerChoice(
    game: Game,
    players: Players,
    selectedPlayers: PersistentSet<PlayerId>,
    onSelection: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Style.Dimensions.paddingLarge),
    ) {
        game.order.forEach { playerId ->
            val player = players[playerId] ?: return@forEach
            PlayerRadioButton(
                playerId = playerId,
                player = player,
                selected = playerId in selectedPlayers,
                onSelection = onSelection,
            )
        }
    }
}

@Composable
private fun PlayerRadioButton(
    playerId: PlayerId,
    player: Player,
    selected: Boolean,
    onSelection: (PlayerId) -> Unit,
) {
    SelectableCard(
        state = SelectableCardState(selected = selected),
        onClick = { onSelection(playerId) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = player.name,
            modifier = Modifier.padding(Style.Dimensions.paddingLarge),
        )
    }
}
