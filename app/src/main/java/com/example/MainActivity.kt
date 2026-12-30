package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.di.SmartDokanApp
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.*
import com.example.ui.theme.SmartDokanTheme
import com.example.ui.viewmodel.DokanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class BottomTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("হোম", Icons.Rounded.Home, Icons.Outlined.Home),
    SALES("বিক্রি", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale),
    PURCHASES("ক্রয়", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
    ACCOUNTING("হিসাব", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MORE("অন্যান্য", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

sealed interface SubRoute {
    data object None : SubRoute
    data class Customers(val openAdd: Boolean = false, val openReceivePay: Boolean = false) : SubRoute
    data class Suppliers(val openAdd: Boolean = false, val openPay: Boolean = false) : SubRoute
    data object Catalog : SubRoute
    data class ExpensesIncome(val tab: Int = 0, val openAddExpense: Boolean = false) : SubRoute
    data object DailyClosing : SubRoute
    data object Reports : SubRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = applicationContext as SmartDokanApp
            val globalSettings by app.container.preferences.settings.collectAsStateWithLifecycle(
                initialValue = com.example.data.prefs.DokanSettings()
            )
            val darkTheme = globalSettings.darkMode ?: isSystemInDarkTheme()

            SmartDokanTheme(darkTheme = darkTheme) {
                SmartDokanRoot(app)
            }
        }
    }
}

@Composable
private fun SmartDokanRoot(app: SmartDokanApp) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser?.displayName.orEmpty()
        key(uid) {
            val viewModel: DokanViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        DokanViewModel(
                            appContext = app.applicationContext,
                            ownerUid = uid,
                            repository = app.container.repository,
                            prefs = app.container.preferences,
                            exportManager = app.container.exportManager
                        )
                    }
                }
            )
            AuthenticatedDokanShell(
                viewModel = viewModel,
                defaultOwnerName = displayName,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedDokanShell(
    viewModel: DokanViewModel,
    defaultOwnerName: String,
    onSignedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(BottomTab.HOME) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var triggerNewSale by remember { mutableStateOf(false) }
    var triggerNewPurchase by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.snapshot.shopProfile == null) {
        ShopSetupScreen(
            viewModel = viewModel,
            defaultOwnerName = defaultOwnerName,
            onSetupDone = {}
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && subRoute == SubRoute.None) {
                NavigationRail(
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                ) {
                    BottomTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab; subRoute = SubRoute.None },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.labelBn) },
                            label = { Text(tab.labelBn) }
                        )
                    }
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom),
                bottomBar = {
                    if (!useRail && subRoute == SubRoute.None) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            BottomTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab; subRoute = SubRoute.None },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.labelBn) },
                                    label = { Text(tab.labelBn) }
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (val sub = subRoute) {
                        is SubRoute.Customers -> CustomersScreen(
                            state = state,
                            viewModel = viewModel,
                            initialOpenAddDialog = sub.openAdd,
                            initialOpenReceivePayment = sub.openReceivePay,
                            onBack = { subRoute = SubRoute.None }
                        )
                        is SubRoute.Suppliers -> SuppliersScreen(
                            state = state,
                            viewModel = viewModel,
                            initialOpenAddDialog = sub.openAdd,
                            initialOpenPayDialog = sub.openPay,
                            onBack = { subRoute = SubRoute.None }
                        )
                        SubRoute.Catalog -> CatalogScreen(
                            state = state,
                            viewModel = viewModel,
                            onBack = { subRoute = SubRoute.None }
                        )
                        is SubRoute.ExpensesIncome -> ExpensesIncomeScreen(
                            state = state,
                            viewModel = viewModel,
                            initialTab = sub.tab,
                            initialOpenAddExpense = sub.openAddExpense,
                            onBack = { subRoute = SubRoute.None }
                        )
                        SubRoute.DailyClosing -> DailyClosingScreen(
                            state = state,
                            viewModel = viewModel,
                            onBack = { subRoute = SubRoute.None }
                        )
                        SubRoute.Reports -> ReportsScreen(
                            state = state,
                            viewModel = viewModel,
                            onBack = { subRoute = SubRoute.None }
                        )
                        SubRoute.None -> when (activeTab) {
                            BottomTab.HOME -> DashboardScreen(
                                state = state,
                                onQuickNewSale = { triggerNewSale = true; activeTab = BottomTab.SALES },
                                onQuickNewPurchase = { triggerNewPurchase = true; activeTab = BottomTab.PURCHASES },
                                onQuickNewCustomer = { subRoute = SubRoute.Customers(openAdd = true) },
                                onQuickNewSupplier = { subRoute = SubRoute.Suppliers(openAdd = true) },
                                onQuickNewExpense = { subRoute = SubRoute.ExpensesIncome(tab = 0, openAddExpense = true) },
                                onQuickReceiveMoney = { subRoute = SubRoute.Customers(openReceivePay = true) },
                                onQuickPayMoney = { subRoute = SubRoute.Suppliers(openPay = true) },
                                onOpenCustomers = { subRoute = SubRoute.Customers() },
                                onOpenSuppliers = { subRoute = SubRoute.Suppliers() },
                                onOpenCatalog = { subRoute = SubRoute.Catalog },
                                onOpenReports = { subRoute = SubRoute.Reports },
                                onSyncNow = { viewModel.triggerManualSync() }
                            )
                            BottomTab.SALES -> SalesScreen(
                                state = state,
                                viewModel = viewModel,
                                initialOpenNewSale = triggerNewSale,
                                onBackHandled = { triggerNewSale = false }
                            )
                            BottomTab.PURCHASES -> PurchaseScreen(
                                state = state,
                                viewModel = viewModel,
                                initialOpenNewPurchase = triggerNewPurchase,
                                onBackHandled = { triggerNewPurchase = false }
                            )
                            BottomTab.ACCOUNTING -> AccountingHubScreen(
                                state = state,
                                onOpenCustomers = { subRoute = SubRoute.Customers() },
                                onOpenSuppliers = { subRoute = SubRoute.Suppliers() },
                                onOpenExpenses = { subRoute = SubRoute.ExpensesIncome(tab = 0) },
                                onOpenAdditionalIncome = { subRoute = SubRoute.ExpensesIncome(tab = 1) },
                                onOpenCatalog = { subRoute = SubRoute.Catalog },
                                onOpenDailyClosing = { subRoute = SubRoute.DailyClosing },
                                onOpenReports = { subRoute = SubRoute.Reports }
                            )
                            BottomTab.MORE -> SettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                onSignedOut = onSignedOut
                            )
                        }
                    }
                }
            }
        }
    }
}
