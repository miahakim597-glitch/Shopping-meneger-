package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.core.SecurityUtils
import com.example.data.local.CustomerEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.PhotoPickerControls
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.PdfAndCsvGenerator
import com.example.utils.QrAndReminderHelper

@Composable
fun CustomersScreen(
    shopViewModel: ShopViewModel,
    initialTab: Int = 0,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val payments by shopViewModel.payments.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var ledgerCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var collectCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(customers, search, selectedTab) {
        val q = search.trim()
        customers.filter { c ->
            val matchSearch = q.isEmpty() || c.name.contains(q, true) || c.phone.contains(q, true)
            val matchTab = if (selectedTab == 1) c.remainingBalance > 0.0 else true
            matchSearch && matchTab
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab != 2) {
                FloatingActionButton(
                    onClick = { editingCustomer = null; showForm = true },
                    containerColor = hakimColors.royalRed,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_customer_fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addCustomer)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.customersTitle) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.overdueCustomers) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.paymentHistory) })
            }

            if (selectedTab == 2) {
                val custPayments = payments.filter { it.partyType == "CUSTOMER" }
                if (custPayments.isEmpty()) {
                    EmptyListPlaceholder(Icons.Default.Payments, strings.noDataYet)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(custPayments, key = { it.id }) { p ->
                            HakimCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.partyName, style = MaterialTheme.typography.titleSmall)
                                        Text("${p.paymentMethod} • ${Formatters.dateTime(p.date, strings.langCode)}", style = MaterialTheme.typography.bodySmall)
                                        if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        Formatters.currency(p.amount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                        color = hakimColors.success,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text(strings.search) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (filtered.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.People, strings.noDataYet) }
                    } else {
                        items(filtered, key = { it.id }) { c ->
                            HakimCard(onClick = { ledgerCustomer = c }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!c.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(c.photoUri),
                                            contentDescription = c.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(48.dp).clip(CircleShape),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${c.phone} • ${c.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(strings.remainingBalance, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            Formatters.currency(c.remainingBalance),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                            color = if (c.remainingBalance > 0.0) hakimColors.royalRed else hakimColors.success,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(onClick = { ledgerCustomer = c }) {
                                        Text(strings.ledger)
                                    }
                                    if (c.remainingBalance > 0.0) {
                                        Button(
                                            onClick = { collectCustomer = c },
                                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                                        ) {
                                            Text(strings.collectDue)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (c.phone.isBlank()) {
                                                    shopViewModel.showToast(
                                                        if (isBn) "প্রথমে ক্রেতার মোবাইল নম্বর যোগ করুন" else "Add customer mobile number first"
                                                    )
                                                } else {
                                                    val msg = QrAndReminderHelper.formatReminderMessage(
                                                        template = if (isBn) prefs.reminderTemplateBn else prefs.reminderTemplateEn,
                                                        customerName = c.name,
                                                        dueAmount = c.remainingBalance,
                                                        dueDateMillis = c.nextDueDate,
                                                        langCode = strings.langCode,
                                                    )
                                                    QrAndReminderHelper.openSmsReminder(context, c.phone, msg)
                                                        .onFailure { err ->
                                                            shopViewModel.showToast(err.localizedMessage ?: "SMS unavailable")
                                                        }
                                                }
                                            },
                                            modifier = Modifier.testTag("customer_sms_btn_${c.id}"),
                                        ) {
                                            Icon(
                                                Icons.Default.Sms,
                                                contentDescription = strings.sendSmsReminder,
                                                tint = hakimColors.navyBlue,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { editingCustomer = c; showForm = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = hakimColors.navyBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        CustomerFormDialog(
            existing = editingCustomer,
            onSave = { cust, isNew ->
                shopViewModel.saveCustomer(cust, isNew)
                showForm = false
            },
            onDismiss = { showForm = false },
        )
    }

    collectCustomer?.let { c ->
        CollectDueDialog(
            customer = c,
            shopViewModel = shopViewModel,
            onDismiss = { collectCustomer = null },
        )
    }

    ledgerCustomer?.let { c ->
        CustomerLedgerDialog(
            customerId = c.id,
            shopViewModel = shopViewModel,
            onCollectDue = { collectCustomer = c },
            onDismiss = { ledgerCustomer = null },
        )
    }
}

@Composable
private fun CustomerFormDialog(
    existing: CustomerEntity?,
    onSave: (CustomerEntity, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val isNew = existing == null

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var prevBalance by remember { mutableStateOf(existing?.previousBalance?.toString() ?: "0") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var photoErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) strings.addCustomer else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoPickerControls(
                    currentUri = photoUri,
                    storagePrefix = "customer",
                    label = strings.selectImage,
                    onPhotoSelected = { photoUri = it; photoErr = null },
                    onError = { photoErr = it },
                )
                photoErr?.let { Text(it, color = hakimColors.danger, style = MaterialTheme.typography.labelSmall) }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.customerName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("cust_name_input"))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (isNew) {
                    OutlinedTextField(value = prevBalance, onValueChange = { prevBalance = it }, label = { Text(strings.previousBalance) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val prev = prevBalance.toDoubleOrNull() ?: 0.0
                    val entity = (existing ?: CustomerEntity(
                        id = SecurityUtils.newId("cus"),
                        name = "",
                        phone = "",
                        address = "",
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                    )).copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        photoUri = photoUri,
                        previousBalance = if (isNew) prev else existing.previousBalance,
                    )
                    onSave(entity, isNew)
                },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                modifier = Modifier.testTag("save_customer_btn"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun CollectDueDialog(
    customer: CustomerEntity,
    shopViewModel: ShopViewModel,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()

    var amountText by remember { mutableStateOf(Formatters.number(customer.remainingBalance).replace(",", "")) }
    var method by remember { mutableStateOf("CASH") }
    var selectedAccount by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.collectDue}: ${customer.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${strings.remainingBalance}: ${Formatters.currency(customer.remainingBalance)}", style = MaterialTheme.typography.titleSmall, color = hakimColors.royalRed)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Payment Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("collect_due_amount_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("CASH", "BKASH", "NAGAD", "ROCKET", "BANK")) { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }
                if (accounts.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(accounts, key = { it.id }) { acc ->
                            FilterChip(selected = selectedAccount?.id == acc.id, onClick = { selectedAccount = acc }, label = { Text(acc.name) })
                        }
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: return@Button
                    shopViewModel.collectCustomerDue(
                        customerId = customer.id,
                        amount = amt,
                        paymentMethod = method,
                        accountId = selectedAccount?.id ?: "acc_cash",
                        note = note,
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                modifier = Modifier.testTag("confirm_collect_due_btn"),
            ) { Text(strings.confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun CustomerLedgerDialog(
    customerId: String,
    shopViewModel: ShopViewModel,
    onCollectDue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val context = LocalContext.current
    val customer by shopViewModel.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
    val ledger by shopViewModel.observeCustomerLedger(customerId).collectAsStateWithLifecycle(initialValue = emptyList())

    val c = customer ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${c.name} • ${strings.ledger}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${strings.totalPurchases}: ${Formatters.currency(c.totalPurchases)}")
                Text("${strings.totalPayments}: ${Formatters.currency(c.totalPayments)}")
                Text("${strings.remainingBalance}: ${Formatters.currency(c.remainingBalance)}", color = hakimColors.royalRed, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        val pdf = PdfAndCsvGenerator.generateCustomerStatementPdf(context, c, ledger)
                        PdfAndCsvGenerator.shareFile(context, pdf, "application/pdf", strings.exportPdf)
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    if (c.phone.isNotBlank() && c.remainingBalance > 0.0) {
                        val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
                        val reminderMsg = QrAndReminderHelper.formatReminderMessage(
                            template = if (strings.langCode == "bn") prefs.reminderTemplateBn else prefs.reminderTemplateEn,
                            customerName = c.name,
                            dueAmount = c.remainingBalance,
                            dueDateMillis = c.nextDueDate,
                            langCode = strings.langCode,
                        )
                        OutlinedButton(onClick = {
                            QrAndReminderHelper.openSmsReminder(context, c.phone, reminderMsg)
                                .onFailure { err ->
                                    shopViewModel.showToast(err.localizedMessage ?: "SMS unavailable")
                                }
                        }) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SMS")
                        }
                        OutlinedButton(onClick = {
                            QrAndReminderHelper.openWhatsAppReminder(context, c.phone, reminderMsg)
                                .onFailure { err ->
                                    shopViewModel.showToast(err.localizedMessage ?: "WhatsApp unavailable")
                                }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WA")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                if (ledger.isEmpty()) {
                    Text(strings.noDataYet, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    ledger.forEach { tx ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.type, style = MaterialTheme.typography.labelLarge)
                                Text(tx.note, style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.dateTime(tx.date, strings.langCode), style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.currency(tx.amount), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoNumberFamily))
                                Text("Bal: ${Formatters.currency(tx.balanceAfter)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            if (c.remainingBalance > 0.0) {
                Button(
                    onClick = { onDismiss(); onCollectDue() },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.collectDue) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
