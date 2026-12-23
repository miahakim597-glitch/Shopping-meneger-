package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.LocalStrings
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.screens.AiInsightsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BankAccountsScreen
import com.example.ui.screens.BarcodeCenterScreen
import com.example.ui.screens.BranchesScreen
import com.example.ui.screens.CashbookScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DueRemindersScreen
import com.example.ui.screens.EmployeesScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.LoyaltyVouchersScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaymentQrScreen
import com.example.ui.screens.PrivateAdminConsoleScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ProfitLossScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.QuotationsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesPosScreen
import com.example.ui.screens.SettingsDashboardScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.screens.ThermalPrinterScreen
import com.example.ui.screens.VariantsBatchesScreen
import com.example.ui.screens.VoiceAccountingScreen
import com.example.ui.screens.WarrantyScreen
import com.example.ui.theme.LocalHakimColors
import com.example.ui.viewmodel.AiInsightsViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel

object Routes {
    const val HOME = "home"
    const val SALES = "sales"
    const val PRODUCTS = "products"
    const val CUSTOMERS = "customers"
    const val MORE = "more"
    const val PURCHASES = "purchases"
    const val SUPPLIERS = "suppliers"
    const val CUSTOMER_DUES = "customer_dues"
    const val CASHBOOK = "cashbook"
    const val EXPENSES = "expenses"
    const val BANKS = "banks"
    const val PROFIT_LOSS = "profit_loss"
    const val ANALYTICS = "analytics"
    const val REPORTS = "reports"
    const val EMPLOYEES = "employees"
    const val WARRANTY = "warranty"
    const val BARCODE_CENTER = "barcode_center"
    const val VOICE_ACCOUNTING = "voice_accounting"
    const val NOTIFICATIONS = "notifications"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    // New Pro Growth Modules
    const val THERMAL_PRINTER = "thermal_printer"
    const val PAYMENT_QR = "payment_qr"
    const val DUE_REMINDERS = "due_reminders"
    const val VARIANTS_BATCHES = "variants_batches"
    const val BRANCHES = "branches"
    const val QUOTATIONS = "quotations"
    const val LOYALTY_VOUCHERS = "loyalty_vouchers"
    const val AI_INSIGHTS = "ai_insights"
    const val PRIVATE_CONSOLE = "private_console"
}

@Composable
fun MainAppShell(
    shopViewModel: ShopViewModel,
    authViewModel: AuthViewModel,
    growthViewModel: GrowthViewModel,
    aiViewModel: AiInsightsViewModel,
) {
    val navController = rememberNavController()
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val unreadCount by shopViewModel.unreadCount.collectAsStateWithLifecycle()
    val toastMessage by shopViewModel.toastMessage.collectAsStateWithLifecycle()
    val growthFeedback by growthViewModel.feedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            shopViewModel.clearToast()
        }
    }

    LaunchedEffect(growthFeedback) {
        val msg = growthFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            growthViewModel.clearFeedback()
        }
    }

    val topLevelRoutes = setOf(Routes.HOME, Routes.SALES, Routes.PRODUCTS, Routes.CUSTOMERS, Routes.MORE)
    val showBottomBar = currentRoute in topLevelRoutes

    fun navigateTo(route: String) {
        if (route in topLevelRoutes) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                ) {
                    val items = listOf(
                        Triple(Routes.HOME, strings.navHome, Icons.Default.Home),
                        Triple(Routes.SALES, strings.navSales, Icons.Default.PointOfSale),
                        Triple(Routes.PRODUCTS, strings.navProducts, Icons.Default.Inventory2),
                        Triple(Routes.CUSTOMERS, strings.navCustomers, Icons.Default.People),
                        Triple(Routes.MORE, strings.navMore, Icons.Default.GridView),
                    )
                    items.forEach { (route, label, icon) ->
                        val selected = currentRoute == route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(route) },
                            icon = {
                                if (route == Routes.MORE && unreadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = hakimColors.royalRed) {
                                                Text(unreadCount.toString(), color = Color.White)
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = { Text(label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = hakimColors.royalRed,
                                selectedTextColor = hakimColors.royalRed,
                                indicatorColor = hakimColors.royalRedSoft,
                                unselectedIconColor = hakimColors.navyBlue,
                            ),
                            modifier = Modifier.testTag("nav_$route"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        shopViewModel = shopViewModel,
                        onNavigate = ::navigateTo,
                        onLockApp = { authViewModel.lockNow() },
                    )
                }
                composable(Routes.SALES) { SalesPosScreen(shopViewModel) }
                composable(Routes.PRODUCTS) { ProductsScreen(shopViewModel) }
                composable(Routes.CUSTOMERS) { CustomersScreen(shopViewModel) }
                composable(Routes.MORE) { MoreMenuScreen(shopViewModel, onNavigate = ::navigateTo) }

                composable(Routes.PURCHASES) { PurchasesScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.SUPPLIERS) { SuppliersScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.CUSTOMER_DUES) {
                    Scaffold(
                        topBar = {
                            HakimSubScreenTopBar(
                                title = strings.overdueCustomers,
                                onBack = { navController.popBackStack() },
                            )
                        },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            CustomersScreen(shopViewModel = shopViewModel, initialTab = 1)
                        }
                    }
                }
                composable(Routes.CASHBOOK) { CashbookScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.EXPENSES) { ExpensesScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.BANKS) { BankAccountsScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.PROFIT_LOSS) { ProfitLossScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.ANALYTICS) { AnalyticsScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.REPORTS) { ReportsScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.EMPLOYEES) { EmployeesScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.WARRANTY) { WarrantyScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.BARCODE_CENTER) { BarcodeCenterScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.VOICE_ACCOUNTING) { VoiceAccountingScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.NOTIFICATIONS) { NotificationsScreen(shopViewModel) { navController.popBackStack() } }
                composable(Routes.BACKUP) { BackupRestoreScreen(shopViewModel, authViewModel) { navController.popBackStack() } }
                composable(Routes.SETTINGS) {
                    SettingsDashboardScreen(
                        shopViewModel = shopViewModel,
                        authViewModel = authViewModel,
                        growthViewModel = growthViewModel,
                        onNavigate = ::navigateTo,
                        onBack = { navController.popBackStack() },
                    )
                }

                // New Pro Growth Module Destinations
                composable(Routes.THERMAL_PRINTER) { ThermalPrinterScreen(shopViewModel, growthViewModel) { navController.popBackStack() } }
                composable(Routes.PAYMENT_QR) { PaymentQrScreen(shopViewModel, growthViewModel) { navController.popBackStack() } }
                composable(Routes.DUE_REMINDERS) { DueRemindersScreen(shopViewModel, growthViewModel) { navController.popBackStack() } }
                composable(Routes.VARIANTS_BATCHES) { VariantsBatchesScreen(shopViewModel, growthViewModel) { navController.popBackStack() } }
                composable(Routes.BRANCHES) { BranchesScreen(growthViewModel) { navController.popBackStack() } }
                composable(Routes.QUOTATIONS) { QuotationsScreen(growthViewModel) { navController.popBackStack() } }
                composable(Routes.LOYALTY_VOUCHERS) { LoyaltyVouchersScreen(shopViewModel, growthViewModel) { navController.popBackStack() } }
                composable(Routes.AI_INSIGHTS) { AiInsightsScreen(shopViewModel, aiViewModel) { navController.popBackStack() } }
                composable(Routes.PRIVATE_CONSOLE) {
                    PrivateAdminConsoleScreen(
                        shopViewModel = shopViewModel,
                        authViewModel = authViewModel,
                        growthViewModel = growthViewModel,
                    ) { navController.popBackStack() }
                }
            }
        }
    }
}
