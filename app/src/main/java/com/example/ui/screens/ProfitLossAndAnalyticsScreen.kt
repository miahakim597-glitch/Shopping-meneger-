package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.BarChartCard
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel

@Composable
fun ProfitLossScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val returns by shopViewModel.returns.collectAsStateWithLifecycle()
    val expenses by shopViewModel.expenses.collectAsStateWithLifecycle()

    var period by remember { mutableStateOf("MONTHLY") }
    val startMillis = when (period) {
        "DAILY" -> Formatters.startOfTodayMillis()
        "YEARLY" -> Formatters.startOfYearMillis()
        else -> Formatters.startOfMonthMillis()
    }
    val summary = remember(sales, returns, expenses, startMillis) {
        shopViewModel.computeProfitLoss(startMillis)
    }

    Scaffold(topBar = { HakimSubScreenTopBar(strings.profitLossTitle, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = period == "DAILY", onClick = { period = "DAILY" }, label = { Text(strings.daily) })
                    FilterChip(selected = period == "MONTHLY", onClick = { period = "MONTHLY" }, label = { Text(strings.monthly) })
                    FilterChip(selected = period == "YEARLY", onClick = { period = "YEARLY" }, label = { Text(strings.yearly) })
                }
            }

            item {
                HakimCard(containerColor = if (summary.netProfit >= 0.0) hakimColors.navyBlue else hakimColors.royalRed) {
                    Text("Net Profit", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.85f))
                    Text(
                        Formatters.currency(summary.netProfit),
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            item {
                HakimCard {
                    PlRow("Sales Revenue", Formatters.currency(summary.salesRevenue), hakimColors.navyBlue)
                    PlRow("Discounts", "- ${Formatters.currency(summary.discounts)}", hakimColors.warning)
                    PlRow("Returns & Refunds", "- ${Formatters.currency(summary.returns)}", hakimColors.royalRed)
                    PlRow("Cost of Goods Sold (COGS)", "- ${Formatters.currency(summary.costOfGoodsSold)}", hakimColors.mutedText)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    PlRow("Gross Profit", Formatters.currency(summary.grossProfit), hakimColors.success, bold = true)
                    PlRow("Operating Expenses", "- ${Formatters.currency(summary.operatingExpenses)}", hakimColors.royalRed)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    PlRow("Net Profit", Formatters.currency(summary.netProfit), if (summary.netProfit >= 0) hakimColors.success else hakimColors.danger, bold = true)
                }
            }
        }
    }
}

@Composable
private fun PlRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
                .copy(fontFamily = MonoNumberFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
            color = color,
        )
    }
}

@Composable
fun AnalyticsScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val analytics by shopViewModel.analytics.collectAsStateWithLifecycle()

    Scaffold(topBar = { HakimSubScreenTopBar(strings.analyticsTitle, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BarChartCard(
                    title = "Monthly Sales Comparison",
                    points = analytics.monthlySalesTrend,
                    barColor = hakimColors.navyBlue,
                )
            }
            item {
                BarChartCard(
                    title = "Expense Trends by Category",
                    points = analytics.expenseByCategory,
                    barColor = hakimColors.royalRed,
                )
            }
            item {
                HakimCard {
                    Text("Best-Selling Products", style = MaterialTheme.typography.titleMedium, color = hakimColors.navyBlue)
                    Spacer(Modifier.height(6.dp))
                    if (analytics.bestSelling.isEmpty()) {
                        EmptyListPlaceholder(Icons.Default.Analytics, strings.noDataYet)
                    } else {
                        analytics.bestSelling.forEach { stat ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stat.productName, style = MaterialTheme.typography.bodyMedium)
                                Text("${Formatters.number(stat.unitsSold)} sold • ${Formatters.currency(stat.revenue)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily))
                            }
                        }
                    }
                }
            }
            item {
                HakimCard {
                    Text("Most Profitable Products", style = MaterialTheme.typography.titleMedium, color = hakimColors.success)
                    Spacer(Modifier.height(6.dp))
                    if (analytics.mostProfitable.isEmpty()) {
                        Text(strings.noDataYet, style = MaterialTheme.typography.bodySmall)
                    } else {
                        analytics.mostProfitable.forEach { stat ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stat.productName, style = MaterialTheme.typography.bodyMedium)
                                Text(Formatters.currency(stat.profit), style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily), color = hakimColors.success)
                            }
                        }
                    }
                }
            }
            item {
                HakimCard {
                    Text("Slow-Moving Products", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (analytics.slowMoving.isEmpty()) Text(strings.noDataYet, style = MaterialTheme.typography.bodySmall)
                    else analytics.slowMoving.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, style = MaterialTheme.typography.bodyMedium)
                            Text("${Formatters.number(p.quantity)} ${p.unit} left", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            item {
                HakimCard {
                    Text("Highest Outstanding Customers", style = MaterialTheme.typography.titleMedium, color = hakimColors.royalRed)
                    Spacer(Modifier.height(6.dp))
                    if (analytics.highestDueCustomers.isEmpty()) Text(strings.noDataYet, style = MaterialTheme.typography.bodySmall)
                    else analytics.highestDueCustomers.forEach { c ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.name, style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.currency(c.remainingBalance), style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily), color = hakimColors.royalRed)
                        }
                    }
                }
            }
            item {
                HakimCard {
                    Text("Stock Purchase Suggestions", style = MaterialTheme.typography.titleMedium, color = hakimColors.warning)
                    Spacer(Modifier.height(6.dp))
                    if (analytics.purchaseSuggestions.isEmpty()) Text("All stock levels healthy", style = MaterialTheme.typography.bodySmall)
                    else analytics.purchaseSuggestions.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, style = MaterialTheme.typography.bodyMedium)
                            Text("Stock: ${Formatters.number(p.quantity)} / Min: ${Formatters.number(p.minStock)}", style = MaterialTheme.typography.labelMedium, color = hakimColors.royalRed)
                        }
                    }
                }
            }
        }
    }
}
