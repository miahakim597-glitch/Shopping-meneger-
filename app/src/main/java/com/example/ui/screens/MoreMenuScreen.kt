package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.ui.components.HakimCard
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalHakimColors
import com.example.ui.viewmodel.ShopViewModel

private data class MoreMenuItem(
    val title: String,
    val route: String,
    val icon: ImageVector,
    val accent: Color,
    val soft: Color,
    val badgeCount: Int = 0,
)

@Composable
fun MoreMenuScreen(
    shopViewModel: ShopViewModel,
    onNavigate: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val unreadCount by shopViewModel.unreadCount.collectAsStateWithLifecycle()

    val items = listOf(
        // Highlighted New Pro Modules
        MoreMenuItem(if (isBn) "AI বিজনেস ইনসাইট" else "AI Business Insights", Routes.AI_INSIGHTS, Icons.Default.AutoAwesome, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(if (isBn) "bKash / Nagad QR" else "Payment QR", Routes.PAYMENT_QR, Icons.Default.QrCode2, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(if (isBn) "ব্লুটুথ প্রিন্টার" else "Thermal Printer", Routes.THERMAL_PRINTER, Icons.Default.Print, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(if (isBn) "WhatsApp/SMS রিমাইন্ডার" else "Due Reminders", Routes.DUE_REMINDERS, Icons.Default.Sms, hakimColors.success, hakimColors.successSoft),
        MoreMenuItem(if (isBn) "ভ্যারিয়েন্ট ও ব্যাচ" else "Variants & Batches", Routes.VARIANTS_BATCHES, Icons.Default.Inventory, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(if (isBn) "মাল্টি-শপ / ব্রাঞ্চ" else "Multi-Branch", Routes.BRANCHES, Icons.Default.Store, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(if (isBn) "কোটেশন ও চালান" else "Quotations & Challans", Routes.QUOTATIONS, Icons.Default.Description, hakimColors.warning, hakimColors.warningSoft),
        MoreMenuItem(if (isBn) "লয়্যালটি ও ভাউচার" else "Loyalty & Vouchers", Routes.LOYALTY_VOUCHERS, Icons.Default.CardGiftcard, hakimColors.royalRed, hakimColors.royalRedSoft),
        // Core Operations
        MoreMenuItem(strings.purchasesTitle, Routes.PURCHASES, Icons.Default.AddShoppingCart, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.suppliersTitle, Routes.SUPPLIERS, Icons.Default.Storefront, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(strings.overdueCustomers, Routes.CUSTOMER_DUES, Icons.Default.Payments, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(strings.cashbookTitle, Routes.CASHBOOK, Icons.Default.AccountBalanceWallet, hakimColors.success, hakimColors.successSoft),
        MoreMenuItem(strings.expensesTitle, Routes.EXPENSES, Icons.Default.MoneyOff, hakimColors.warning, hakimColors.warningSoft),
        MoreMenuItem(strings.bankAccountsTitle, Routes.BANKS, Icons.Default.AccountBalance, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.profitLossTitle, Routes.PROFIT_LOSS, Icons.AutoMirrored.Filled.TrendingUp, hakimColors.success, hakimColors.successSoft),
        MoreMenuItem(strings.analyticsTitle, Routes.ANALYTICS, Icons.Default.Analytics, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.reportsTitle, Routes.REPORTS, Icons.Default.Assessment, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(strings.employeesTitle, Routes.EMPLOYEES, Icons.Default.Badge, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.warrantyTitle, Routes.WARRANTY, Icons.Default.VerifiedUser, hakimColors.success, hakimColors.successSoft),
        MoreMenuItem(strings.barcodeCenterTitle, Routes.BARCODE_CENTER, Icons.Default.QrCodeScanner, hakimColors.royalRed, hakimColors.royalRedSoft),
        MoreMenuItem(strings.voiceAccountingTitle, Routes.VOICE_ACCOUNTING, Icons.Default.Mic, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.notificationsTitle, Routes.NOTIFICATIONS, Icons.Default.Notifications, hakimColors.royalRed, hakimColors.royalRedSoft, unreadCount),
        MoreMenuItem(strings.backupRestoreTitle, Routes.BACKUP, Icons.Default.Backup, hakimColors.navyBlue, hakimColors.navySoft),
        MoreMenuItem(strings.settingsTitle, Routes.SETTINGS, Icons.Default.Settings, hakimColors.royalRed, hakimColors.royalRedSoft),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.chunked(2).forEach { pair ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { entry ->
                        HakimCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("more_${entry.route}"),
                            onClick = { onNavigate(entry.route) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(entry.soft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(entry.icon, contentDescription = entry.title, tint = entry.accent, modifier = Modifier.size(22.dp))
                                }
                                if (entry.badgeCount > 0) {
                                    Badge(containerColor = hakimColors.royalRed) {
                                        Text(entry.badgeCount.toString(), color = Color.White)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
