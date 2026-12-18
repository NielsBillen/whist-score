package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import be.niels.billen.whistscore.feature.ui.SelectableCard
import be.niels.billen.whistscore.feature.ui.SelectableCardState
import be.niels.billen.whistscore.feature.ui.Style
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BidAchievedInput(
    onBidAchievedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snapshot: RoundInputState.SelectBidAchieved? = null,
    viewModel: RoundInputViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    // Live state while this screen is current; the recorded snapshot once it is leaving, so the
    // outgoing screen keeps its content while the transition animates.
    val current = (state as? RoundInputState.SelectBidAchieved) ?: snapshot

    if (current != null) {
        BidAchievedInput(
            bidAchieved = current.bidAchieved,
            onBidAchievedChange = onBidAchievedChange,
            modifier = modifier,
        )
    }
}

@Composable
internal fun BidAchievedInput(
    bidAchieved: Boolean?,
    onBidAchievedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    RoundInputPanel(
        title = "Bid Achieved",
        description = "Choose whether the player achieved the bid",
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Style.Dimensions.paddingLarge),
        ) {
            SelectableCard(
                state = SelectableCardState(selected = bidAchieved == true),
                onClick = { onBidAchievedChange(true) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Yes",
                    modifier = Modifier.padding(Style.Dimensions.paddingLarge).align(Alignment.Center),
                )
            }

            SelectableCard(
                state = SelectableCardState(selected = bidAchieved == false),
                onClick = { onBidAchievedChange(false) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No",
                    modifier = Modifier.padding(Style.Dimensions.paddingLarge).align(Alignment.Center),
                )
            }
        }
    }
}
