package com.example.androidcourse.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
                ReactorListScreen(
                    state = vm.uiState,
                    onItemClick = { id ->
                        val target = ReactorDetailRoute(id)
                        if (backStack.lastOrNull() != target) {
                            backStack.add(target)
                        }
                    },
                    onAdd = vm::addReactor,
                    onDelete = vm::removeReactor,
                    onRetryWeather = vm::loadWeather,
                    onFilterSelect = vm::selectFilter,
                    onSortSelect = vm::selectSort,
                    onTogglePriority = vm::togglePriority,
                    onDemoModeSelect = vm::selectDemoMode
                )
            }

            entry<ReactorDetailRoute> { key ->
                val vm = hiltViewModel<ReactorDetailViewModel, ReactorDetailViewModel.Factory>(
                    creationCallback = { it.create(key) }
                )
                val detailState = vm.uiState
                val reactor = detailState.reactor
                when {
                    detailState.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    reactor != null -> {
                        ReactorDetailScreen(
                            state = reactor,
                            coolingPower = detailState.coolingPower,
                            fuelDonors = detailState.fuelDonors,
                            onGenerate = vm::generatePower,
                            onCoolDown = vm::coolDown,
                            onRefuel = vm::refuel,
                            onRepair = vm::repair,
                            onTransferFuelFrom = vm::transferFuelFrom,
                            onReset = vm::reset,
                            onTogglePriority = vm::togglePriority,
                            onBack = ::goBack
                        )
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("Генератор не найден")
                            Button(onClick = ::goBack) { Text("Назад") }
                        }
                    }
                }
            }
        }
    )
}