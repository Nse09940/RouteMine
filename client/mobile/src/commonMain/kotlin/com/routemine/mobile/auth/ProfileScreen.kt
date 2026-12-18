package com.routemine.mobile.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun ProfileScreen(model: ProfileViewModel, back: () -> Unit, logout: () -> Unit) {
    val account by model.profile.collectAsStateWithLifecycle()
    val stats by model.stats.collectAsStateWithLifecycle()
    val request by model.request.collectAsStateWithLifecycle()
    LaunchedEffect(model) { model.load() }
    val courier = account.role == "COURIER"
    Page("Профиль", request, back, reload = model::load, compactHeader = true) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Avatar(account.name ?: account.username, large = true)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Title(account.name ?: account.username)
                        Note(if (courier) "Курьер · @${account.username}" else "Диспетчер")
                    }
                }
                if (courier) {
                    HorizontalDivider()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        account.shiftOpen?.let {
                            Badge(if (it) "На смене" else "Смена закрыта", tint = if (it) Green else Muted)
                        }
                        account.maxWeightGrams?.let { Badge("До ${weight(it)}") }
                    }
                }
            }
        }
        item { Title("За всё время") }
        val numbers = stats
        if (numbers == null) {
            item { Note(if (request.error == null) "Загружаем статистику…" else "Статистика недоступна") }
        } else {
            val metrics = if (courier) listOf(
                "Доставлено заказов" to numbers.delivered,
                "Возвращено заказов" to numbers.returned,
                "Завершено маршрутов" to numbers.completedRoutes,
            ) else listOf("Создано заказов" to numbers.created, "Назначено заказов" to numbers.assigned)
            item { ProfileMetrics(metrics) }
        }
        item {
            ConfirmAction("Выйти", "Выйти из аккаунта? Несохранённые данные будут удалены.", destructive = true, onConfirm = logout)
        }
    }
}

@Composable
internal fun ProfileMetrics(metrics: List<Pair<String, Long?>>) {
    if (Wide.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            metrics.forEach { (label, number) ->
                Panel(Modifier.weight(1f)) { Metric(number); Note(label) }
            }
        }
    } else {
        Panel {
            metrics.forEachIndexed { index, (label, number) ->
                if (index > 0) HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Note(label) }
                    Metric(number)
                }
            }
        }
    }
}

@Composable
private fun Metric(number: Long?) {
    Text(number?.toString() ?: "—", color = PressedBlue, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
}
