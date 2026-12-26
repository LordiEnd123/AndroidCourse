package com.example.androidcourse.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.StationSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun statusText(reactor: Reactor): String = when {
    reactor.isBroken -> "Авария: Разрушен"
    reactor.isOverheated && reactor.isLowFuel -> "Перегрев • Мало топлива"
    reactor.isOverheated -> "Перегрев"
    reactor.isLowFuel -> "Мало топлива"
    else -> "Штатный режим"
}

fun statusColor(reactor: Reactor): Color = when {
    reactor.isBroken -> Color(0xFFB71C1C)
    reactor.isOverheated -> Color(0xFFD84315)
    reactor.isLowFuel -> Color(0xFFE65100)
    else -> Color(0xFF2E7D32)
}

fun cardBg(reactor: Reactor): Color = when {
    reactor.isBroken -> Color(0xFFE0E0E0)
    reactor.isOverheated -> Color(0xFFFFCCBC)
    reactor.isLowFuel -> Color(0xFFFFF9C4)
    else -> Color(0xFFE8F5E9)
}

@Composable
fun StationSummaryCard(
    summary: StationSummary,
    shownCount: Int? = null,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = "Сводка станции",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4527A0)
            )
            val shownPart = if (shownCount != null) " | Показано: $shownCount" else ""
            Text(
                text = "Готовы: ${summary.activeCount} из ${summary.totalCount}$shownPart | Энергия: ${summary.totalEnergy} МВт·ч",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

fun formatRelativeTime(updatedAtMillis: Long, nowMillis: Long): String {
    val diffMs = (nowMillis - updatedAtMillis).coerceAtLeast(0L)
    val diffMinutes = diffMs / 60_000L
    if (diffMinutes < 1L) return "только что"
    if (diffMinutes < 60L) return "$diffMinutes мин назад"

    val updatedCal = Calendar.getInstance().apply { timeInMillis = updatedAtMillis }
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val yesterdayCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }

    val isSameDay = updatedCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
            updatedCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    val isYesterday = updatedCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
            updatedCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)

    return when {
        isSameDay -> "${diffMinutes / 60L} ч назад"
        isYesterday -> "вчера"
        else -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(updatedAtMillis))
    }
}