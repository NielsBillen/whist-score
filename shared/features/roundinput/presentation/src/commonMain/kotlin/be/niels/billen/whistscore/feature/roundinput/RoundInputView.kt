package be.niels.billen.whistscore.feature.roundinput

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.ui.ButtonVariant
import be.niels.billen.whistscore.feature.ui.Style
import be.niels.billen.whistscore.feature.ui.TextButton
import kotlinx.coroutines.flow.SharedFlow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RoundInputView(
    onCancel: () -> Unit,
    onSave: (Round) -> Unit,
    onDelete: (() -> Unit)? = null,
    initialRound: Round? = null,
    viewModel: RoundInputViewModel? = null,
) {
    // When the route doesn't hand us a VM, fall back to a Koin-managed one: the key is the
    // round being edited (null for add), so each distinct round gets its own instance.
    val vm =
        viewModel ?: koinViewModel(
            key = "round-input-$initialRound",
        ) {
            parametersOf(RoundInputState.from(initialRound))
        }

    RoundInputView(
        actions = RoundInputActions(onCancel = onCancel, onSave = onSave, onDelete = onDelete),
        onAction = vm::onAction,
        initialRound = initialRound,
        viewModel = vm,
    )
}

@Composable
internal fun RoundInputView(
    actions: RoundInputActions,
    onAction: (RoundInputAction) -> Unit,
    viewModel: RoundInputViewModel,
    modifier: Modifier = Modifier,
    initialRound: Round? = null,
) {
    val state by viewModel.state.collectAsState()

    // Keyed on the pre-filled round so the back stack re-seeds once the game flow has
    // resolved initialRound. The VM is keyed on the same round (App.kt), so when the
    // seed re-runs on that re-creation the VM is already pre-filled; seeding from its
    // state (the single source of truth for the flow) is correct and also covers the
    // incomplete pre-filled states the tests construct directly.
    key(initialRound) {
        val backStack =
            remember {
                val list = mutableStateListOf<RoundInputScreen>()
                list.addAll(viewModel.state.value.screenHistory)
                list
            }

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Style.Dimensions.paddingMedium),
        ) {
            RoundInputScreens(
                onAction = onAction,
                effects = viewModel.effects,
                backStack = backStack,
                viewModel = viewModel,
                modifier = Modifier.weight(1f),
            )

            backStack.lastOrNull()?.let { screen ->
                ButtonRow(
                    screen = screen,
                    actions =
                        ButtonRowActions(
                            onBack = {
                                when (screen) {
                                    RoundInputScreen.SELECT_ROUND_TYPE -> actions.onCancel()
                                    else -> if (backStack.isNotEmpty()) backStack.removeLast()
                                }
                            },
                            onSave = { state.round?.let(actions.onSave) },
                            onDelete = actions.onDelete,
                        ),
                    state = state,
                    onAction = onAction,
                )
            }
        }
    }
}

private val screenModifier =
    Modifier.padding(
        start = Style.Dimensions.paddingSmall,
        end = Style.Dimensions.paddingSmall,
        top = Style.Dimensions.paddingSmall,
    )

@Composable
private fun RoundInputScreens(
    onAction: (RoundInputAction) -> Unit,
    effects: SharedFlow<RoundInputEffect>,
    backStack: SnapshotStateList<RoundInputScreen>,
    viewModel: RoundInputViewModel,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is RoundInputEffect.NextScreen -> backStack.add(effect.screen)
                RoundInputEffect.PreviousScreen -> if (!backStack.isEmpty()) backStack.removeLastOrNull()
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        contentAlignment = Alignment.Center,
        entryProvider = { key -> screenEntry(key, onAction, viewModel) },
        transitionSpec = slideTransition(1),
        popTransitionSpec = slideTransition(-1),
    )
}

private fun screenEntry(
    key: RoundInputScreen,
    onAction: (RoundInputAction) -> Unit,
    viewModel: RoundInputViewModel,
): NavEntry<RoundInputScreen> =
    NavEntry(key) {
        when (key) {
            RoundInputScreen.SELECT_ROUND_TYPE -> {
                RoundTypeInputScreen(
                    modifier = screenModifier,
                    onRoundTypeChange = { type -> onAction(RoundInputAction.SetRoundType(type)) },
                    viewModel = viewModel,
                )
            }

            RoundInputScreen.SELECT_PLAYERS -> {
                PlayerSelectionScreen(
                    modifier = screenModifier,
                    onSelectionChange = { id, selected ->
                        onAction(
                            RoundInputAction.SetPlayerSelected(
                                playerId = id,
                                selected = selected,
                            ),
                        )
                    },
                    viewModel = viewModel,
                )
            }

            RoundInputScreen.SELECT_SLAMS -> {
                SlamInputScreen(
                    modifier = screenModifier,
                    onSlamsChange = { slams -> onAction(RoundInputAction.SetSlams(slams)) },
                    viewModel = viewModel,
                )
            }

            RoundInputScreen.SELECT_BID_ACHIEVED -> {
                BidAchievedInput(
                    modifier = screenModifier,
                    onBidAchievedChange = { achieved -> onAction(RoundInputAction.SetBidAchieved(achieved)) },
                    viewModel = viewModel,
                )
            }

            RoundInputScreen.SUMMARY -> {
                SummaryScreen(
                    modifier = screenModifier,
                    viewModel = viewModel,
                )
            }
        }
    }

private data class ButtonRowActions(
    val onBack: () -> Unit,
    val onSave: () -> Unit,
    val onDelete: (() -> Unit)?,
)

@Composable
private fun ButtonRow(
    screen: RoundInputScreen,
    actions: ButtonRowActions,
    state: RoundInputState,
    onAction: (RoundInputAction) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = Style.Dimensions.paddingSmall,
                    end = Style.Dimensions.paddingSmall,
                    bottom = Style.Dimensions.paddingSmall,
                ).fillMaxWidth()
                .requiredWidthIn(max = 800.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            text = "Back",
            variant = ButtonVariant.Secondary,
            modifier = Modifier.widthIn(min = 96.dp),
            onClick = actions.onBack,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(Style.Dimensions.paddingSmall)) {
            when (screen) {
                RoundInputScreen.SUMMARY -> {
                    actions.onDelete?.let {
                        TextButton(
                            text = "Delete",
                            variant = ButtonVariant.Destructive,
                            modifier = Modifier.widthIn(min = 96.dp),
                            onClick = it,
                        )
                    }

                    SaveButton(onClick = actions.onSave)
                }

                RoundInputScreen.SELECT_PLAYERS -> {
                    if (state.roundType?.singlePlayer != true) {
                        NextButton(
                            enabled = state.players.isNotEmpty(),
                            onClick = { onAction(RoundInputAction.ConfirmPlayers) },
                        )
                    }
                }

                RoundInputScreen.SELECT_ROUND_TYPE,
                RoundInputScreen.SELECT_SLAMS,
                RoundInputScreen.SELECT_BID_ACHIEVED,
                -> {}
            }
        }
    }
}

@Composable
private fun NextButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        text = "Next",
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.widthIn(min = 96.dp),
        variant = ButtonVariant.Secondary,
    )
}

@Composable
private fun SaveButton(onClick: () -> Unit) {
    TextButton(
        text = "Save",
        onClick = onClick,
        modifier = Modifier.widthIn(min = 96.dp),
        variant = ButtonVariant.Primary,
    )
}
