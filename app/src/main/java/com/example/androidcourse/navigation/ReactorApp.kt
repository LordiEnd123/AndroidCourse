package com.example.androidcourse.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.androidcourse.ui.ReactorDetailScreen
import com.example.androidcourse.ui.ReactorListScreen
import com.example.androidcourse.ui.ReactorViewModel
import kotlinx.serialization.Serializable

@Serializable
data object ReactorListRoute : NavKey

@Serializable
data class ReactorDetailRoute(val reactorId: Int) : NavKey

@Composable
fun ReactorApp(
    vm: ReactorViewModel,
    modifier: Modifier = Modifier
) {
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
        entryProvider = entryProvider {
            entry<ReactorListRoute> {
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
                    onRetryWeather = vm::loadWeather
                )
            }

            entry<ReactorDetailRoute> { key ->
                val reactor = vm.uiState.reactors.find { it.id == key.reactorId }
                if (reactor != null) {
                    ReactorDetailScreen(
                        state = reactor,
                        coolingPower = vm.uiState.currentCoolingPower,
                        onGenerate = { vm.generatePower(reactor.id) },
                        onCoolDown = { vm.coolDown(reactor.id) },
                        onRefuel = { vm.refuel(reactor.id) },
                        onRepair = { vm.repair(reactor.id) },
                        onReset = { vm.reset(reactor.id) },
                        onBack = ::goBack
                    )
                } else {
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
    )
}