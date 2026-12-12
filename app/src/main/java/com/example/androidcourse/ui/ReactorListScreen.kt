package com.example.androidcourse.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.androidcourse.R
import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationWeather

@Composable
fun ReactorListScreen(
    state: ReactorListUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (Int) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Int) -> Unit,
    onTogglePriority: (Int) -> Unit,
    onRetryWeather: () -> Unit,
    onFilterSelect: (ReactorFilter) -> Unit,
    onSortSelect: (ReactorSort) -> Unit,
    onDemoModeSelect: (DemoWeatherMode) -> Unit,
    onMessageShown: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message?.id) {
        val msg = state.message ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(msg.text)
        } finally {
            onMessageShown(msg.id)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 72.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Управление генераторами", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    StationSummaryCard(
                        summary = state.summary,
                        shownCount = state.reactors.size
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    WeatherStatusCard(
                        weather = state.cachedWeather,
                        lastUpdatedLabel = state.lastUpdatedLabel,
                        refreshStatus = state.refreshStatus,
                        onRefresh = onRetryWeather
                    )

                    if (state.isTestMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        DemoModeBar(
                            selected = state.demoWeatherMode,
                            onSelect = onDemoModeSelect
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        label = { Text("Поиск по названию (SQL)") },
                        placeholder = { Text("Например, Генератор 12") },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                TextButton(onClick = { onSearchQueryChange("") }) {
                                    Text("✕")
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Фильтр (SQL):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        ReactorFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.selectedFilter == filter,
                                onClick = { onFilterSelect(filter) },
                                label = { Text(filter.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Text(text = "Сортировка (SQL):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        ReactorSort.entries.forEach { sort ->
                            FilterChip(
                                selected = state.selectedSort == sort,
                                onClick = { onSortSelect(sort) },
                                label = { Text(sort.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                        Text("+ Добавить новый генератор")
                    }
                }
            }

            if (state.reactors.isEmpty() && state.summary.totalCount > 0) {
                item(key = "empty_search") {
                    Text(
                        text = "По текущему поиску и фильтру генераторов не найдено.",
                        fontSize = 14.sp,
                        color = Color(0xFF546E7A),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            items(state.reactors, key = { it.id }) { reactor ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg(reactor)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(reactor.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.generator_img),
                            contentDescription = reactor.name,
                            modifier = Modifier
                                .size(50.dp)
                                .alpha(if (reactor.isBroken) 0.4f else 1.0f),
                            colorFilter = if (reactor.isBroken) {
                                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                            } else {
                                null
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = reactor.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = statusText(reactor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor(reactor)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Корпус: ${reactor.hull}% | Топливо: ${reactor.fuel} | Ядро: ${reactor.temperature}°C",
                                fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = { onTogglePriority(reactor.id) }) {
                            Text(
                                text = if (reactor.isPriority) "★" else "☆",
                                fontSize = 22.sp,
                                color = if (reactor.isPriority) Color(0xFFF9A825) else Color(0xFF90A4AE)
                            )
                        }
                        OutlinedButton(onClick = { onDelete(reactor.id) }) {
                            Text("Удалить", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }
}

@Composable
private fun DemoModeBar(
    selected: DemoWeatherMode,
    onSelect: (DemoWeatherMode) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "Тестовый режим сервера (demo):",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE65100)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DemoWeatherMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selected == mode,
                        onClick = { onSelect(mode) },
                        label = { Text(mode.label, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherStatusCard(
    weather: StationWeather?,
    lastUpdatedLabel: String?,
    refreshStatus: WeatherRefreshStatus,
    onRefresh: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (weather != null) {
                    Text(
                        text = "Снаружи: ${weather.temperatureC}°C • Ветер: ${weather.windSpeedKmh} км/ч",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Эффективность охлаждения: -${weather.coolingPower}°C",
                        fontSize = 12.sp,
                        color = Color(0xFF1565C0)
                    )
                    Text(
                        text = "Обновлено: ${lastUpdatedLabel ?: "только что"}",
                        fontSize = 11.sp,
                        color = Color(0xFF546E7A)
                    )
                } else {
                    Text(
                        text = "Погода не загружена • Охлаждение: штатное (-${Reactor.DEFAULT_COOLING_POWER}°C)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                when (refreshStatus) {
                    WeatherRefreshStatus.Loading -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Обновление данных с сервера...", fontSize = 11.sp, color = Color(0xFF455A64))
                        }
                    }

                    is WeatherRefreshStatus.Failed -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Нет свежих данных (${refreshStatus.message})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB71C1C)
                        )
                        if (weather != null) {
                            Text(
                                text = "Показаны последние сохранённые данные (могут быть устаревшими)",
                                fontSize = 11.sp,
                                color = Color(0xFFE65100)
                            )
                        }
                    }

                    WeatherRefreshStatus.Idle -> Unit
                }
            }

            if (refreshStatus !is WeatherRefreshStatus.Loading) {
                val showRetry = refreshStatus is WeatherRefreshStatus.Failed && refreshStatus.canRetry
                val showRefresh = refreshStatus is WeatherRefreshStatus.Idle
                if (showRetry || showRefresh) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(onClick = onRefresh) {
                        Text(if (showRetry) "Повторить" else "Обновить", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}