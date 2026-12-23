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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.local.BankAccountEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel

@Composable
fun BankAccountsScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()
    val transactions by shopViewModel.bankTransactions.collectAsStateWithLifecycle()

    var showAddAccount by remember { mutableStateOf(false) }
    var depositWithdrawTarget by remember { mutableStateOf<Pair<BankAccountEntity, Boolean>?>(null) }
    var showTransfer by remember { mutableStateOf(false) }

    val totalBalance = accounts.sumOf { it.balance }

    Scaffold(
        topBar = { HakimSubScreenTopBar(strings.bankAccountsTitle, onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddAccount = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addAccount)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                HakimCard(containerColor = hakimColors.navyBlue) {
                    Text("Total Combined Balance", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    Text(
                        Formatters.currency(totalBalance),
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    if (accounts.size >= 2) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { showTransfer = true },
                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            Text("  ${strings.transfer}")
                        }
                    }
                }
            }

            items(accounts, key = { it.id }) { acc ->
                HakimCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleMedium)
                            Text("${acc.accountType} • ${acc.accountNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            Formatters.currency(acc.balance),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                            color = hakimColors.navyBlue,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { depositWithdrawTarget = acc to true }) { Text(strings.deposit) }
                        OutlinedButton(onClick = { depositWithdrawTarget = acc to false }) { Text(strings.withdraw) }
                    }
                }
            }

            item {
                Text("Transaction History", style = MaterialTheme.typography.titleMedium)
            }
            if (transactions.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.AccountBalance, strings.noDataYet) }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    HakimCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tx.accountName} • ${tx.type}", style = MaterialTheme.typography.titleSmall)
                                Text("${tx.note} • ${Formatters.dateTime(tx.date, strings.langCode)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                Formatters.currency(tx.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily),
                                color = if (tx.type.contains("IN") || tx.type == "DEPOSIT") hakimColors.success else hakimColors.royalRed,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAccount) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("BKASH") }
        var number by remember { mutableStateOf("") }
        var balanceText by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddAccount = false },
            title = { Text(strings.addAccount) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("CASH", "BANK", "BKASH", "NAGAD", "ROCKET", "OTHER")) { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Account / Wallet No (No PINs)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = balanceText, onValueChange = { balanceText = it }, label = { Text("Opening Balance (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        shopViewModel.addBankAccount(name, type, number, balanceText.toDoubleOrNull() ?: 0.0)
                        showAddAccount = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddAccount = false }) { Text(strings.cancel) } },
        )
    }

    depositWithdrawTarget?.let { (acc, isDeposit) ->
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { depositWithdrawTarget = null },
            title = { Text("${if (isDeposit) strings.deposit else strings.withdraw}: ${acc.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        shopViewModel.recordBankDepositOrWithdraw(acc, amt, isDeposit, note)
                        depositWithdrawTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { depositWithdrawTarget = null }) { Text(strings.cancel) } },
        )
    }

    if (showTransfer && accounts.size >= 2) {
        var from by remember { mutableStateOf(accounts[0]) }
        var to by remember { mutableStateOf(accounts[1]) }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTransfer = false },
            title = { Text(strings.transfer) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(accounts, key = { it.id }) { a ->
                            FilterChip(selected = from.id == a.id, onClick = { from = a }, label = { Text(a.name) })
                        }
                    }
                    Text("To:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(accounts, key = { it.id }) { a ->
                            FilterChip(selected = to.id == a.id, onClick = { to = a }, label = { Text(a.name) })
                        }
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        shopViewModel.transferFunds(from, to, amt, note)
                        showTransfer = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { showTransfer = false }) { Text(strings.cancel) } },
        )
    }
}
