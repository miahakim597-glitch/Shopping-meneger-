package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.core.SecurityUtils
import com.example.data.local.ProductEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.PhotoPickerControls
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.BarcodeUtils

@Composable
fun ProductsScreen(shopViewModel: ShopViewModel) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val movements by shopViewModel.stockMovements.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var stockFilter by remember { mutableStateOf("ALL") } // ALL, LOW, OUT, EXPIRED
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var adjustingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val now = System.currentTimeMillis()
    val filtered = remember(products, searchQuery, stockFilter) {
        val q = searchQuery.trim()
        products.filter { p ->
            val matchesQuery = q.isEmpty() || p.name.contains(q, true) || p.code.contains(q, true) ||
                p.barcode.contains(q, true) || p.categoryName.contains(q, true) || p.brand.contains(q, true)
            val matchesFilter = when (stockFilter) {
                "LOW" -> p.quantity > 0.0 && p.quantity <= p.minStock
                "OUT" -> p.quantity <= 0.0
                "EXPIRED" -> p.expiryDate != null && p.expiryDate <= now
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    val totalValuation = products.sumOf { it.purchasePrice * it.quantity }
    val totalSellingVal = products.sumOf { it.sellingPrice * it.quantity }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { editingProduct = null; showForm = true },
                    containerColor = hakimColors.royalRed,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_product_fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addProduct)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.productsTitle) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.stockMovements) })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        HakimCard(containerColor = hakimColors.navyBlue) {
                            Text(strings.stockValuation, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Purchase Value", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        Formatters.currency(totalValuation),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Retail Value", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        Formatters.currency(totalSellingVal),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.search) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("product_search_input"),
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(
                                listOf(
                                    "ALL" to "All (${products.size})",
                                    "LOW" to strings.lowStock,
                                    "OUT" to strings.outOfStock,
                                    "EXPIRED" to strings.expiredAlert,
                                )
                            ) { (key, label) ->
                                FilterChip(
                                    selected = stockFilter == key,
                                    onClick = { stockFilter = key },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.Inventory, strings.noDataYet) }
                    } else {
                        items(filtered, key = { it.id }) { p ->
                            HakimCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!p.imageUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(p.imageUri),
                                            contentDescription = p.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${p.categoryName} • ${p.brand.ifBlank { "No Brand" }} • Code: ${p.code.ifBlank { p.barcode }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                "Buy: ${Formatters.currency(p.purchasePrice)}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily),
                                            )
                                            Text(
                                                "Sell: ${Formatters.currency(p.sellingPrice)}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily, fontWeight = FontWeight.Bold),
                                                color = hakimColors.royalRed,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            p.quantity <= 0.0 -> hakimColors.dangerSoft
                                            p.quantity <= p.minStock -> hakimColors.warningSoft
                                            else -> hakimColors.successSoft
                                        },
                                    ) {
                                        Text(
                                            "${Formatters.number(p.quantity)} ${p.unit}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                p.quantity <= 0.0 -> hakimColors.danger
                                                p.quantity <= p.minStock -> hakimColors.warning
                                                else -> hakimColors.success
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { adjustingProduct = p }) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.adjustStock)
                                    }
                                    IconButton(onClick = { editingProduct = p; showForm = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = hakimColors.navyBlue)
                                    }
                                    IconButton(onClick = { shopViewModel.deleteProduct(p) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Stock Movement History
                if (movements.isEmpty()) {
                    EmptyListPlaceholder(Icons.Default.Inventory, strings.noDataYet)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(movements, key = { it.id }) { m ->
                            HakimCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${m.productName} (${m.movementType})", style = MaterialTheme.typography.titleSmall)
                                        Text("${m.reason} • ${Formatters.dateTime(m.date, strings.langCode)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            (if (m.quantityChange >= 0) "+" else "") + Formatters.number(m.quantityChange),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily),
                                            color = if (m.quantityChange >= 0) hakimColors.success else hakimColors.royalRed,
                                        )
                                        Text("After: ${Formatters.number(m.stockAfter)}", style = MaterialTheme.typography.labelSmall)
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
        ProductFormDialog(
            existing = editingProduct,
            onSave = { p, isNew ->
                shopViewModel.saveProduct(p, isNew)
                showForm = false
            },
            onDismiss = { showForm = false },
        )
    }

    adjustingProduct?.let { p ->
        StockAdjustDialog(
            product = p,
            onConfirm = { delta, type, reason ->
                shopViewModel.adjustStock(p, delta, type, reason)
                adjustingProduct = null
            },
            onDismiss = { adjustingProduct = null },
        )
    }
}

@Composable
private fun ProductFormDialog(
    existing: ProductEntity?,
    onSave: (ProductEntity, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val isNew = existing == null

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: BarcodeUtils.generateUniqueEan13()) }
    var category by remember { mutableStateOf(existing?.categoryName ?: "General") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(existing?.sellingPrice?.toString() ?: "") }
    var wholesalePrice by remember { mutableStateOf(existing?.wholesalePrice?.toString() ?: "") }
    var qty by remember { mutableStateOf(existing?.quantity?.toString() ?: "0") }
    var minStock by remember { mutableStateOf(existing?.minStock?.toString() ?: "5") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var warrantyMonths by remember { mutableStateOf(existing?.warrantyMonths?.toString() ?: "0") }
    var expiryDate by remember { mutableStateOf(existing?.expiryDate) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var imageUri by remember { mutableStateOf(existing?.imageUri) }
    var imageErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) strings.addProduct else strings.editProduct) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PhotoPickerControls(
                    currentUri = imageUri,
                    storagePrefix = "product",
                    label = strings.selectImage,
                    onPhotoSelected = { imageUri = it; imageErr = null },
                    onError = { imageErr = it },
                )
                imageErr?.let { Text(it, color = hakimColors.danger, style = MaterialTheme.typography.labelSmall) }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.productName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("prod_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(strings.productCode) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings.category) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text(strings.barcode) }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = { barcode = BarcodeUtils.generateUniqueEan13() }) {
                        Icon(Icons.Default.QrCode, contentDescription = strings.generateBarcode, tint = hakimColors.royalRed)
                    }
                }
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text(strings.brand) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text(strings.purchasePrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sellingPrice, onValueChange = { sellingPrice = it }, label = { Text(strings.sellingPrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = wholesalePrice, onValueChange = { wholesalePrice = it }, label = { Text(strings.wholesalePrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minStock, onValueChange = { minStock = it }, label = { Text(strings.minStock) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text(strings.unit) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = warrantyMonths, onValueChange = { warrantyMonths = it }, label = { Text(strings.warrantyMonths) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("${strings.expiryDate}: ${expiryDate?.let { Formatters.dateShort(it, strings.langCode) } ?: "None"}", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = false, onClick = { expiryDate = Formatters.addMonthsMillis(System.currentTimeMillis(), 6) }, label = { Text("+6m") })
                    FilterChip(selected = false, onClick = { expiryDate = Formatters.addMonthsMillis(System.currentTimeMillis(), 12) }, label = { Text("+1y") })
                    FilterChip(selected = expiryDate == null, onClick = { expiryDate = null }, label = { Text("Clear") })
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.description) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val product = ProductEntity(
                        id = existing?.id ?: SecurityUtils.newId("prd"),
                        name = name.trim(),
                        code = code.trim(),
                        barcode = barcode.trim(),
                        categoryName = category.trim().ifBlank { "General" },
                        brand = brand.trim(),
                        purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                        sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                        wholesalePrice = wholesalePrice.toDoubleOrNull() ?: 0.0,
                        quantity = qty.toDoubleOrNull() ?: 0.0,
                        minStock = minStock.toDoubleOrNull() ?: 5.0,
                        unit = unit.trim().ifBlank { "pcs" },
                        imageUri = imageUri,
                        expiryDate = expiryDate,
                        warrantyMonths = warrantyMonths.toIntOrNull() ?: 0,
                        description = description.trim(),
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                    )
                    onSave(product, isNew)
                },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                modifier = Modifier.testTag("save_product_btn"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
private fun StockAdjustDialog(
    product: ProductEntity,
    onConfirm: (Double, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    var type by remember { mutableStateOf("ADJUSTMENT_IN") }
    var qtyText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.adjustStock}: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "ADJUSTMENT_IN", onClick = { type = "ADJUSTMENT_IN" }, label = { Text("+ Add") })
                    FilterChip(selected = type == "ADJUSTMENT_OUT", onClick = { type = "ADJUSTMENT_OUT" }, label = { Text("- Reduce") })
                    FilterChip(selected = type == "DAMAGED", onClick = { type = "DAMAGED" }, label = { Text("Damaged") })
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(strings.quantity) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = qtyText.toDoubleOrNull() ?: return@Button
                    val delta = if (type == "ADJUSTMENT_IN") q else -q
                    onConfirm(delta, type, reason)
                },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
            ) { Text(strings.confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
