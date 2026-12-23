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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.core.SecurityUtils
import com.example.data.local.SupplierEntity
import com.example.data.repository.PurchaseLineInput
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.PdfAndCsvGenerator

@Composable
fun SuppliersScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val context = LocalContext.current
    val suppliers by shopViewModel.suppliers.collectAsStateWithLifecycle()
    val purchases by shopViewModel.purchases.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()

    var showAdd by remember { mutableStateOf(false) }
    var paySupplier by remember { mutableStateOf<SupplierEntity?>(null) }

    Scaffold(
        topBar = { HakimSubScreenTopBar(strings.suppliersTitle, onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_supplier_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addSupplier)
            }
        }
    ) { padding ->
        if (suppliers.isEmpty()) {
            EmptyListPlaceholder(Icons.Default.Storefront, strings.noDataYet, Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(suppliers, key = { it.id }) { s ->
                    HakimCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.name, style = MaterialTheme.typography.titleMedium)
                                Text("${s.phone} • ${s.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${strings.totalPurchases}: ${Formatters.currency(s.totalPurchases)} | Paid: ${Formatters.currency(s.totalPayments)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(strings.supplierDue, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    Formatters.currency(s.remainingDue),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                    color = if (s.remainingDue > 0.0) hakimColors.royalRed else hakimColors.success,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val pdf = PdfAndCsvGenerator.generateSupplierStatementPdf(context, s, purchases)
                                PdfAndCsvGenerator.shareFile(context, pdf, "application/pdf", strings.exportPdf)
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                            if (s.remainingDue > 0.0) {
                                Button(
                                    onClick = { paySupplier = s },
                                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                                ) { Text(strings.paySupplier) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addSupplier) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Supplier Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val now = System.currentTimeMillis()
                        shopViewModel.saveSupplier(
                            SupplierEntity(
                                id = SecurityUtils.newId("sup"),
                                name = name.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                createdAt = now,
                                updatedAt = now,
                            )
                        )
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } },
        )
    }

    paySupplier?.let { sup ->
        var amountText by remember { mutableStateOf(Formatters.number(sup.remainingDue).replace(",", "")) }
        var method by remember { mutableStateOf("CASH") }
        var account by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { paySupplier = null },
            title = { Text("${strings.paySupplier}: ${sup.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("CASH", "BANK", "BKASH", "NAGAD")) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(accounts, key = { it.id }) { a ->
                            FilterChip(selected = account?.id == a.id, onClick = { account = a }, label = { Text(a.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        shopViewModel.paySupplierDue(sup.id, amt, method, account?.id ?: "acc_cash", "Supplier payment")
                        paySupplier = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { paySupplier = null }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun PurchasesScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val suppliers by shopViewModel.suppliers.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val purchases by shopViewModel.purchases.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    val lines = remember { mutableStateListOf<PurchaseLineInput>() }
    var discountText by remember { mutableStateOf("0") }
    var extraExpenseText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var selectedAccount by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }
    var showAddLine by remember { mutableStateOf(false) }

    val subtotal = lines.sumOf { it.quantity * it.unitCost }
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val extra = extraExpenseText.toDoubleOrNull() ?: 0.0
    val total = (subtotal - discount + extra).coerceAtLeast(0.0)
    val paid = if (paidText.isBlank()) total else (paidText.toDoubleOrNull() ?: total).coerceIn(0.0, total)
    val due = (total - paid).coerceAtLeast(0.0)

    Scaffold(
        topBar = { HakimSubScreenTopBar(strings.purchasesTitle, onBack) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.createPurchase) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History (${purchases.size})") })
            }

            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        HakimCard {
                            Text("Select Supplier", style = MaterialTheme.typography.titleSmall)
                            if (suppliers.isEmpty()) {
                                Text("Add a supplier first in Suppliers screen.", style = MaterialTheme.typography.bodySmall, color = hakimColors.royalRed)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(suppliers, key = { it.id }) { s ->
                                        FilterChip(selected = selectedSupplier?.id == s.id, onClick = { selectedSupplier = s }, label = { Text(s.name) })
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showAddLine = true },
                                enabled = products.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Product Line")
                            }
                        }
                    }

                    items(lines) { line ->
                        HakimCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.product.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${Formatters.number(line.quantity)} × ${Formatters.currency(line.unitCost)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(Formatters.currency(line.quantity * line.unitCost), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily))
                            }
                        }
                    }

                    if (lines.isNotEmpty()) {
                        item {
                            HakimCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = discountText, onValueChange = { discountText = it }, label = { Text(strings.discount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = extraExpenseText, onValueChange = { extraExpenseText = it }, label = { Text(strings.additionalExpenses) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text(strings.paidAmount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("CASH", "BANK", "BKASH", "DUE")) { m ->
                                        FilterChip(selected = method == m, onClick = { method = m; if (m == "DUE") paidText = "0" }, label = { Text(m) })
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(accounts, key = { it.id }) { a ->
                                        FilterChip(selected = selectedAccount?.id == a.id, onClick = { selectedAccount = a }, label = { Text(a.name) })
                                    }
                                }
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                Text("Total: ${Formatters.currency(total)} | Paid: ${Formatters.currency(paid)} | Due: ${Formatters.currency(due)}", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val sup = selectedSupplier ?: return@Button
                                        shopViewModel.completePurchase(
                                            supplier = sup,
                                            lines = lines.toList(),
                                            discount = discount,
                                            additionalExpenses = extra,
                                            paidAmount = paid,
                                            paymentMethod = method,
                                            accountId = selectedAccount?.id ?: "acc_cash",
                                            note = "",
                                            onComplete = { lines.clear(); paidText = "" },
                                        )
                                    },
                                    enabled = selectedSupplier != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) { Text(strings.save) }
                            }
                        }
                    }
                }
            } else {
                if (purchases.isEmpty()) {
                    EmptyListPlaceholder(Icons.Default.AddShoppingCart, strings.noDataYet)
                } else {
                    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(purchases, key = { it.id }) { p ->
                            HakimCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${p.invoiceNo} • ${p.supplierName}", style = MaterialTheme.typography.titleSmall)
                                        Text(Formatters.dateTime(p.date, strings.langCode), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(Formatters.currency(p.totalAmount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily))
                                        if (p.remainingDue > 0.0) {
                                            Text("Due: ${Formatters.currency(p.remainingDue)}", style = MaterialTheme.typography.labelSmall, color = hakimColors.royalRed)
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

    if (showAddLine && products.isNotEmpty()) {
        var picked by remember { mutableStateOf(products.first()) }
        var qtyText by remember { mutableStateOf("1") }
        var costText by remember { mutableStateOf(products.first().purchasePrice.toString()) }
        AlertDialog(
            onDismissRequest = { showAddLine = false },
            title = { Text("Add Purchase Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(products, key = { it.id }) { prod ->
                            FilterChip(
                                selected = picked.id == prod.id,
                                onClick = { picked = prod; costText = prod.purchasePrice.toString() },
                                label = { Text(prod.name) },
                            )
                        }
                    }
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text(strings.purchasePrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val q = qtyText.toDoubleOrNull() ?: return@Button
                        val c = costText.toDoubleOrNull() ?: return@Button
                        lines.add(PurchaseLineInput(picked, q, c))
                        showAddLine = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { showAddLine = false }) { Text(strings.cancel) } },
        )
    }
}
