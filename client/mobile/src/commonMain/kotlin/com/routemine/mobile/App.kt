package com.routemine.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.savedstate.read
import com.routemine.mobile.auth.LoginScreen
import com.routemine.mobile.auth.LoginViewModel
import com.routemine.mobile.auth.ProfileScreen
import com.routemine.mobile.auth.ProfileViewModel
import com.routemine.mobile.couriers.*
import com.routemine.mobile.deliveries.*
import com.routemine.mobile.network.CourierRepository
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.routes.PlanScreen
import com.routemine.mobile.routes.PlanViewModel
import com.routemine.mobile.ui.*
import kotlinx.coroutines.launch

@Composable
fun App(
    defaultAddress: String,
    mobile: Boolean = false,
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
                        else SignedIn(current, nav, wide = !mobile && maxWidth >= 800.dp, logout = login::logout)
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
    val messages = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val account = session.profile
    CompositionLocalProvider(Wide provides wide) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.widthIn(max = 1060.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Mark()
                            Text("RouteMine", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.weight(1f))
                            if (wide && showTabs) Tabs(active, true, ::tab)
                            if (wide) Spacer(Modifier.weight(1f))
                            Row(
                                Modifier.widthIn(max = 168.dp).heightIn(min = 48.dp)
                                    .semantics { contentDescription = "Личный профиль" }
                                    .clickable(enabled = active != "profile") { nav.navigate("profile") { launchSingleTop = true } },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Avatar(account.name ?: account.username)
                                if (wide) Column(Modifier.weight(1f, fill = false)) {
                                    Text(account.name ?: account.username, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleSmall)
                                    Text(if (dispatcher) "Диспетчер" else "Курьер", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                val width = when {
                    !wide -> 640.dp
                    active in tabs || active == "newOrder" || active == "details/{id}" -> 1060.dp
                    else -> 720.dp
                }
                NavHost(nav, startDestination = if (dispatcher) "orders" else "work", modifier = Modifier.widthIn(max = width).weight(1f)) {
                    composable("profile") {
                        ProfileScreen(viewModel { ProfileViewModel(session.api, account) }, back, logout)
                    }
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
                            DetailsScreen(viewModel { DeliveryViewModel(repository) }, id, back, planModel(nav, destination, repository)) {
                                tab("route")
                            }
                        }
                        composable("newOrder") {
                            CreateDeliveryScreen(viewModel { DeliveryViewModel(repository) }, back) { id ->
                                nav.navigate("details/$id") { popUpTo("newOrder") { inclusive = true } }
                            }
                        }
                        composable("couriers") {
                            CouriersScreen(
                                viewModel { CouriersViewModel(repository) },
                                create = { nav.navigate("newCourier") },
                                open = { nav.navigate("couriers/$it") { launchSingleTop = true } },
                            )
                        }
                        composable("couriers/{id}") { destination ->
                            val id = requireNotNull(destination.arguments).read { getString("id") }
                            CourierDetailsScreen(viewModel { CouriersViewModel(repository) }, id, back) {
                                nav.navigate("details/$it")
                            }
                        }
                        composable("newCourier") {
                            CreateCourierScreen(viewModel { CouriersViewModel(repository) }, back)
                        }
                        composable("route") { destination ->
                            PlanScreen(planModel(nav, destination, repository)) {
                                nav.popBackStack("orders", inclusive = false)
                                scope.launch { messages.showSnackbar("Маршрут назначен") }
                            }
                        }
                    } else {
                        composable("work") {
                            WorkScreen(viewModel { WorkViewModel(CourierRepository(session.api)) })
                        }
                    }
                }
                if (!wide && showTabs && WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 4.dp)) {
                        Tabs(active, false, ::tab)
                    }
                }
            }
            SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).padding(bottom = if (wide) 12.dp else 84.dp))
        }
    }
}

// The orders entry lives for the authenticated dispatcher session, including tab changes and re-login.
@Composable
private fun planModel(nav: NavHostController, entry: NavBackStackEntry, repository: DispatcherRepository): PlanViewModel {
    val owner = remember(entry) { nav.getBackStackEntry("orders") }
    return viewModel(owner) { PlanViewModel(repository) }
}

@Composable
private fun RowScope.Tabs(active: String?, wide: Boolean, navigate: (String) -> Unit) {
    tabs.forEach { (route, label) ->
        val selected = active == route
        val color = if (selected) PressedBlue else Muted
        TextButton(
            onClick = { if (!selected) navigate(route) },
            modifier = if (wide) Modifier else Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = if (wide) 12.dp else 2.dp, vertical = 6.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (selected && wide) Sky else Color.Transparent,
                contentColor = color,
            ),
        ) {
            if (wide) {
                Symbol(route, color)
                Spacer(Modifier.width(6.dp))
                Text(label)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.background(if (selected) Sky else Color.Transparent, MaterialTheme.shapes.large)
                        .padding(horizontal = 18.dp, vertical = 4.dp)) {
                        Symbol(route, color)
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
