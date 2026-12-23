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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BusinessCategories
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.viewmodel.AiInsightUiState
import com.example.ui.viewmodel.AiInsightsViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun AiInsightsScreen(
    shopViewModel: ShopViewModel,
    aiViewModel: AiInsightsViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val metrics by shopViewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
    val reportState by aiViewModel.reportState.collectAsStateWithLifecycle()
    val answerState by aiViewModel.answerState.collectAsStateWithLifecycle()

    val bizPreset = BusinessCategories.byId(prefs.businessType)
    var question by remember { mutableStateOf("") }

    val snapshot = remember(metrics, products, customers, bizPreset) {
        val lowItems = products.filter { it.quantity <= it.minStock }.take(8)
            .joinToString(", ") { "${it.name} (${it.quantity} ${it.unit})" }
        val topDue = customers.filter { it.remainingBalance > 0.0 }
            .sortedByDescending { it.remainingBalance }.take(5)
            .joinToString(", ") { "${it.name}: ৳${it.remainingBalance}" }
        """
            Business Category: ${bizPreset.nameEn} (${bizPreset.nameBn})
            Today Sales: ৳${metrics.todaySales}
            Today Profit: ৳${metrics.todayProfit}
            Today Purchases: ৳${metrics.todayPurchases}
            Total Expenses: ৳${metrics.totalExpenses}
            Total Customer Due: ৳${metrics.totalCustomerDue}
            Total Supplier Due: ৳${metrics.totalSupplierDue}
            Cash Balance: ৳${metrics.cashBalance}
            Total Products: ${metrics.totalProducts}, Low Stock Count: ${metrics.lowStockCount}
            Low Stock Items: ${lowItems.ifBlank { "None" }}
            Top Overdue Customers: ${topDue.ifBlank { "None" }}
        """.trimIndent()
    }

    val quickPrompts = if (isBn) {
        listOf(
            "আজকের বিক্রি বাড়াতে কী করব?",
            "কোন পণ্য আগে রিস্টক করা উচিত?",
            "কাস্টমারদের বাকি আদায়ের সহজ উপায় কী?",
            "খরচ কমিয়ে লাভ বাড়ানোর পরামর্শ দাও",
        )
    } else {
        listOf(
            "How can I boost sales today?",
            "Which items should I restock first?",
            "Best way to recover customer dues?",
            "How to reduce expenses and grow profit?",
        )
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "AI বিজনেস ইনসাইট" else "AI Business Insights",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(hakimColors.navyBlue, hakimColors.royalRed)))
                            .padding(18.dp),
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "স্মার্ট বিজনেস বিশ্লেষণ" else "Smart Business Advisor",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${bizPreset.displayName(strings.langCode)} • Sales ${Formatters.currency(metrics.todaySales)} • Due ${Formatters.currency(metrics.totalCustomerDue)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { aiViewModel.generateShopInsights(snapshot, strings.langCode) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = hakimColors.navyBlue),
                                modifier = Modifier.fillMaxWidth().testTag("ai_generate_insights_btn"),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "পূর্ণ AI রিপোর্ট তৈরি করুন" else "Generate Full AI Report", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            when (val st = reportState) {
                is AiInsightUiState.Idle -> Unit
                is AiInsightUiState.Loading -> item {
                    HakimCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(if (isBn) "আপনার দোকানের হিসাব বিশ্লেষণ করা হচ্ছে..." else "Analyzing your shop metrics...")
                        }
                    }
                }
                is AiInsightUiState.Streaming -> item {
                    HakimCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(if (isBn) "রিপোর্ট তৈরি হচ্ছে..." else "Building structured report...")
                        }
                    }
                }
                is AiInsightUiState.Error -> item {
                    HakimCard(containerColor = hakimColors.dangerSoft) {
                        Text(st.message, color = hakimColors.danger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiInsightUiState.Success -> {
                    val report = st.report
                    item {
                        HakimCard(containerColor = hakimColors.navySoft) {
                            Text(report.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = hakimColors.navyBlue)
                            Spacer(Modifier.height(6.dp))
                            Text(report.summary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        InsightBulletCard(
                            title = if (isBn) "স্টক ও রিস্টক পরামর্শ" else "Restock Actions",
                            icon = Icons.Default.Inventory2,
                            items = report.restockActions,
                            accent = hakimColors.royalRed,
                        )
                    }
                    item {
                        InsightBulletCard(
                            title = if (isBn) "বাকি আদায় কৌশল" else "Due Recovery Tips",
                            icon = Icons.Default.Payments,
                            items = report.dueRecoveryTips,
                            accent = hakimColors.warning,
                        )
                    }
                    item {
                        InsightBulletCard(
                            title = if (isBn) "লাভ বাড়ানোর সুযোগ" else "Profit Opportunities",
                            icon = Icons.Default.TrendingUp,
                            items = report.profitOpportunities,
                            accent = hakimColors.success,
                        )
                    }
                }
            }

            item {
                HakimCard {
                    Text(
                        text = if (isBn) "দ্রুত প্রশ্ন করুন" else "Ask a Quick Question",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { p ->
                            OutlinedButton(
                                onClick = {
                                    question = p
                                    aiViewModel.askBusinessQuestion(p, snapshot, strings.langCode)
                                },
                            ) { Text(p, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            label = { Text(if (isBn) "ব্যবসা নিয়ে প্রশ্ন লিখুন..." else "Ask about your shop...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("ai_question_input"),
                        )
                        Button(
                            onClick = { aiViewModel.askBusinessQuestion(question, snapshot, strings.langCode) },
                            modifier = Modifier.height(54.dp).testTag("ai_ask_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }

            when (val ans = answerState) {
                is UiState.Loading -> item {
                    HakimCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(if (isBn) "উত্তর তৈরি হচ্ছে..." else "Thinking...")
                        }
                    }
                }
                is UiState.Error -> item {
                    HakimCard(containerColor = hakimColors.dangerSoft) {
                        Text(ans.message, color = hakimColors.danger)
                    }
                }
                is UiState.Success -> item {
                    HakimCard(containerColor = hakimColors.successSoft) {
                        Text(ans.data, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun InsightBulletCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<String>,
    accent: Color,
) {
    if (items.isEmpty()) return
    HakimCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { line ->
            Text("• $line", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}
