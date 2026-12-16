package com.routemine.mobile.deliveries

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun DetailsScreen(model: DeliveryViewModel, id: String, back: () -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val order by model.details.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    LaunchedEffect(id) { model.loadDetails(id) }
    Page("Заказ", state, back, reload = { model.loadDetails(id) }) {
        order?.let { item ->
            item {
                Panel {
                    Badge(statusLabel(item.status))
                    Title(item.description)
                    Note("№ ${item.number}  ·  ${item.weightGrams} г")
                    HorizontalDivider()
                    Note("Забрать")
                    Text(item.pickup.label)
                    Note("Доставить")
                    Text(item.dropoff.label)
                    HorizontalDivider()
                    Title(item.recipientName)
                    Text(item.recipientPhone)
                }
            }
            item {
                Panel {
                    Title("История заказа")
                    history.asReversed().forEach { event ->
                        Text(statusLabel(event.toStatus))
                        Note(event.occurredAt.take(19).replace('T', ' ') + " UTC")
                    }
                }
            }
            if (item.canCancel) item {
                ConfirmAction("Отменить заказ", "Отменить заказ № ${item.number} без возможности восстановления?",
                    destructive = true, enabled = !state.uncertain) { model.cancel(id) }
            }
        }
    }
}
