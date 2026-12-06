package com.example.androidcourse.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReactorListScreen(
    state: ReactorListUiState,
    onItemClick: (Int) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Int) -> Unit,
    onTogglePriority: (Int) -> Unit,
    onRetryWeather: () -> Unit,
    onFilterSelect: (ReactorFilter) -> Unit,
    onSortSelect: (ReactorSort) -> Unit,
    onDemoModeSelect: (DemoWeatherMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Управление генераторами", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Готовы: ${state.activeCount} из ${state.totalCount} | Показано: ${state.reactors.size} | Энергия: ${state.totalEnergy} МВт·ч",
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                WeatherStatusCard(
                    weatherState = state.weatherState,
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
    weatherState: WeatherUiState,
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
            when (weatherState) {
                is WeatherUiState.Loading -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Обновление погоды на станции...", fontSize = 13.sp)
                        }
                        weatherState.cached?.let { w ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Кэш: ${w.temperatureC}°C • Ветер: ${w.windSpeedKmh} км/ч • Охлаждение: -${w.coolingPower}°C (от ${formatTime(w.updatedAtMillis)})",
                                fontSize = 11.sp,
                                color = Color(0xFF455A64)
                            )
                        }
                    }
                }

                is WeatherUiState.Content -> {
                    val w = weatherState.weather
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Снаружи: ${w.temperatureC}°C • Ветер: ${w.windSpeedKmh} км/ч",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Эффективность охлаждения: -${w.coolingPower}°C",
                            fontSize = 12.sp,
                            color = Color(0xFF1565C0)
                        )
                        Text(
                            text = "Обновлено: ${formatTime(w.updatedAtMillis)}",
                            fontSize = 11.sp,
                            color = Color(0xFF546E7A)
                        )
                    }
                    OutlinedButton(onClick = onRefresh) {
                        Text("Обновить", fontSize = 11.sp)
                    }
                }

                is WeatherUiState.Error -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = weatherState.message,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB71C1C)
                        )
                        weatherState.cached?.let { w ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Офлайн-кэш (может быть устаревшим): ${w.temperatureC}°C • Ветер: ${w.windSpeedKmh} км/ч • Охлаждение: -${w.coolingPower}°C",
                                fontSize = 11.sp,
                                color = Color(0xFFE65100)
                            )
                            Text(
                                text = "Последнее обновление: ${formatTime(w.updatedAtMillis)}",
                                fontSize = 11.sp,
                                color = Color(0xFF546E7A)
                            )
                        }
                    }
                    if (weatherState.canRetry) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = onRefresh) {
                            Text("Повторить", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val formatter = SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(millis))
}