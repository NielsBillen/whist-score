package be.niels.billen.whistscore.feature.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import be.niels.billen.whistscore.feature.core.Round
import be.niels.billen.whistscore.feature.core.icons.Clubs
import be.niels.billen.whistscore.feature.core.icons.Pencil
import be.niels.billen.whistscore.feature.editplayers.EditPlayersView
import be.niels.billen.whistscore.feature.overview.Overview
import be.niels.billen.whistscore.feature.roundinput.RoundInputState
import be.niels.billen.whistscore.feature.roundinput.RoundInputView
import be.niels.billen.whistscore.feature.roundinput.RoundInputViewModel
import be.niels.billen.whistscore.feature.roundinput.slideTransition
import be.niels.billen.whistscore.feature.ui.AppShell
import be.niels.billen.whistscore.feature.ui.IconButton
import be.niels.billen.whistscore.feature.ui.UiTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun App(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel = koinViewModel(),
) {
    UiTheme {
        val backStack = remember { mutableStateListOf<AppNavigation>(AppNavigation.OverviewRoute) }

        AppShell(
            title = "Whist score",
            appIcon = Clubs,
            modifier = modifier.fillMaxSize(),
            actions = {
                IconButton(
                    onClick = {
                        if (backStack.lastOrNull() != AppNavigation.EditPlayersRoute) {
                            backStack.add(AppNavigation.EditPlayersRoute)
                        }
                    },
                    icon = Pencil,
                    contentDescription = "Edit players",
                )
            },
        ) {
            NavDisplay(
                modifier = Modifier.fillMaxSize(),
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                transitionSpec = slideTransition(1),
                popTransitionSpec = slideTransition(-1),
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                entryProvider = { key ->
                    when (key) {
                        is AppNavigation.OverviewRoute -> {
                            NavEntry(key) {
                                OverviewRoute(viewModel = viewModel, backStack = backStack)
                            }
                        }

                        is AppNavigation.RoundInputRoute -> {
                            NavEntry(key) {
                                RoundInputRoute(viewModel = viewModel, index = key.index, backStack = backStack)
                            }
                        }

                        is AppNavigation.EditPlayersRoute -> {
                            NavEntry(key) {
                                EditPlayersRoute(backStack = backStack)
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun OverviewRoute(
    viewModel: AppViewModel,
    backStack: MutableList<AppNavigation>,
) {
    Overview(
        onResetGame = { viewModel.onAction(AppAction.ResetGame) },
        onAddRound = {
            if (backStack.last() != AppNavigation.RoundInputRoute(null)) {
                backStack.add(AppNavigation.RoundInputRoute(null))
            }
        },
        onEditRound = { index ->
            if (backStack.last() != AppNavigation.RoundInputRoute(index)) {
                backStack.add(AppNavigation.RoundInputRoute(index))
            }
        },
    )
}

@Composable
private fun RoundInputRoute(
    viewModel: AppViewModel,
    index: Int?,
    backStack: MutableList<AppNavigation>,
) {
    val game by viewModel.game.collectAsState()
    val initialRound = index?.let { game.rounds.getOrNull(it) }

    val vm: RoundInputViewModel =
        koinViewModel(
            key = "round-input-$index-$initialRound",
        ) {
            parametersOf(RoundInputState.from(initialRound))
        }

    RoundInputView(
        onCancel = { backStack.back() },
        onDelete =
            if (index != null) {
                {
                    viewModel.onAction(AppAction.DeleteRound(index))
                    backStack.back()
                }
            } else {
                null
            },
        onSave = { round ->
            if (index != null) {
                viewModel.onAction(AppAction.UpdateRound(index, round))
            } else {
                viewModel.onAction(AppAction.AddRound(round))
            }
            backStack.back()
        },
        initialRound = initialRound,
        viewModel = vm,
    )
}

@Composable
private fun EditPlayersRoute(backStack: MutableList<AppNavigation>) {
    EditPlayersView(
        onSave = { backStack.back() },
    )
}

private fun MutableList<AppNavigation>.back() =
    apply {
        when {
            size > 1 -> removeLastOrNull()
            else -> Unit
        }
    }
