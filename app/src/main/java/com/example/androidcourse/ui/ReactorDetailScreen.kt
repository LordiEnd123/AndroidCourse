package com.example.androidcourse.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.androidcourse.R
import com.example.androidcourse.model.Reactor

@Composable
fun ReactorDetailScreen(
    uiState: ReactorDetailUiState,
    onGenerate: () -> Unit,
    onCoolDown: () -> Unit,
    onRefuel: () -> Unit,
    onRepair: () -> Unit,
    onTogglePriority: () -> Unit,
    onTransferFuelFrom: (Int) -> Unit,
    onReset: () -> Unit,
    onMessageShown: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDonorDialog by rememberSaveable { mutableStateOf(false) }
    val currentReactor = (uiState.content as? ReactorDetailContent.Found)?.reactor
    val canShowDonorDialog = currentReactor?.canReceiveFuel == true && uiState.fuelDonors.isNotEmpty()

    LaunchedEffect(canShowDonorDialog) {
        if (!canShowDonorDialog) {
            showDonorDialog = false
        }
    }

    LaunchedEffect(uiState.message?.id) {
        val msg = uiState.message ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(msg.text)
        } finally {
            onMessageShown(msg.id)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Text("← К списку")
            }
            Spacer(modifier = Modifier.height(8.dp))

            StationSummaryCard(summary = uiState.summary)
            Spacer(modifier = Modifier.height(12.dp))

            when (val content = uiState.content) {
                ReactorDetailContent.Loading -> {
                    Spacer(modifier = Modifier.height(32.dp))
                    CircularProgressIndicator()
                }

                ReactorDetailContent.Deleted -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Запись больше не существует",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB71C1C),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Этот генератор был удалён из базы данных.",
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onBack) {
                                Text("Вернуться к списку")
                            }
                        }
                    }
                }

                is ReactorDetailContent.Found -> {
                    val state = content.reactor
                    val transferCap = minOf(
                        Reactor.FUEL_TRANSFER_AMOUNT,
                        (state.maxFuel - state.fuel).coerceAtLeast(0)
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg(state)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.generator_img),
                                contentDescription = state.name,
                                modifier = Modifier
                                    .size(130.dp)
                                    .alpha(if (state.isBroken) 0.4f else 1.0f),
                                colorFilter = if (state.isBroken) {
                                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                } else {
                                    null
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = state.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = statusText(state),
                                fontWeight = FontWeight.Medium,
                                color = statusColor(state),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Выработано: ${state.totalEnergy} МВт·ч", fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(onClick = onTogglePriority) {
                                Text(if (state.isPriority) "★ Приоритетный генератор" else "☆ Сделать приоритетным")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Корпус: ${state.hull} / ${state.maxHull}%")
                    LinearProgressIndicator(
                        progress = { state.hull.toFloat() / state.maxHull },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Топливо: ${state.fuel} / ${state.maxFuel} ед.")
                    LinearProgressIndicator(
                        progress = { state.fuel.toFloat() / state.maxFuel },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Температура ядра: ${state.temperature}°C (макс. ${state.maxTemp}°C)")
                    LinearProgressIndicator(
                        progress = { state.temperature.toFloat() / state.maxTemp },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onGenerate, enabled = state.canGenerate, modifier = Modifier.weight(1f)) {
                            Text("Форсаж")
                        }
                        Button(onClick = onCoolDown, enabled = state.canCoolDown, modifier = Modifier.weight(1f)) {
                            Text("Охладить (-${uiState.coolingPower}°C)")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onRefuel, enabled = state.canRefuel, modifier = Modifier.weight(1f)) {
                            Text("Заправить")
                        }
                        Button(onClick = onRepair, enabled = state.canRepair, modifier = Modifier.weight(1f)) {
                            Text("Ремонт")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showDonorDialog = true },
                        enabled = state.canReceiveFuel && uiState.fuelDonors.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (transferCap > 0) "Перекачать топливо (+$transferCap ед. от другого)"
                            else "Перекачать топливо (бак полон)"
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.isBroken) "Перезапустить генератор" else "Сбросить настройки")
                    }

                    if (showDonorDialog && canShowDonorDialog) {
                        AlertDialog(
                            onDismissRequest = { showDonorDialog = false },
                            title = { Text("Выберите генератор-донор") },
                            text = {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.heightIn(max = 320.dp)
                                ) {
                                    items(uiState.fuelDonors, key = { it.id }) { donor ->
                                        val amount = donor.transferAmountTo(state)
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onTransferFuelFrom(donor.id)
                                                    showDonorDialog = false
                                                }
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(text = donor.name, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "Топливо: ${donor.fuel}/${donor.maxFuel} ед. (отдаст $amount ед.)",
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showDonorDialog = false }) {
                                    Text("Отмена")
                                }
                            }
                        )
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