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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.local.BankAccountEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimCircularLogo
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.PdfAndCsvGenerator
import kotlinx.coroutines.launch

@Composable
fun SalesPosScreen(shopViewModel: ShopViewModel) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var invoiceSale by remember { mutableStateOf<SaleEntity?>(null) }
    var returnSale by remember { mutableStateOf<SaleEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.posTitle) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.salesHistory) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.returnExchange) })
        }

        when (selectedTab) {
            0 -> PosRegisterTab(
                shopViewModel = shopViewModel,
                onSaleCompleted = { invoiceSale = it },
            )
            1 -> SalesHistoryTab(
                shopViewModel = shopViewModel,
                onViewInvoice = { invoiceSale = it },
                onReturnClick = { returnSale = it; selectedTab = 2 },
            )
            2 -> ReturnsTab(
                shopViewModel = shopViewModel,
                preselectedSale = returnSale,
                onClearPreselected = { returnSale = null },
            )
        }
    }

    invoiceSale?.let { sale ->
        InvoicePreviewDialog(
            sale = sale,
            shopViewModel = shopViewModel,
            onDismiss = { invoiceSale = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosRegisterTab(
    shopViewModel: ShopViewModel,
    onSaleCompleted: (SaleEntity) -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()
    val cart by shopViewModel.cart.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var wholesaleMode by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var discountText by remember { mutableStateOf("0") }
    var taxRateText by remember(prefs.defaultTaxRate) { mutableStateOf(Formatters.number(prefs.defaultTaxRate)) }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var selectedAccount by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }
    var paidText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val subtotal = cart.sumOf { it.quantity * it.unitPrice }
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val taxRate = taxRateText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 0.0
    val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
    val taxAmount = afterDiscount * (taxRate / 100.0)
    val grandTotal = afterDiscount + taxAmount
    val paidAmount = when (paymentMethod) {
        "DUE" -> 0.0
        "PARTIAL" -> (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
        else -> if (paidText.isBlank()) grandTotal else (paidText.toDoubleOrNull() ?: grandTotal).coerceIn(0.0, grandTotal)
    }
    val dueAmount = (grandTotal - paidAmount).coerceAtLeast(0.0)

    val filteredProducts = remember(products, query) {
        val q = query.trim()
        if (q.isEmpty()) products
        else products.filter {
            it.name.contains(q, true) || it.code.contains(q, true) || it.barcode.contains(q, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchProductOrBarcode) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("pos_search_input"),
                )
                IconButton(
                    onClick = { showScanner = true },
                    modifier = Modifier.testTag("pos_scan_barcode_btn"),
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode, tint = hakimColors.royalRed)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Wholesale Price", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = wholesaleMode, onCheckedChange = { wholesaleMode = it })
            }
        }

        // Quick-add horizontal product cards
        item {
            if (filteredProducts.isEmpty()) {
                EmptyListPlaceholder(Icons.Default.PointOfSale, strings.noDataYet)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredProducts, key = { it.id }) { p ->
                        val price = if (wholesaleMode && p.wholesalePrice > 0.0) p.wholesalePrice else p.sellingPrice
                        Surface(
                            onClick = { shopViewModel.addToCart(p, wholesaleMode) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, hakimColors.cardBorder),
                            modifier = Modifier.width(155.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    Formatters.currency(price),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MonoNumberFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = hakimColors.royalRed,
                                )
                                Text(
                                    "Stock: ${Formatters.number(p.quantity)} ${p.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (p.quantity <= p.minStock) hakimColors.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cart Section
        item {
            HakimCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.cart} (${cart.size})", style = MaterialTheme.typography.titleMedium)
                    if (cart.isNotEmpty()) {
                        TextButton(onClick = { shopViewModel.clearCart() }) {
                            Text(strings.delete, color = hakimColors.danger)
                        }
                    }
                }
                if (cart.isEmpty()) {
                    Text(
                        strings.emptyCart,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    cart.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${Formatters.currency(item.unitPrice)} × ${Formatters.number(item.quantity)} = ${Formatters.currency(item.unitPrice * item.quantity)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                                )
                            }
                            IconButton(onClick = { shopViewModel.updateCartItemQty(item.product.id, item.quantity - 1.0) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease")
                            }
                            Text(Formatters.number(item.quantity), style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { shopViewModel.updateCartItemQty(item.product.id, item.quantity + 1.0) }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase")
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Checkout Card
        if (cart.isNotEmpty()) {
            item {
                HakimCard {
                    ExposedDropdownMenuBox(
                        expanded = customerMenuExpanded,
                        onExpandedChange = { customerMenuExpanded = !customerMenuExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: strings.walkInCustomer,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectCustomer) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(customerMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenuExpanded,
                            onDismissRequest = { customerMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.walkInCustomer) },
                                onClick = { selectedCustomer = null; customerMenuExpanded = false },
                            )
                            customers.forEach { cust ->
                                DropdownMenuItem(
                                    text = { Text("${cust.name} (${cust.phone})") },
                                    onClick = { selectedCustomer = cust; customerMenuExpanded = false },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            label = { Text(strings.discount) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = taxRateText,
                            onValueChange = { taxRateText = it },
                            label = { Text(strings.taxPercent) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(strings.paymentMethod, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("CASH", "PARTIAL", "DUE", "BKASH", "NAGAD", "BANK").take(4).forEach { m ->
                            FilterChip(
                                selected = paymentMethod == m,
                                onClick = { paymentMethod = m },
                                label = { Text(m) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NAGAD", "ROCKET", "BANK", "MULTI").forEach { m ->
                            FilterChip(
                                selected = paymentMethod == m,
                                onClick = { paymentMethod = m },
                                label = { Text(m) },
                            )
                        }
                    }

                    if (accounts.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(strings.selectAccount, style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(accounts, key = { it.id }) { acc ->
                                FilterChip(
                                    selected = selectedAccount?.id == acc.id,
                                    onClick = { selectedAccount = acc },
                                    label = { Text(acc.name) },
                                )
                            }
                        }
                    }

                    if (paymentMethod == "PARTIAL" || paymentMethod == "MULTI") {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = { Text(strings.paidAmount) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    SummaryLine(strings.subtotal, Formatters.currency(subtotal))
                    if (discount > 0.0) SummaryLine(strings.discount, "- ${Formatters.currency(discount)}")
                    if (taxAmount > 0.0) SummaryLine(strings.taxPercent, Formatters.currency(taxAmount))
                    SummaryLine(strings.grandTotal, Formatters.currency(grandTotal), bold = true)
                    SummaryLine(strings.paidAmount, Formatters.currency(paidAmount))
                    if (dueAmount > 0.0) {
                        SummaryLine(strings.dueAmount, Formatters.currency(dueAmount), color = hakimColors.royalRed, bold = true)
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            shopViewModel.completePosSale(
                                customer = selectedCustomer,
                                discount = discount,
                                taxRate = taxRate,
                                paidAmount = paidAmount,
                                paymentMethod = paymentMethod,
                                accountId = selectedAccount?.id ?: "acc_cash",
                                note = noteText,
                                onComplete = onSaleCompleted,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("complete_sale_button"),
                    ) {
                        Text(strings.completeSale)
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onScanned = { code ->
                showScanner = false
                query = code
                shopViewModel.addProductByBarcode(code)
            },
            onDismiss = { showScanner = false },
        )
    }
}

@Composable
private fun SalesHistoryTab(
    shopViewModel: ShopViewModel,
    onViewInvoice: (SaleEntity) -> Unit,
    onReturnClick: (SaleEntity) -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()

    if (sales.isEmpty()) {
        EmptyListPlaceholder(Icons.AutoMirrored.Filled.ReceiptLong, strings.noDataYet)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(sales, key = { it.id }) { sale ->
                HakimCard(onClick = { onViewInvoice(sale) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sale.invoiceNo} • ${sale.customerName}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${Formatters.dateTime(sale.date, strings.langCode)} • ${sale.paymentMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.currency(sale.totalAmount),
                                style = MaterialTheme.typography.titleMedium.copy(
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
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onViewInvoice(sale) }) {
                            Text(strings.viewInvoice)
                        }
                        OutlinedButton(onClick = { onReturnClick(sale) }) {
                            Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.returnExchange)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReturnsTab(
    shopViewModel: ShopViewModel,
    preselectedSale: SaleEntity?,
    onClearPreselected: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val returns by shopViewModel.returns.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()

    var selectedSale by remember(preselectedSale) { mutableStateOf(preselectedSale ?: sales.firstOrNull()) }
    var saleItems by remember { mutableStateOf<List<SaleItemEntity>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<SaleItemEntity?>(null) }
    var returnQtyText by remember { mutableStateOf("1") }
    var isExchange by remember { mutableStateOf(false) }
    var exchangeProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var exchangeQtyText by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf("") }

    LaunchedEffect(selectedSale?.id) {
        val s = selectedSale
        if (s != null) {
            saleItems = shopViewModel.getSaleItems(s.id)
            selectedItem = saleItems.firstOrNull()
        } else {
            saleItems = emptyList()
            selectedItem = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HakimCard {
                Text(strings.returnExchange, style = MaterialTheme.typography.titleMedium, color = hakimColors.navyBlue)
                Spacer(Modifier.height(8.dp))
                if (sales.isEmpty()) {
                    Text(strings.noDataYet, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text("Select Invoice:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sales.take(20), key = { it.id }) { s ->
                            FilterChip(
                                selected = selectedSale?.id == s.id,
                                onClick = { selectedSale = s },
                                label = { Text(s.invoiceNo) },
                            )
                        }
                    }
                    if (saleItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Select Product:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(saleItems, key = { it.id }) { item ->
                                FilterChip(
                                    selected = selectedItem?.id == item.id,
                                    onClick = { selectedItem = item },
                                    label = { Text("${item.productName} (${Formatters.number(item.quantity)})") },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Exchange instead of Refund?", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isExchange, onCheckedChange = { isExchange = it })
                    }
                    OutlinedTextField(
                        value = returnQtyText,
                        onValueChange = { returnQtyText = it },
                        label = { Text("Return Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isExchange && products.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Replacement Product:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(products, key = { it.id }) { p ->
                                FilterChip(
                                    selected = exchangeProduct?.id == p.id,
                                    onClick = { exchangeProduct = p },
                                    label = { Text(p.name) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = exchangeQtyText,
                            onValueChange = { exchangeQtyText = it },
                            label = { Text("Exchange Quantity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Return / Exchange Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val s = selectedSale ?: return@Button
                            val item = selectedItem ?: return@Button
                            val qty = returnQtyText.toDoubleOrNull() ?: 0.0
                            val exQty = exchangeQtyText.toDoubleOrNull() ?: 1.0
                            shopViewModel.processReturnOrExchange(
                                sale = s,
                                item = item,
                                returnQty = qty,
                                isExchange = isExchange,
                                exchangeProduct = exchangeProduct,
                                exchangeQty = exQty,
                                reason = reason,
                                accountId = accounts.firstOrNull()?.id ?: "acc_cash",
                                onComplete = { onClearPreselected(); reason = "" },
                            )
                        },
                        enabled = selectedSale != null && selectedItem != null,
                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(strings.confirm)
                    }
                }
            }
        }

        item {
            Text("Return History (${returns.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(returns, key = { it.id }) { ret ->
            HakimCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ret.returnNo} (${ret.returnType}) • ${ret.productName}", style = MaterialTheme.typography.titleSmall)
                        Text("Invoice: ${ret.originalInvoiceNo} • Qty: ${Formatters.number(ret.quantity)}", style = MaterialTheme.typography.bodySmall)
                        Text(ret.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        if (ret.returnType == "RETURN") Formatters.currency(ret.refundAmount)
                        else Formatters.currency(ret.exchangeDifference),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily),
                        color = hakimColors.royalRed,
                    )
                }
            }
        }
    }
}

@Composable
fun InvoicePreviewDialog(
    sale: SaleEntity,
    shopViewModel: ShopViewModel,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
    var items by remember { mutableStateOf<List<SaleItemEntity>>(emptyList()) }

    LaunchedEffect(sale.id) {
        items = shopViewModel.getSaleItems(sale.id)
    }

    val customer = customers.firstOrNull { it.id == sale.customerId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HakimCircularLogo(size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(Constants.OFFICIAL_APP_NAME, style = MaterialTheme.typography.titleMedium, color = hakimColors.navyBlue)
                    Text(sale.invoiceNo, style = MaterialTheme.typography.bodySmall, color = hakimColors.royalRed)
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Customer: ${sale.customerName}", style = MaterialTheme.typography.titleSmall)
                Text(Formatters.dateTime(sale.date, strings.langCode), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${item.productName} × ${Formatters.number(item.quantity)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.currency(item.totalPrice), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily))
                    }
                }
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                SummaryLine(strings.subtotal, Formatters.currency(sale.subtotal))
                if (sale.discount > 0.0) SummaryLine(strings.discount, Formatters.currency(sale.discount))
                if (sale.taxAmount > 0.0) SummaryLine(strings.taxPercent, Formatters.currency(sale.taxAmount))
                SummaryLine(strings.grandTotal, Formatters.currency(sale.totalAmount), bold = true)
                SummaryLine(strings.paidAmount, Formatters.currency(sale.paidAmount))
                SummaryLine(strings.dueAmount, Formatters.currency(sale.dueAmount), color = hakimColors.royalRed)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val pdf = PdfAndCsvGenerator.generateSaleInvoicePdf(context, sale, items, customer, prefs.invoiceFooter)
                            PdfAndCsvGenerator.printPdfFile(context, pdf, "Invoice_${sale.invoiceNo}")
                        }
                    }
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print")
                }
                Button(
                    onClick = {
                        scope.launch {
                            val pdf = PdfAndCsvGenerator.generateSaleInvoicePdf(context, sale, items, customer, prefs.invoiceFooter)
                            PdfAndCsvGenerator.shareFile(context, pdf, "application/pdf", strings.printShareInvoice)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false, color: Color = Color.Unspecified) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = MonoNumberFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = color,
        )
    }
}
