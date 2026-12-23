package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.BarChartCard
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimCircularLogo
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LineTrendChartCard
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.rememberLiveDeviceClock

@Composable
fun DashboardScreen(
    shopViewModel: ShopViewModel,
    onNavigate: (String) -> Unit,
    onLockApp: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val metrics by shopViewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val notifications by shopViewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by shopViewModel.unreadCount.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
    val liveClock = rememberLiveDeviceClock(strings.langCode)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Branded Header Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(hakimColors.navyBlue, Color(0xFF15386B), hakimColors.royalRed)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                                ),
                                shape = CircleShape,
                            ),
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                HakimCircularLogo(
                                    size = 52.dp,
                                    customPhotoUri = prefs.shopPhotoUri,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = Constants.OFFICIAL_APP_NAME,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = strings.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onNavigate(Routes.NOTIFICATIONS) },
                                    modifier = Modifier.testTag("dashboard_notifications_btn"),
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge(containerColor = hakimColors.royalRed) {
                                                    Text(unreadCount.toString(), color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = strings.notificationsTitle,
                                            tint = Color.White,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onLockApp,
                                    modifier = Modifier.testTag("dashboard_lock_btn"),
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = strings.lockAppNow,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        // Executive Live Summary Strip (Sales • Profit • Cash)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HeroSummaryStat(
                                label = strings.todaySales,
                                value = Formatters.currency(metrics.todaySales),
                                modifier = Modifier.weight(1f),
                            )
                            HeroSummaryStat(
                                label = strings.todayProfit,
                                value = Formatters.currency(metrics.todayProfit),
                                modifier = Modifier.weight(1f),
                            )
                            HeroSummaryStat(
                                label = strings.cashBalance,
                                value = Formatters.currency(metrics.cashBalance),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth().testTag("dashboard_live_clock"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${liveClock.formattedDay}, ${liveClock.formattedDate}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.95f),
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = liveClock.formattedTime,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = MonoNumberFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionPill(
                    label = strings.newSale,
                    icon = Icons.Default.PointOfSale,
                    bg = hakimColors.royalRed,
                    fg = Color.White,
                    tag = "quick_new_sale",
                ) { onNavigate(Routes.SALES) }
                QuickActionPill(
                    label = strings.newPurchase,
                    icon = Icons.Default.AddShoppingCart,
                    bg = hakimColors.navyBlue,
                    fg = Color.White,
                    tag = "quick_new_purchase",
                ) { onNavigate(Routes.PURCHASES) }
                QuickActionPill(
                    label = strings.collectDue,
                    icon = Icons.Default.Payments,
                    bg = hakimColors.success,
                    fg = Color.White,
                    tag = "quick_collect_due",
                ) { onNavigate(Routes.CUSTOMER_DUES) }
                QuickActionPill(
                    label = strings.sendSmsReminder,
                    icon = Icons.Default.Sms,
                    bg = hakimColors.navyBlue,
                    fg = Color.White,
                    tag = "quick_sms_reminder",
                ) { onNavigate(Routes.DUE_REMINDERS) }
                QuickActionPill(
                    label = strings.addExpense,
                    icon = Icons.Default.MoneyOff,
                    bg = hakimColors.warning,
                    fg = Color.White,
                    tag = "quick_add_expense",
                ) { onNavigate(Routes.EXPENSES) }
                QuickActionPill(
                    label = strings.voiceEntry,
                    icon = Icons.Default.Mic,
                    bg = hakimColors.navySoft,
                    fg = hakimColors.navyBlue,
                    tag = "quick_voice_entry",
                ) { onNavigate(Routes.VOICE_ACCOUNTING) }
                QuickActionPill(
                    label = strings.scanBarcode,
                    icon = Icons.Default.QrCodeScanner,
                    bg = hakimColors.royalRedSoft,
                    fg = hakimColors.royalRed,
                    tag = "quick_barcode",
                ) { onNavigate(Routes.BARCODE_CENTER) }
            }
        }

        // 10 Required Dashboard KPI Cards (2-column grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.todaySales,
                        value = Formatters.currency(metrics.todaySales),
                        icon = Icons.Default.PointOfSale,
                        accentColor = hakimColors.royalRed,
                        softBg = hakimColors.royalRedSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.SALES) },
                    )
                    KpiMetricCard(
                        title = strings.todayPurchases,
                        value = Formatters.currency(metrics.todayPurchases),
                        icon = Icons.Default.ShoppingBag,
                        accentColor = hakimColors.navyBlue,
                        softBg = hakimColors.navySoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.PURCHASES) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.todayProfit,
                        value = Formatters.currency(metrics.todayProfit),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = hakimColors.success,
                        softBg = hakimColors.successSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.PROFIT_LOSS) },
                    )
                    KpiMetricCard(
                        title = strings.totalExpenses,
                        value = Formatters.currency(metrics.totalExpenses),
                        icon = Icons.Default.MoneyOff,
                        accentColor = hakimColors.warning,
                        softBg = hakimColors.warningSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.EXPENSES) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.totalCustomerDue,
                        value = Formatters.currency(metrics.totalCustomerDue),
                        icon = Icons.Default.People,
                        accentColor = hakimColors.royalRed,
                        softBg = hakimColors.royalRedSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CUSTOMER_DUES) },
                    )
                    KpiMetricCard(
                        title = strings.totalSupplierDue,
                        value = Formatters.currency(metrics.totalSupplierDue),
                        icon = Icons.Default.Storefront,
                        accentColor = hakimColors.navyBlue,
                        softBg = hakimColors.navySoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.SUPPLIERS) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.cashBalance,
                        value = Formatters.currency(metrics.cashBalance),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = hakimColors.success,
                        softBg = hakimColors.successSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CASHBOOK) },
                    )
                    KpiMetricCard(
                        title = strings.todayCollected,
                        value = Formatters.currency(metrics.todayCollected),
                        icon = Icons.Default.AttachMoney,
                        accentColor = hakimColors.navyBlue,
                        softBg = hakimColors.navySoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CASHBOOK) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.totalProducts,
                        value = metrics.totalProducts.toString(),
                        icon = Icons.Default.Inventory2,
                        accentColor = hakimColors.navyBlue,
                        softBg = hakimColors.navySoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.PRODUCTS) },
                    )
                    KpiMetricCard(
                        title = strings.lowStockProducts,
                        value = metrics.lowStockCount.toString(),
                        icon = Icons.Default.Warning,
                        accentColor = if (metrics.lowStockCount > 0) hakimColors.danger else hakimColors.success,
                        softBg = if (metrics.lowStockCount > 0) hakimColors.dangerSoft else hakimColors.successSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.PRODUCTS) },
                    )
                }
            }
        }

        // Charts: Daily Sales, Monthly Sales, Profit Trend
        item {
            BarChartCard(
                title = strings.dailySalesChart,
                points = metrics.dailySalesPoints,
                barColor = hakimColors.royalRed,
            )
        }
        item {
            BarChartCard(
                title = strings.monthlySalesChart,
                points = metrics.monthlySalesPoints,
                barColor = hakimColors.navyBlue,
            )
        }
        item {
            LineTrendChartCard(
                title = strings.profitChart,
                points = metrics.profitPoints,
                lineColor = hakimColors.success,
            )
        }

        // Important Notifications Preview
        item {
            HakimCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.importantNotifications, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigate(Routes.NOTIFICATIONS) }) {
                        Text(strings.notificationsTitle, color = hakimColors.royalRed)
                    }
                }
                val topAlerts = notifications.take(3)
                if (topAlerts.isEmpty()) {
                    EmptyListPlaceholder(Icons.Default.Notifications, strings.noDataYet)
                } else {
                    topAlerts.forEach { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(Routes.NOTIFICATIONS) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (n.isRead) hakimColors.mutedText else hakimColors.royalRed)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.labelLarge)
                                Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            HakimCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.recentTransactions, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigate(Routes.SALES) }) {
                        Text(strings.salesHistory, color = hakimColors.navyBlue)
                    }
                }
                val recent = sales.take(5)
                if (recent.isEmpty()) {
                    EmptyListPlaceholder(Icons.AutoMirrored.Filled.ReceiptLong, strings.noDataYet)
                } else {
                    recent.forEach { sale ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${sale.invoiceNo} • ${sale.customerName}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    Formatters.dateTime(sale.date, strings.langCode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Formatters.currency(sale.totalAmount),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoNumberFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = hakimColors.navyBlue,
                                )
                                if (sale.dueAmount > 0.0) {
                                    Text(
                                        "${strings.dueAmount}: ${Formatters.currency(sale.dueAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = hakimColors.royalRed,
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

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        contentColor = fg,
        modifier = Modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun HeroSummaryStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoNumberFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
