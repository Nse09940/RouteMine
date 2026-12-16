package com.routemine.mobile.routes

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.ui.*

@Composable
internal fun Stops(route: RoutePlan, orders: Map<String, Delivery>, completed: Int = 0) {
    Panel {
        Title("Остановки · ${route.totalDistanceMeters} м")
        route.stops.sortedBy { it.position }.forEachIndexed { index, stop ->
            if (index > 0) HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Badge(if (index < completed) "✓" else stop.position.toString(), index == completed)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val action = if (stop.isPickup) "Забрать" else "Вручить"
                    val order = orders[stop.deliveryId]
                    Text("$action · ${order?.description ?: stop.deliveryId.take(8)}")
                    Note("${stop.location.label}  ·  ${stop.distanceFromPreviousMeters} м")
                    if (order?.status == "CANCELLED") Note("Заказ отменён")
                }
            }
        }
    }
}
