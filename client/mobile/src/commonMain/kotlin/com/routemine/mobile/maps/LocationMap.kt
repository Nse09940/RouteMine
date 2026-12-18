package com.routemine.mobile.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.routemine.mobile.deliveries.PlaceChoices
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.ui.*
import io.ktor.client.HttpClient
import kotlinx.coroutines.launch
import ovh.plrapps.mapcompose.api.*
import ovh.plrapps.mapcompose.ui.MapUI
import ovh.plrapps.mapcompose.ui.state.MapState
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun MapButton(label: String, title: String, pins: List<MapPin>) {
    if (pins.isEmpty()) return
    val open = remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { open.value = true }, shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Symbol("map", PressedBlue)
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.SemiBold)
    }
    if (open.value) LocationMap(title, { open.value = false }, pins = pins)
}

@Composable
internal fun LocationMap(
    title: String,
    close: () -> Unit,
    pins: List<MapPin> = emptyList(),
    initial: Point? = null,
    walkingPath: WalkingPath? = null,
    select: ((Point) -> Unit)? = null,
) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 920.dp).heightIn(max = 780.dp).fillMaxSize(), color = Color.White) {
            Column(Modifier.safeDrawingPadding().testTag("map-dialog").padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = close, contentPadding = PaddingValues(end = 12.dp)) {
                        Symbol("back", Blue)
                        Text("Назад")
                    }
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                MapContent(tileClient(), pins, initial, walkingPath, select = select)
            }
        }
    }
}

@Composable
internal fun ColumnScope.MapContent(
    client: HttpClient,
    pins: List<MapPin>,
    initial: Point?,
    walkingPath: WalkingPath? = null,
    select: ((Point) -> Unit)? = null,
) {
    val selected = remember(initial) { mutableStateOf(initial) }
    val failed = remember { mutableStateOf(false) }
    val loaded = remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val next = pins.firstOrNull { it.next }
    val path = walkingPath ?: remember(pins) { WalkingPath(pins.map { it.point }) }
    val walking = path.line
    val focus = remember(pins) { mutableStateOf<Point?>(null) }
    if (select != null) {
        PlaceChoices(selected.value) { point ->
            selected.value = point
            focus.value = point
        }
    } else if (pins.size > 1) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (pins.any { it.label == "С" }) Legend("Старт", Ink)
            if (pins.any { it.color == Blue }) Legend("Забор", Blue)
            if (pins.any { it.color == Dropoff }) Legend("Вручение", Dropoff)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp)
        .clip(MaterialTheme.shapes.large).background(Fog)) {
        val density = LocalDensity.current.density
        val pixelRatio = density.roundToInt().coerceIn(1, 3)
        val (centerX, centerY, zoomScale) = remember(pins, initial, walking.value, constraints, density) {
            val points = (pins.map { it.point } + walking.value).ifEmpty {
                listOf(initial ?: Point(55.751244, 37.618423))
            }.map { it.project() }
            val left = points.minOf { it.x }
            val top = points.minOf { it.y }
            val dx = points.maxOf { it.x } - left
            val dy = points.maxOf { it.y } - top
            val width = (constraints.maxWidth - 164 * density).coerceAtLeast(1f)
            val height = (constraints.maxHeight - 100 * density).coerceAtLeast(1f)
            val fit = min(width / dx, height / dy) / WORLD_SIZE
            val zoom = if (pins.isEmpty() && initial == null) 12 else 16
            Triple(left + dx / 2, top + dy / 2, min(fit, pixelRatio.toDouble() / (1 shl (MAX_ZOOM - zoom))))
        }
        val state = remember(pins, initial, walking.value, pixelRatio) {
            MapState(MAX_ZOOM + 1, WORLD_SIZE, WORLD_SIZE, workerCount = 4) {
                scroll(centerX, centerY)
                scale(zoomScale)
                magnifyingFactor(pixelRatio - 1)
            }.apply {
                addLayer(mapTiles(client) { if (it) loaded.value = true else failed.value = true })
                disableFadeIn()
                enableMouseWheelZoom()
                if (select != null) {
                    onTap { x, y ->
                        if (x in 0.0..1.0 && y in 0.0..1.0) selected.value = MapPosition(x, y).point()
                    }
                } else {
                    if (walking.value.isNotEmpty()) {
                        val path = walking.value.map { it.project() }
                        addPath("outline", width = 7.dp, color = Color.White, simplify = 0.4f) {
                            path.forEach { addPoint(it.x, it.y) }
                        }
                        addPath("walking", width = 4.dp, color = Color(0xFF2853B7), simplify = 0.4f, zIndex = 1f) {
                            path.forEach { addPoint(it.x, it.y) }
                        }
                    }
                    pins.groupBy { it.point }.values.forEachIndexed { index, group ->
                        val position = group.first().point.project()
                        addMarker("stop-$index", position.x, position.y, relativeOffset = Offset(-.5f, -.5f),
                            clickable = false, zIndex = if (group.any { it.next }) 1f else 0f) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                group.chunked(4).forEach { row ->
                                    Row(verticalAlignment = Alignment.CenterVertically) { row.forEach { Pin(it) } }
                                }
                            }
                        }
                    }
                }
            }
        }
        DisposableEffect(state) { onDispose { state.shutdown() } }
        LaunchedEffect(state, focus.value) {
            val position = focus.value?.project() ?: return@LaunchedEffect
            state.scale = density.toDouble() / (1 shl (MAX_ZOOM - 16))
            state.snapScrollTo(position.x, position.y)
            focus.value = null
        }
        if (select != null) {
            LaunchedEffect(state, selected.value) {
                val point = selected.value ?: return@LaunchedEffect
                val position = point.project()
                if (state.hasMarker("selection")) state.moveMarker("selection", position.x, position.y)
                else state.addMarker("selection", position.x, position.y, Offset(-.5f, -.5f), clickable = false) {
                    Pin(MapPin(point, "✓", Blue))
                }
            }
        }
        MapUI(Modifier.fillMaxSize().testTag("location-map"), state)
        val scope = rememberCoroutineScope()
        Column(Modifier.align(Alignment.CenterEnd).padding(8.dp)
            .shadow(4.dp, MaterialTheme.shapes.medium).background(Color.White, MaterialTheme.shapes.medium)) {
            for ((symbol, factor) in listOf("+" to 2.0, "−" to 0.5)) {
                TextButton(onClick = {
                    scope.launch {
                        state.scrollTo(state.centroidX, state.centroidY, (state.scale * factor).coerceIn(state.minScale, state.maxScale))
                    }
                }, modifier = Modifier.size(48.dp).semantics {
                    contentDescription = if (factor > 1) "Приблизить" else "Отдалить"
                }, contentPadding = PaddingValues(0.dp)) {
                    Text(symbol, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        if (!loaded.value && !failed.value) CircularProgressIndicator(Modifier.align(Alignment.Center))
        Column(Modifier.align(Alignment.TopStart)) {
            if (failed.value) {
                Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Карта загрузилась не полностью", Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = {
                        failed.value = false
                        loaded.value = false
                        state.reloadTiles()
                    }) { Text("Повторить") }
                }
            }
            if (pins.size > 1) {
                Surface(Modifier.padding(10.dp), shape = MaterialTheme.shapes.small,
                    shadowElevation = 3.dp, color = Color.White) {
                    TextButton(onClick = {
                        scope.launch {
                            state.scale = zoomScale
                            state.snapScrollTo(centerX, centerY)
                        }
                    }) {
                        Symbol("route", Blue)
                        Spacer(Modifier.width(6.dp))
                        Text("Весь маршрут")
                    }
                }
            }
        }
        Text("© OpenStreetMap contributors", style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.BottomEnd).background(Color.White)
                .clickable { uri.openUri("https://www.openstreetmap.org/copyright") }.padding(5.dp))
    }
    if (pins.any { abs(it.point.latitude) > MAX_LATITUDE } || abs(selected.value?.latitude ?: 0.0) > MAX_LATITUDE) {
        Note("Полярные точки показаны на границе карты. Точные значения доступны в форме.")
    }
    if (select != null) {
        val point = selected.value
        if (point == null) Note("Выберите готовое место или нажмите на карту")
        Action(point?.let { "Выбрать · ${it.label}" } ?: "Выберите точку", point != null) {
            point?.let(select)
        }
    } else {
        val destination = next ?: pins.singleOrNull()
        if (destination != null) {
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Sky)
                .clickable { focus.value = destination.point }.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Pin(destination)
                Column(Modifier.weight(1f)) {
                    val action = if (destination.color == Blue) "Забрать" else "Вручить"
                    Text(if (next == null) action else "Далее · $action", color = PressedBlue, style = MaterialTheme.typography.labelLarge)
                    Title(destination.point.label)
                }
                Text("Показать", color = PressedBlue, style = MaterialTheme.typography.labelLarge)
            }
        }
        if (pins.size > 1) {
            WalkingControls(path)
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Ink)
    }
}

@Composable
internal fun Pin(pin: MapPin) {
    Box(Modifier.size(if (pin.next) 40.dp else 30.dp)
        .shadow(3.dp, CircleShape).background(pin.color, CircleShape)
        .border(if (pin.next) 4.dp else 2.dp, if (pin.next) Color(0xFFFFCD52) else Color.White, CircleShape),
        contentAlignment = Alignment.Center) {
        Text(pin.label, fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun WalkingControls(path: WalkingPath) {
    val ready = path.line.value.isNotEmpty()
    val loading = path.loading
    val error = path.error
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    if (!path.hasPath) {
        Note("Все остановки в одной точке")
        return
    }
    if (loading.value) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Note("Строим пеший маршрут…")
        return
    }
    FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        if (ready) {
            Text("Пешком · OSRM / FOSSGIS", style = MaterialTheme.typography.labelMedium, color = Muted)
        } else {
            Text("Координаты получит routing.openstreetmap.de", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text("Исправить карту", style = MaterialTheme.typography.labelMedium, color = Blue,
            modifier = Modifier.clickable { uri.openUri("https://www.openstreetmap.org/fixthemap") }.padding(vertical = 4.dp))
    }
    if (!ready) {
        Action(if (error.value != null) "Повторить путь" else "Построить пешком") {
            scope.launch { path.load() }
        }
    }
    error.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
