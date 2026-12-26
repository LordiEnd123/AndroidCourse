package com.example.androidcourse.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.androidcourse.ui.ReactorDetailScreen
import com.example.androidcourse.ui.ReactorDetailViewModel
import com.example.androidcourse.ui.ReactorListScreen
import com.example.androidcourse.ui.ReactorListViewModel
import kotlinx.serialization.Serializable

@Serializable
data object ReactorListRoute : NavKey

@Serializable
data class ReactorDetailRoute(val reactorId: Int) : NavKey

@Composable
fun ReactorApp(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(ReactorListRoute)

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = ::goBack,
        modifier = modifier,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<ReactorListRoute> {
                val vm: ReactorListViewModel = hiltViewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current
                val context = LocalContext.current

                LaunchedEffect(vm, lifecycleOwner) {
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        vm.runAutoSyncWhileVisible()
                    }
                }

                DisposableEffect(vm, lifecycleOwner, context) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP && context.findActivity()?.isChangingConfigurations != true) {
                            vm.cancelActiveWeatherRequest()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                ReactorListScreen(
                    state = state,
                    searchQuery = vm.searchQuery,
                    onSearchQueryChange = vm::onSearchQueryChange,
                    onItemClick = { id ->
                        val target = ReactorDetailRoute(id)
                        if (backStack.lastOrNull() != target) {
                            backStack.add(target)
                        }
                    },
                    onAdd = vm::addReactor,
                    onDelete = vm::removeReactor,
                    onTogglePriority = vm::togglePriority,
                    onRetryWeather = vm::loadWeather,
                    onFilterSelect = vm::selectFilter,
                    onSortSelect = vm::selectSort,
                    onDemoModeSelect = vm::selectDemoMode,
                    onMessageShown = vm::onMessageShown
                )
            }

            entry<ReactorDetailRoute> { key ->
                val vm = hiltViewModel<ReactorDetailViewModel, ReactorDetailViewModel.Factory>(
                    creationCallback = { it.create(key) }
                )
                val detailState by vm.uiState.collectAsStateWithLifecycle()
                ReactorDetailScreen(
                    uiState = detailState,
                    onGenerate = vm::generatePower,
                    onCoolDown = vm::coolDown,
                    onRefuel = vm::refuel,
                    onRepair = vm::repair,
                    onTogglePriority = vm::togglePriority,
                    onTransferFuelFrom = vm::transferFuelFrom,
                    onReset = vm::reset,
                    onMessageShown = vm::onMessageShown,
                    onBack = ::goBack
                )
            }
        }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}