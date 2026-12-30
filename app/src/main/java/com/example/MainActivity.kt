package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.prefs.ThemeMode
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.StringsAr
import com.example.i18n.StringsEn
import com.example.i18n.StringsFr
import com.example.ui.TailorViewModel
import com.example.ui.components.FabricTextureBackground
import com.example.ui.components.PinLockScreen
import com.example.ui.screens.CameraMeasureScreen
import com.example.ui.screens.ClientDetailScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DesignStudioScreen
import com.example.ui.screens.FinancesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VirtualTryOnScreen
import com.example.ui.theme.TailorProTheme

sealed class TailorRoute {
    data object Home : TailorRoute()
    data object Models : TailorRoute()
    data object Clients : TailorRoute()
    data object Studio : TailorRoute()
    data object Orders : TailorRoute()
    data object Finances : TailorRoute()
    data class ClientDetail(val clientId: Long) : TailorRoute()
    data object CameraMeasure : TailorRoute()
    data class VirtualTryOn(val designId: Long? = null) : TailorRoute()
    data object Settings : TailorRoute()
}

private data class NavTabItem(
    val route: TailorRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TailorViewModel = viewModel()
            TailorProApp(viewModel = viewModel)
        }
    }
}

@Composable
fun TailorProApp(viewModel: TailorViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val designs by viewModel.designs.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val catalogModels by viewModel.catalogModels.collectAsStateWithLifecycle()
    val clientBalances by viewModel.clientBalances.collectAsStateWithLifecycle()
    val dashboardMetrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val activeClientId by viewModel.activeClientId.collectAsStateWithLifecycle()

    val language = AppLanguage.fromCode(settings.languageCode)
    val strings = when (language) {
        AppLanguage.AR -> StringsAr
        AppLanguage.FR -> StringsFr
        AppLanguage.EN -> StringsEn
    }

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides language.layoutDirection
    ) {
        TailorProTheme(darkTheme = darkTheme) {
            if (settings.pinEnabled && !isUnlocked) {
                PinLockScreen(
                    shopName = settings.shopName,
                    onVerifyPin = { pin -> viewModel.verifyPin(pin) }
                )
            } else {
                var currentRoute by remember { mutableStateOf<TailorRoute>(TailorRoute.Home) }
                var openAddClientQuick by remember { mutableStateOf(false) }
                var openNewOrderQuick by remember { mutableStateOf(false) }
                var openUploadModelQuick by remember { mutableStateOf(false) }

                val clientsById = remember(clients) { clients.associateBy { it.id } }

                val tabs = listOf(
                    NavTabItem(TailorRoute.Home, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                    NavTabItem(TailorRoute.Models, strings.navModels, Icons.Rounded.Collections, Icons.Outlined.Collections, "nav_models"),
                    NavTabItem(TailorRoute.Clients, strings.navClients, Icons.Rounded.People, Icons.Outlined.People, "nav_clients"),
                    NavTabItem(TailorRoute.Studio, strings.navStudio, Icons.Rounded.Checkroom, Icons.Outlined.Checkroom, "nav_studio"),
                    NavTabItem(TailorRoute.Orders, strings.navOrders, Icons.Rounded.ContentCut, Icons.Outlined.ContentCut, "nav_orders"),
                    NavTabItem(TailorRoute.Finances, strings.navFinances, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finances")
                )

                val showBottomOrRailNav = currentRoute in setOf(
                    TailorRoute.Home,
                    TailorRoute.Models,
                    TailorRoute.Clients,
                    TailorRoute.Studio,
                    TailorRoute.Orders,
                    TailorRoute.Finances
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (showBottomOrRailNav && !useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentRoute = tab.route },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        FabricTextureBackground(modifier = Modifier.padding(innerPadding)) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (showBottomOrRailNav && useRail) {
                                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                        tabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentRoute = tab.route },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag(tab.tag)
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (val route = currentRoute) {
                                        TailorRoute.Home -> HomeScreen(
                                            settings = settings,
                                            metrics = dashboardMetrics,
                                            orders = orders,
                                            catalogModels = catalogModels,
                                            designs = designs,
                                            clientsById = clientsById,
                                            onOpenSettings = { currentRoute = TailorRoute.Settings },
                                            onOpenModels = { currentRoute = TailorRoute.Models },
                                            onUploadModel = {
                                                openUploadModelQuick = true
                                                currentRoute = TailorRoute.Models
                                            },
                                            onOpenCameraMeasure = { currentRoute = TailorRoute.CameraMeasure },
                                            onOpenVirtualTryOn = { currentRoute = TailorRoute.VirtualTryOn(null) },
                                            onOpenNewOrder = {
                                                openNewOrderQuick = true
                                                currentRoute = TailorRoute.Orders
                                            },
                                            onOpenNewClient = {
                                                openAddClientQuick = true
                                                currentRoute = TailorRoute.Clients
                                            },
                                            onSelectClient = { cid ->
                                                viewModel.selectActiveClient(cid)
                                                currentRoute = TailorRoute.ClientDetail(cid)
                                            },
                                            onOpenDesignTryOn = { did ->
                                                currentRoute = TailorRoute.VirtualTryOn(did)
                                            }
                                        )

                                        TailorRoute.Models -> ModelsScreen(
                                            models = catalogModels,
                                            designs = designs,
                                            openUploadImmediately = openUploadModelQuick,
                                            onConsumeOpenUpload = { openUploadModelQuick = false },
                                            onSaveModel = { model, uri ->
                                                viewModel.saveCatalogModel(model, uri)
                                            },
                                            onImportDesign = { design ->
                                                viewModel.publishDesignToModels(design)
                                            },
                                            onDeleteModel = { model ->
                                                viewModel.deleteCatalogModel(model)
                                            },
                                            onOpenVirtualTryOn = { did ->
                                                currentRoute = TailorRoute.VirtualTryOn(did)
                                            }
                                        )

                                        TailorRoute.Clients -> ClientsScreen(
                                            clientBalances = clientBalances,
                                            orders = orders,
                                            currency = settings.currency,
                                            openAddDialogImmediately = openAddClientQuick,
                                            onConsumeOpenAdd = { openAddClientQuick = false },
                                            onOpenClientDetail = { cid ->
                                                viewModel.selectActiveClient(cid)
                                                currentRoute = TailorRoute.ClientDetail(cid)
                                            },
                                            onSaveClient = { viewModel.saveClient(it) }
                                        )

                                        TailorRoute.Studio -> DesignStudioScreen(
                                            clients = clients,
                                            measurements = measurements,
                                            designs = designs,
                                            catalogModels = catalogModels,
                                            activeClientId = activeClientId,
                                            settings = settings,
                                            onSelectClient = { viewModel.selectActiveClient(it) },
                                            onSaveDesign = { design, bitmap -> viewModel.saveDesign(design, bitmap) },
                                            onSaveMeasurement = { viewModel.saveMeasurement(it) },
                                            onOpenVirtualTryOn = { did ->
                                                currentRoute = TailorRoute.VirtualTryOn(did)
                                            }
                                        )

                                        TailorRoute.Orders -> OrdersScreen(
                                            orders = orders,
                                            clients = clients,
                                            measurements = measurements,
                                            designs = designs,
                                            currency = settings.currency,
                                            openNewOrderImmediately = openNewOrderQuick,
                                            onConsumeOpenNewOrder = { openNewOrderQuick = false },
                                            onSaveOrder = { order, deposit, note ->
                                                viewModel.saveOrder(order, deposit, note)
                                            },
                                            onUpdateStatus = { order, newStatus ->
                                                viewModel.updateOrderStatus(order, newStatus)
                                            },
                                            onDeleteOrder = { viewModel.deleteOrder(it) }
                                        )

                                        TailorRoute.Finances -> FinancesScreen(
                                            clientBalances = clientBalances,
                                            orders = orders,
                                            payments = payments,
                                            metrics = dashboardMetrics,
                                            settings = settings,
                                            onAddPayment = { viewModel.addPayment(it) },
                                            onDeletePayment = { viewModel.deletePayment(it) }
                                        )

                                        is TailorRoute.ClientDetail -> {
                                            val client = clientsById[route.clientId]
                                            if (client == null) {
                                                currentRoute = TailorRoute.Clients
                                            } else {
                                                ClientDetailScreen(
                                                    client = client,
                                                    measurements = measurements.filter { it.clientId == client.id },
                                                    designs = designs.filter { it.clientId == client.id },
                                                    orders = orders.filter { it.clientId == client.id },
                                                    payments = payments.filter { it.clientId == client.id },
                                                    settings = settings,
                                                    onBack = { currentRoute = TailorRoute.Clients },
                                                    onSaveClient = { viewModel.saveClient(it) },
                                                    onDeleteClient = { viewModel.deleteClient(it) },
                                                    onSaveMeasurement = { viewModel.saveMeasurement(it) },
                                                    onDeleteMeasurement = { viewModel.deleteMeasurement(it) },
                                                    onOpenCameraMeasure = { cid ->
                                                        viewModel.selectActiveClient(cid)
                                                        currentRoute = TailorRoute.CameraMeasure
                                                    },
                                                    onOpenDesignInStudio = { cid ->
                                                        viewModel.selectActiveClient(cid)
                                                        currentRoute = TailorRoute.Studio
                                                    },
                                                    onOpenTryOnForDesign = { did ->
                                                        currentRoute = TailorRoute.VirtualTryOn(did)
                                                    }
                                                )
                                            }
                                        }

                                        TailorRoute.CameraMeasure -> CameraMeasureScreen(
                                            clients = clients,
                                            activeClientId = activeClientId,
                                            onBack = {
                                                val cid = activeClientId
                                                currentRoute = if (cid != null && clientsById.containsKey(cid)) {
                                                    TailorRoute.ClientDetail(cid)
                                                } else {
                                                    TailorRoute.Home
                                                }
                                            },
                                            onSelectClient = { viewModel.selectActiveClient(it) },
                                            onSaveMeasurement = { viewModel.saveMeasurement(it) }
                                        )

                                        is TailorRoute.VirtualTryOn -> VirtualTryOnScreen(
                                            designs = designs,
                                            initialDesignId = route.designId,
                                            onBack = { currentRoute = TailorRoute.Studio },
                                            onSaveTryOnPhoto = { design, bmp ->
                                                viewModel.attachTryOnPhotoToDesign(design, bmp)
                                            }
                                        )

                                        TailorRoute.Settings -> SettingsScreen(
                                            settings = settings,
                                            onBack = { currentRoute = TailorRoute.Home },
                                            onUpdateShopName = { viewModel.updateShopName(it) },
                                            onUpdateShopLogo = { viewModel.updateShopLogoUri(it) },
                                            onUpdateCurrency = { viewModel.updateCurrency(it) },
                                            onUpdateLanguage = { viewModel.updateLanguage(it) },
                                            onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                                            onUpdatePin = { enabled, pin -> viewModel.updatePin(enabled, pin) },
                                            onExportJson = { uri ->
                                                viewModel.exportBackup(uri, strings.backupSuccess, "Error")
                                            },
                                            onImportJson = { uri ->
                                                viewModel.importBackup(uri, strings.restoreSuccess, "Error")
                                            },
                                            onClearSampleData = {
                                                viewModel.clearSampleData(strings.sampleDataClearedMsg)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
