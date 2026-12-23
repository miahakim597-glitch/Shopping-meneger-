package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BusinessCategories
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel
import android.content.Intent

@Composable
fun VariantsBatchesScreen(
    shopViewModel: ShopViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val variants by growthViewModel.variants.collectAsStateWithLifecycle()
    val batches by growthViewModel.batches.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var selectedProductId by remember(products) { mutableStateOf(products.firstOrNull()?.id.orEmpty()) }
    var showAddVariant by remember { mutableStateOf(false) }
    var showAddBatch by remember { mutableStateOf(false) }

    val activeVariants = remember(variants, selectedProductId) {
        if (selectedProductId.isBlank()) variants else variants.filter { it.productId == selectedProductId }
    }
    val activeBatches = remember(batches, selectedProductId) {
        if (selectedProductId.isBlank()) batches else batches.filter { it.productId == selectedProductId }
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "ভ্যারিয়েন্ট ও ব্যাচ ট্র্যাকিং" else "Variants & Batch Tracking",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            if (products.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { if (tab == 0) showAddVariant = true else showAddBatch = true },
                    containerColor = hakimColors.royalRed,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_variant_batch_fab"),
                ) { Icon(Icons.Default.Add, contentDescription = "Add") }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (products.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(products.take(20), key = { it.id }) { p ->
                        FilterChip(
                            selected = p.id == selectedProductId,
                            onClick = { selectedProductId = p.id },
                            label = { Text(p.name, maxLines = 1) },
                        )
                    }
                }
            }
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (isBn) "ভ্যারিয়েন্ট (${activeVariants.size})" else "Variants (${activeVariants.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (isBn) "ব্যাচ ও মেয়াদ (${activeBatches.size})" else "Batches (${activeBatches.size})") })
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tab == 0) {
                    if (activeVariants.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.Inventory, if (isBn) "সাইজ, কালার বা পাওয়ার ভ্যারিয়েন্ট যোগ করুন" else "Add size, color, or wattage variants") }
                    } else {
                        items(activeVariants, key = { it.id }) { v ->
                            HakimCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(v.variantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "SKU: ${v.sku} • Stock: ${Formatters.number(v.stockQty)} • Extra: ${Formatters.currency(v.extraPrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { growthViewModel.deleteVariant(v) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (activeBatches.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.Inventory, if (isBn) "লট নম্বর ও মেয়াদসহ ব্যাচ যোগ করুন" else "Add lot numbers & expiry batches") }
                    } else {
                        val now = System.currentTimeMillis()
                        items(activeBatches, key = { it.id }) { b ->
                            val isExpired = b.expiryDate != null && b.expiryDate < now
                            val isSoon = b.expiryDate != null && !isExpired && b.expiryDate < now + 30L * 86_400_000L
                            HakimCard(
                                containerColor = when {
                                    isExpired -> hakimColors.dangerSoft
                                    isSoon -> hakimColors.warningSoft
                                    else -> MaterialTheme.colorScheme.surface
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Lot: ${b.batchNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Qty: ${Formatters.number(b.quantity)} • Cost: ${Formatters.currency(b.unitCost)}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        b.expiryDate?.let { exp ->
                                            Text(
                                                text = (if (isExpired) "EXPIRED: " else if (isSoon) "EXPIRING SOON: " else "Expiry: ") +
                                                    Formatters.dateShort(exp, strings.langCode),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isExpired) hakimColors.danger else if (isSoon) hakimColors.warning else hakimColors.success,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { growthViewModel.deleteBatch(b) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddVariant) {
        var name by remember { mutableStateOf("") }
        var sku by remember { mutableStateOf("") }
        var extra by remember { mutableStateOf("0") }
        var qty by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showAddVariant = false },
            title = { Text(if (isBn) "নতুন ভ্যারিয়েন্ট যোগ করুন" else "Add Variant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Size / Color / Model") }, singleLine = true)
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU (Optional)") }, singleLine = true)
                    OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Extra Price (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    growthViewModel.saveVariant(selectedProductId, name, sku, extra.toDoubleOrNull() ?: 0.0, qty.toDoubleOrNull() ?: 0.0)
                    showAddVariant = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddVariant = false }) { Text(strings.cancel) } },
        )
    }

    if (showAddBatch) {
        var batchNo by remember { mutableStateOf("") }
        var daysToExpiry by remember { mutableStateOf("180") }
        var qty by remember { mutableStateOf("20") }
        var cost by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddBatch = false },
            title = { Text(if (isBn) "নতুন ব্যাচ / মেয়াদ যোগ করুন" else "Add Batch / Lot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = batchNo, onValueChange = { batchNo = it }, label = { Text("Batch / Lot Number") }, singleLine = true)
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Unit Cost (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = daysToExpiry, onValueChange = { daysToExpiry = it }, label = { Text("Valid Days from Today") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val days = daysToExpiry.toLongOrNull() ?: 0L
                    val exp = if (days > 0) System.currentTimeMillis() + days * 86_400_000L else null
                    growthViewModel.saveBatch(selectedProductId, batchNo, exp, qty.toDoubleOrNull() ?: 0.0, cost.toDoubleOrNull() ?: 0.0)
                    showAddBatch = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddBatch = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun BranchesScreen(
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val branches by growthViewModel.branches.collectAsStateWithLifecycle()
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "মাল্টি-শপ / ব্রাঞ্চ ম্যানেজমেন্ট" else "Multi-Shop & Branches",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_branch_fab"),
            ) { Icon(Icons.Default.Add, contentDescription = "Add Branch") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(branches, key = { it.id }) { br ->
                val isActive = br.id == prefs.activeBranchId
                val preset = BusinessCategories.byId(br.businessType)
                HakimCard(
                    onClick = { growthViewModel.selectActiveBranch(br.id) },
                    containerColor = if (isActive) hakimColors.navySoft else MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(preset.icon, contentDescription = null, tint = if (isActive) hakimColors.royalRed else hakimColors.navyBlue)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(br.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${preset.displayName(strings.langCode)} • ${br.address.ifBlank { "No address" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Target: ${Formatters.currency(br.monthlyTarget)}" + if (br.phone.isNotBlank()) " • ${br.phone}" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoNumberFamily),
                                )
                            }
                        }
                        if (isActive) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = hakimColors.success)
                        } else if (!br.isMain) {
                            IconButton(onClick = { growthViewModel.deleteBranch(br) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("100000") }
        var selectedType by remember { mutableStateOf(prefs.businessType) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isBn) "নতুন ব্রাঞ্চ যোগ করুন" else "Add New Branch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Branch Name") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / Location") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Monthly Target (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BusinessCategories.all.take(6), key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedType == cat.id,
                                onClick = { selectedType = cat.id },
                                label = { Text(cat.displayName(strings.langCode)) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    growthViewModel.saveBranch(null, name, address, phone, selectedType, target.toDoubleOrNull() ?: 0.0)
                    showAddDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun QuotationsScreen(
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val docs by growthViewModel.quotations.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    val activeType = if (tab == 0) "QUOTATION" else "CHALLAN"
    val filtered = remember(docs, activeType) { docs.filter { it.docType == activeType } }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "কোটেশন ও ডেলিভারি চালান" else "Quotations & Challans",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_quotation_fab"),
            ) { Icon(Icons.Default.Add, contentDescription = "Create") }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (isBn) "কোটেশন" else "Quotations") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (isBn) "ডেলিভারি চালান" else "Delivery Challans") })
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyListPlaceholder(
                            if (tab == 0) Icons.Default.Description else Icons.Default.LocalShipping,
                            if (isBn) "নতুন তৈরি করতে + বাটনে চাপুন" else "Tap + to create your first document",
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { doc ->
                        HakimCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${doc.quoteNo} • ${doc.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(doc.itemsSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    Text(
                                        "Total: ${Formatters.currency(doc.totalAmount)} • Advance: ${Formatters.currency(doc.advancePaid)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoNumberFamily),
                                        color = hakimColors.navyBlue,
                                    )
                                }
                                Text(
                                    doc.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (doc.status == "DELIVERED" || doc.status == "ACCEPTED") hakimColors.success else hakimColors.royalRed,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val nextStatus = if (doc.docType == "CHALLAN") "DELIVERED" else "ACCEPTED"
                                        growthViewModel.updateQuotationStatus(doc, nextStatus)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text(if (doc.docType == "CHALLAN") "Mark Delivered" else "Accept") }
                                IconButton(
                                    onClick = {
                                        val shareText = buildString {
                                            appendLine("HAKIM SHOP MANAGER - ${doc.quoteNo} (${doc.docType})")
                                            appendLine("Customer: ${doc.customerName} ${doc.customerPhone}")
                                            if (doc.deliveryAddress.isNotBlank()) appendLine("Address: ${doc.deliveryAddress}")
                                            appendLine("Items: ${doc.itemsSummary}")
                                            appendLine("Total: ${Formatters.currency(doc.totalAmount)}")
                                            appendLine("Advance: ${Formatters.currency(doc.advancePaid)}")
                                            appendLine("Status: ${doc.status}")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, doc.quoteNo))
                                    },
                                ) { Icon(Icons.Default.Share, contentDescription = "Share", tint = hakimColors.navyBlue) }
                                IconButton(onClick = { growthViewModel.deleteQuotation(doc) }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var subtotal by remember { mutableStateOf("") }
        var discount by remember { mutableStateOf("0") }
        var advance by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(if (activeType == "CHALLAN") "New Delivery Challan" else "New Quotation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Delivery Address") }, singleLine = true)
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Items (e.g. 5x Rice, 2x Oil)") }, minLines = 2)
                    OutlinedTextField(value = subtotal, onValueChange = { subtotal = it }, label = { Text("Subtotal (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Disc (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = advance, onValueChange = { advance = it }, label = { Text("Advance (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    growthViewModel.saveQuotation(
                        activeType, name, phone, address, summary,
                        subtotal.toDoubleOrNull() ?: 0.0,
                        discount.toDoubleOrNull() ?: 0.0,
                        advance.toDoubleOrNull() ?: 0.0,
                        "",
                    )
                    showCreate = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun LoyaltyVouchersScreen(
    shopViewModel: ShopViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()
    val loyaltyTxs by growthViewModel.loyaltyTransactions.collectAsStateWithLifecycle()
    val vouchers by growthViewModel.vouchers.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var showAddVoucher by remember { mutableStateOf(false) }
    var pointsRateInput by remember(prefs.loyaltyPointsPer100) { mutableStateOf(prefs.loyaltyPointsPer100.toString()) }

    val customerPoints = remember(loyaltyTxs) {
        loyaltyTxs.groupBy { it.customerId }.mapValues { (_, list) -> list.sumOf { it.pointsDelta } }
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "লয়্যালটি পয়েন্ট ও ভাউচার" else "Loyalty & Vouchers",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            if (tab == 1) {
                FloatingActionButton(
                    onClick = { showAddVoucher = true },
                    containerColor = hakimColors.royalRed,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_voucher_fab"),
                ) { Icon(Icons.Default.Add, contentDescription = "Add Voucher") }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (isBn) "লয়্যালটি পয়েন্ট" else "Loyalty Points") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (isBn) "ভাউচার (${vouchers.size})" else "Vouchers (${vouchers.size})") })
            }
            if (tab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        HakimCard(containerColor = hakimColors.navySoft) {
                            Text(
                                text = if (isBn) "পয়েন্ট নিয়ম (প্রতি ১০০৳ কেনাকাটায়)" else "Points Rule (per ৳100 spent)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = pointsRateInput,
                                    onValueChange = { pointsRateInput = it },
                                    label = { Text("Points / ৳100") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = { growthViewModel.saveLoyaltyConfig(pointsRateInput.toIntOrNull() ?: 2, 1.0) }) {
                                    Text(strings.save)
                                }
                            }
                        }
                    }
                    if (customers.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.Star, strings.noDataYet) }
                    } else {
                        items(customers.take(25), key = { it.id }) { cust ->
                            val pts = (cust.totalPurchases / 100.0 * prefs.loyaltyPointsPer100).toInt() + (customerPoints[cust.id] ?: 0)
                            val tier = when {
                                pts >= 500 -> "PLATINUM"
                                pts >= 200 -> "GOLD"
                                pts >= 50 -> "SILVER"
                                else -> "BRONZE"
                            }
                            HakimCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${cust.name} • $tier", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "$pts pts • Spent ${Formatters.currency(cust.totalPurchases)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = { growthViewModel.recordLoyaltyPoints(cust.id, cust.name, 10, "Bonus Reward") }) {
                                            Text("+10")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (pts >= 10) growthViewModel.recordLoyaltyPoints(cust.id, cust.name, -10, "Discount Redeem")
                                            },
                                        ) { Text("-10") }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (vouchers.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.CardGiftcard, if (isBn) "নতুন ডিসকাউন্ট ভাউচার যোগ করুন" else "Create promo vouchers for repeat buyers") }
                    } else {
                        items(vouchers, key = { it.id }) { v ->
                            HakimCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${v.code} — ${v.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val desc = if (v.discountType == "PERCENT") "${v.discountValue}% off" else Formatters.currency(v.discountValue) + " off"
                                        Text(
                                            "$desc • Min ${Formatters.currency(v.minOrderAmount)} • Used ${v.usedCount}/${v.maxUses}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(checked = v.isActive, onCheckedChange = { growthViewModel.toggleVoucherActive(v) })
                                    IconButton(onClick = { growthViewModel.deleteVoucher(v) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddVoucher) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("50") }
        var minOrder by remember { mutableStateOf("500") }
        var isPercent by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddVoucher = false },
            title = { Text(if (isBn) "নতুন ভাউচার তৈরি করুন" else "Create Voucher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. EID100)") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Offer Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isPercent, onClick = { isPercent = false }, label = { Text("Fixed ৳") })
                        FilterChip(selected = isPercent, onClick = { isPercent = true }, label = { Text("Percent %") })
                    }
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Discount Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = minOrder, onValueChange = { minOrder = it }, label = { Text("Min Order (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    growthViewModel.saveVoucher(code, title, if (isPercent) "PERCENT" else "FIXED", value.toDoubleOrNull() ?: 0.0, minOrder.toDoubleOrNull() ?: 0.0, 100)
                    showAddVoucher = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddVoucher = false }) { Text(strings.cancel) } },
        )
    }
}
