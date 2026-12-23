package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.components.PhotoPickerControls
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel

@Composable
fun CashbookScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val entries by shopViewModel.cashbook.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()

    var period by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY
    var showEditOpening by remember { mutableStateOf(false) }

    val startMillis = when (period) {
        "WEEKLY" -> Formatters.startOfWeekMillis()
        "MONTHLY" -> Formatters.startOfMonthMillis()
        else -> Formatters.startOfTodayMillis()
    }
    val filtered = remember(entries, startMillis) { entries.filter { it.date >= startMillis } }
    val cashIn = filtered.filter { it.type == "CASH_IN" }.sumOf { it.amount }
    val cashOut = filtered.filter { it.type == "CASH_OUT" }.sumOf { it.amount }
    val closingBalance = prefs.openingCash + cashIn - cashOut

    Scaffold(
        topBar = { HakimSubScreenTopBar(strings.cashbookTitle, onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = period == "DAILY", onClick = { period = "DAILY" }, label = { Text(strings.daily) })
                    FilterChip(selected = period == "WEEKLY", onClick = { period = "WEEKLY" }, label = { Text(strings.weekly) })
                    FilterChip(selected = period == "MONTHLY", onClick = { period = "MONTHLY" }, label = { Text(strings.monthly) })
                }
            }

            item {
                HakimCard(containerColor = hakimColors.navyBlue) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.closingBalance, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.85f))
                        TextButton(onClick = { showEditOpening = true }) {
                            Text("Edit Opening", color = Color.White)
                        }
                    }
                    Text(
                        Formatters.currency(closingBalance),
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(strings.openingBalance, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text(Formatters.currency(prefs.openingCash), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily), color = Color.White)
                        }
                        Column {
                            Text(strings.totalCashIn, style = MaterialTheme.typography.labelSmall, color = Color(0xFF86EFAC))
                            Text("+ ${Formatters.currency(cashIn)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily), color = Color(0xFF86EFAC))
                        }
                        Column {
                            Text(strings.totalCashOut, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCA5A5))
                            Text("- ${Formatters.currency(cashOut)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily), color = Color(0xFFFCA5A5))
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.AccountBalanceWallet, strings.noDataYet) }
            } else {
                items(filtered, key = { it.id }) { e ->
                    HakimCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${e.category} • ${e.description}", style = MaterialTheme.typography.titleSmall)
                                Text(Formatters.dateTime(e.date, strings.langCode), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                (if (e.type == "CASH_IN") "+ " else "- ") + Formatters.currency(e.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                color = if (e.type == "CASH_IN") hakimColors.success else hakimColors.royalRed,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditOpening) {
        var openText by remember { mutableStateOf(Formatters.number(prefs.openingCash).replace(",", "")) }
        AlertDialog(
            onDismissRequest = { showEditOpening = false },
            title = { Text(strings.openingBalance) },
            text = {
                OutlinedTextField(
                    value = openText,
                    onValueChange = { openText = it },
                    label = { Text("Opening Balance (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.setOpeningCash(openText.toDoubleOrNull() ?: 0.0)
                        showEditOpening = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditOpening = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun ExpensesScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val expenses by shopViewModel.expenses.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    val todayStart = Formatters.startOfTodayMillis()
    val monthStart = Formatters.startOfMonthMillis()
    val dailyTotal = expenses.filter { it.date >= todayStart }.sumOf { it.amount }
    val monthlyTotal = expenses.filter { it.date >= monthStart }.sumOf { it.amount }

    Scaffold(
        topBar = { HakimSubScreenTopBar(strings.expensesTitle, onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addExpense)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HakimCard(modifier = Modifier.weight(1f)) {
                        Text(strings.daily, style = MaterialTheme.typography.labelMedium)
                        Text(Formatters.currency(dailyTotal), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold), color = hakimColors.royalRed)
                    }
                    HakimCard(modifier = Modifier.weight(1f)) {
                        Text(strings.monthly, style = MaterialTheme.typography.labelMedium)
                        Text(Formatters.currency(monthlyTotal), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold), color = hakimColors.navyBlue)
                    }
                }
            }

            if (expenses.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.MoneyOff, strings.noDataYet) }
            } else {
                items(expenses, key = { it.id }) { e ->
                    HakimCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!e.receiptImageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = Uri.parse(e.receiptImageUri),
                                    contentDescription = e.category,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${e.category} • ${e.description}", style = MaterialTheme.typography.titleSmall)
                                Text("${e.paymentMethod} • ${Formatters.dateTime(e.date, strings.langCode)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                Formatters.currency(e.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                color = hakimColors.royalRed,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var category by remember { mutableStateOf("Rent") }
        var desc by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("CASH") }
        var account by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }
        var receiptUri by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addExpense) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Rent", "Electricity", "Transport", "Packaging", "Maintenance", "Other")) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.description) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(accounts, key = { it.id }) { a ->
                            FilterChip(selected = account?.id == a.id, onClick = { account = a; method = a.accountType }, label = { Text(a.name) })
                        }
                    }
                    PhotoPickerControls(
                        currentUri = receiptUri,
                        storagePrefix = "receipt",
                        label = if (strings.langCode == "bn") "রসিদের ছবি সংযুক্ত করুন" else "Attach Receipt Photo",
                        onPhotoSelected = { receiptUri = it },
                        onError = { shopViewModel.showToast(it) },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        shopViewModel.addExpense(category, desc, amt, method, account?.id ?: "acc_cash", receiptUri)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } },
        )
    }
}
