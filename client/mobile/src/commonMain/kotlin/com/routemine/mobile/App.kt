package com.routemine.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.savedstate.read
import com.routemine.mobile.auth.LoginScreen
import com.routemine.mobile.auth.LoginViewModel
import com.routemine.mobile.couriers.*
import com.routemine.mobile.deliveries.*
import com.routemine.mobile.network.CourierRepository
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.routes.PlanScreen
import com.routemine.mobile.routes.PlanViewModel
import com.routemine.mobile.ui.*

@Composable
fun App(
    defaultAddress: String,
    allowConnection: (String, (Boolean) -> Unit) -> Unit = { _, proceed -> proceed(true) },
) {
    val login = viewModel { LoginViewModel(defaultAddress) }
    val session by login.session.collectAsStateWithLifecycle()
    RouteMineTheme {
        Surface(color = Paper, modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val current = session
                if (current == null) {
                    LoginScreen(login, allowConnection)
                } else {
                    key(current.api) {
                        // Retain the back stack and its ViewModels, but remove protected UI during sign-in.
                        val nav = rememberNavController()
                        if (current.expired) LoginScreen(login, allowConnection)
                        else SignedIn(current, nav, wide = maxWidth >= 800.dp, logout = login::logout)
                    }
                }
            }
        }
    }
}

private val tabs = mapOf("orders" to "Заказы", "couriers" to "Курьеры", "route" to "Маршрут")

@Composable
private fun SignedIn(session: LoginViewModel.Session, nav: NavHostController, wide: Boolean, logout: () -> Unit) {
    val entry by nav.currentBackStackEntryAsState()
    val active = entry?.destination?.route
    val dispatcher = session.profile.role == "DISPATCHER"
    val repository = remember { DispatcherRepository(session.api) }
    val back: () -> Unit = { nav.popBackStack() }
    fun tab(route: String) {
        nav.navigate(route) {
            popUpTo("orders")
            launchSingleTop = true
        }
    }
    val showTabs = dispatcher && active in tabs.keys
    Column(Modifier.widthIn(max = if (wide) 880.dp else 640.dp).fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = if (wide) 16.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Mark()
            Column(Modifier.weight(1f)) {
                Text("RouteMine", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                val role = if (dispatcher) "Диспетчер" else "Курьер"
                Note("$role · ${session.profile.username}")
            }
            if (wide && showTabs) {
                tabs.forEach { (route, label) ->
                    val selected = active == route
                    TextButton(
                        onClick = { if (!selected) tab(route) },
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (selected) Mint else Color.Transparent,
                            contentColor = if (selected) Teal else Muted,
                        ),
                    ) {
                        Symbol(route, LocalContentColor.current)
                        Spacer(Modifier.width(6.dp))
                        Text(label)
                    }
                }
            }
            TextButton(onClick = logout) { Text("Выйти") }
        }
        NavHost(nav, startDestination = if (dispatcher) "orders" else "work", modifier = Modifier.weight(1f)) {
            if (dispatcher) {
                composable("orders") {
                    DeliveriesScreen(
                        viewModel { DeliveryViewModel(repository) },
                        create = { nav.navigate("newOrder") },
                        open = { nav.navigate("details/$it") },
                    )
                }
                composable("details/{id}") { destination ->
                    val id = requireNotNull(destination.arguments).read { getString("id") }
                    DetailsScreen(viewModel { DeliveryViewModel(repository) }, id, back)
                }
                composable("newOrder") {
                    CreateDeliveryScreen(viewModel { DeliveryViewModel(repository) }, back) { id ->
                        nav.navigate("details/$id") { popUpTo("newOrder") { inclusive = true } }
                    }
                }
                composable("couriers") {
                    CouriersScreen(viewModel { CouriersViewModel(repository) }) { nav.navigate("newCourier") }
                }
                composable("newCourier") {
                    CreateCourierScreen(viewModel { CouriersViewModel(repository) }, back)
                }
                composable("route") {
                    PlanScreen(viewModel { PlanViewModel(repository) }) {
                        nav.navigate("orders") { popUpTo("orders") { inclusive = true } }
                    }
                }
            } else {
                composable("work") {
                    WorkScreen(viewModel { WorkViewModel(CourierRepository(session.api)) })
                }
            }
        }
        if (!wide && showTabs) {
            Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 5.dp)) {
                tabs.forEach { (route, label) ->
                    val selected = active == route
                    TextButton(onClick = { if (!selected) tab(route) }, modifier = Modifier.weight(1f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val color = if (selected) Teal else Muted
                            Box(Modifier.background(if (selected) Mint else Color.Transparent, MaterialTheme.shapes.large)
                                .padding(horizontal = 16.dp, vertical = 4.dp)) {
                                Symbol(route, color)
                            }
                            Text(label, color = color, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
