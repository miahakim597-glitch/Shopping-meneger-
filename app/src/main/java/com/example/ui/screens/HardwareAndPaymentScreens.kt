package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.local.SaleItemEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.PairedPrinter
import com.example.utils.QrAndReminderHelper
import com.example.utils.ThermalPrinterHelper
import kotlinx.coroutines.launch

@Composable
fun ThermalPrinterScreen(
    shopViewModel: ShopViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val branches by growthViewModel.branches.collectAsStateWithLifecycle()
    val activeBranchName = branches.firstOrNull { it.id == prefs.activeBranchId }?.name.orEmpty()

    var hasPermission by remember { mutableStateOf(ThermalPrinterHelper.hasBluetoothPermission(context)) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var selectedMac by remember(prefs.printerMacAddress) { mutableStateOf(prefs.printerMacAddress) }
    var selectedName by remember(prefs.printerName) { mutableStateOf(prefs.printerName) }
    var paperWidth by remember(prefs.printerPaperWidth) { mutableIntStateOf(prefs.printerPaperWidth) }
    var latestSaleItems by remember { mutableStateOf<List<SaleItemEntity>>(emptyList()) }
    var printing by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasPermission = grants.values.all { it } || ThermalPrinterHelper.hasBluetoothPermission(context)
        if (hasPermission) pairedPrinters = ThermalPrinterHelper.listPairedPrinters(context)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            pairedPrinters = ThermalPrinterHelper.listPairedPrinters(context)
        }
    }

    val latestSale = sales.firstOrNull()
    LaunchedEffect(latestSale?.id) {
        latestSaleItems = if (latestSale != null) shopViewModel.getSaleItems(latestSale.id) else emptyList()
    }

    val previewText = remember(latestSale, latestSaleItems, paperWidth, activeBranchName, prefs.invoiceFooter, prefs.bkashNumber, prefs.nagadNumber) {
        ThermalPrinterHelper.buildReceiptText(
            sale = latestSale,
            items = latestSaleItems,
            branchName = activeBranchName,
            footer = prefs.invoiceFooter,
            bkashNumber = prefs.bkashNumber,
            nagadNumber = prefs.nagadNumber,
            paperWidthMm = paperWidth,
            isTestPrint = latestSale == null,
        )
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "ব্লুটুথ থার্মাল প্রিন্টার" else "Bluetooth Thermal Printer",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { pairedPrinters = ThermalPrinterHelper.listPairedPrinters(context) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Printers", tint = hakimColors.navyBlue)
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bluetooth, contentDescription = null, tint = hakimColors.navyBlue)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "ESC/POS থার্মাল প্রিন্টার সেটআপ" else "ESC/POS Thermal Printer Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (selectedName.isNotBlank()) "$selectedName • ${paperWidth}mm"
                                else if (isBn) "কোনো প্রিন্টার সিলেক্ট করা হয়নি" else "No default printer selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = paperWidth == 58,
                            onClick = { paperWidth = 58 },
                            label = { Text("58mm POS") },
                            modifier = Modifier.testTag("printer_width_58"),
                        )
                        FilterChip(
                            selected = paperWidth == 80,
                            onClick = { paperWidth = 80 },
                            label = { Text("80mm POS") },
                            modifier = Modifier.testTag("printer_width_80"),
                        )
                    }
                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN,
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("bt_permission_btn"),
                        ) {
                            Text(if (isBn) "ব্লুটুথ অনুমতি দিন" else "Allow Bluetooth Permission")
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isBn) "পেয়ার করা প্রিন্টার তালিকা" else "Paired Bluetooth Devices",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (pairedPrinters.isEmpty()) {
                item {
                    HakimCard {
                        Text(
                            text = if (isBn) {
                                "ফোনের Bluetooth সেটিংস থেকে আপনার 58mm/80mm থার্মাল প্রিন্টারটি পেয়ার করুন, তারপর Refresh চাপুন।"
                            } else {
                                "Pair your 58mm/80mm Bluetooth thermal printer in Android Settings, then tap Refresh."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(pairedPrinters, key = { it.address }) { dev ->
                    val isSelected = dev.address == selectedMac
                    HakimCard(
                        onClick = {
                            selectedMac = dev.address
                            selectedName = dev.name
                            growthViewModel.savePrinterConfig(dev.address, dev.name, paperWidth)
                        },
                        containerColor = if (isSelected) hakimColors.successSoft else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(dev.name, style = MaterialTheme.typography.titleSmall)
                                Text(dev.address, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoNumberFamily))
                            }
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = hakimColors.success)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                printing = true
                                val testText = ThermalPrinterHelper.buildReceiptText(
                                    sale = null,
                                    items = emptyList(),
                                    branchName = activeBranchName,
                                    footer = prefs.invoiceFooter,
                                    bkashNumber = prefs.bkashNumber,
                                    nagadNumber = prefs.nagadNumber,
                                    paperWidthMm = paperWidth,
                                    isTestPrint = true,
                                )
                                ThermalPrinterHelper.sendEscPosText(context, selectedMac, testText)
                                    .onSuccess { shopViewModel.showToast(if (isBn) "টেস্ট প্রিন্ট সফল!" else "Test print sent!") }
                                    .onFailure { shopViewModel.showToast(it.localizedMessage ?: "Print failed") }
                                printing = false
                            }
                        },
                        enabled = !printing,
                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                        modifier = Modifier.weight(1f).testTag("printer_test_btn"),
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "টেস্ট প্রিন্ট" else "Test Print")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                printing = true
                                ThermalPrinterHelper.sendEscPosText(context, selectedMac, previewText)
                                    .onSuccess { shopViewModel.showToast(if (isBn) "ইনভয়েস প্রিন্ট হয়েছে!" else "Invoice printed!") }
                                    .onFailure { shopViewModel.showToast(it.localizedMessage ?: "Print failed") }
                                printing = false
                            }
                        },
                        enabled = !printing,
                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                        modifier = Modifier.weight(1f).testTag("printer_invoice_btn"),
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "শেষ বিল প্রিন্ট" else "Print Latest")
                    }
                }
            }

            item {
                Text(
                    text = if (isBn) "রসিদ প্রিভিউ (${paperWidth}mm)" else "Live Receipt Preview (${paperWidth}mm)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, hakimColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentQrScreen(
    shopViewModel: ShopViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()

    var bkash by remember(prefs.bkashNumber) { mutableStateOf(prefs.bkashNumber) }
    var nagad by remember(prefs.nagadNumber) { mutableStateOf(prefs.nagadNumber) }
    var rocket by remember(prefs.rocketNumber) { mutableStateOf(prefs.rocketNumber) }
    var label by remember(prefs.merchantLabel) { mutableStateOf(prefs.merchantLabel) }
    var provider by remember { mutableStateOf("BKASH") }
    var amountInput by remember { mutableStateOf("") }

    val activeNumber = when (provider) {
        "NAGAD" -> nagad
        "ROCKET" -> rocket
        else -> bkash
    }
    val parsedAmount = amountInput.toDoubleOrNull()?.takeIf { it > 0.0 }
    val qrBitmap = remember(provider, activeNumber, label, parsedAmount) {
        if (activeNumber.isBlank()) null
        else QrAndReminderHelper.generateQrBitmap(
            QrAndReminderHelper.buildPaymentQrPayload(provider, activeNumber, label, parsedAmount)
        )
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "bKash / Nagad পেমেন্ট QR" else "bKash / Nagad Payment QR",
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
                HakimCard {
                    Text(
                        text = if (isBn) "প্রোভাইডার নির্বাচন করুন" else "Select Provider",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BKASH" to "bKash", "NAGAD" to "Nagad", "ROCKET" to "Rocket").forEach { (id, title) ->
                            FilterChip(
                                selected = provider == id,
                                onClick = { provider = id },
                                label = { Text(title) },
                                modifier = Modifier.testTag("qr_provider_${id.lowercase()}"),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text(if (isBn) "টাকার পরিমাণ (ঐচ্ছিক)" else "Amount in ৳ (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, hakimColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$provider • $label",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0D254C),
                        )
                        Spacer(Modifier.height(12.dp))
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "$provider Payment QR",
                                modifier = Modifier.size(220.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = activeNumber,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoNumberFamily),
                                color = Color(0xFF0D254C),
                            )
                            if (parsedAmount != null) {
                                Text(
                                    text = Formatters.currency(parsedAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFC8102E),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    QrAndReminderHelper.sharePaymentQrCard(
                                        context, provider, activeNumber, label, parsedAmount
                                    ).onFailure { shopViewModel.showToast(it.localizedMessage ?: "Share failed") }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                                modifier = Modifier.fillMaxWidth().testTag("share_qr_btn"),
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "QR কার্ড শেয়ার করুন" else "Share QR Card")
                            }
                        } else {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(64.dp), tint = hakimColors.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isBn) "নিচে $provider নম্বর সেভ করলে QR কোড তৈরি হবে" else "Save your $provider number below to generate QR",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B),
                            )
                        }
                    }
                }
            }

            item {
                HakimCard {
                    Text(
                        text = if (isBn) "মার্চেন্ট ও পেমেন্ট নম্বর কনফিগারেশন" else "Merchant & Wallet Numbers",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(if (isBn) "দোকান/মার্চেন্ট নাম" else "Merchant Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bkash,
                        onValueChange = { bkash = it },
                        label = { Text("bKash Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("qr_bkash_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nagad,
                        onValueChange = { nagad = it },
                        label = { Text("Nagad Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("qr_nagad_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rocket,
                        onValueChange = { rocket = it },
                        label = { Text("Rocket Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            growthViewModel.savePaymentQrConfig(bkash, nagad, rocket, label)
                            shopViewModel.showToast(if (isBn) "পেমেন্ট নম্বর সেভ হয়েছে" else "Payment QR numbers saved")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_qr_config_btn"),
                    ) { Text(strings.save) }
                }
            }
        }
    }
}

@Composable
fun DueRemindersScreen(
    shopViewModel: ShopViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val reminders by growthViewModel.dueReminders.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var templateBn by remember(prefs.reminderTemplateBn) { mutableStateOf(prefs.reminderTemplateBn) }
    var templateEn by remember(prefs.reminderTemplateEn) { mutableStateOf(prefs.reminderTemplateEn) }
    val dueCustomers = remember(customers) { customers.filter { it.remainingBalance > 0.0 } }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "WhatsApp / SMS বাকি রিমাইন্ডার" else "WhatsApp & SMS Reminders",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (isBn) "বাকি কাস্টমার (${dueCustomers.size})" else "Due List (${dueCustomers.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (isBn) "শিডিউল/ইতিহাস (${reminders.size})" else "Queue (${reminders.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (isBn) "টেমপ্লেট" else "Templates") })
            }
            when (tab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Direct Free SIM SMS Sender (works for any mobile number without paid API)
                    item {
                        var directPhone by remember { mutableStateOf("") }
                        var directName by remember { mutableStateOf("") }
                        var directAmount by remember { mutableStateOf("") }
                        val parsedAmt = directAmount.toDoubleOrNull() ?: 0.0
                        val previewMsg = QrAndReminderHelper.formatReminderMessage(
                            template = if (isBn) prefs.reminderTemplateBn else prefs.reminderTemplateEn,
                            customerName = directName.ifBlank { if (isBn) "সম্মানিত ক্রেতা" else "Valued Customer" },
                            dueAmount = parsedAmt,
                            dueDateMillis = null,
                            langCode = strings.langCode,
                        )

                        HakimCard(containerColor = hakimColors.navySoft) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sms, contentDescription = null, tint = hakimColors.navyBlue)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isBn) "সরাসরি ফ্রি SMS পাঠান (যেকোনো নম্বর)" else "Send Direct Free SMS",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = hakimColors.navyBlue,
                                    )
                                    Text(
                                        text = if (isBn) "ফোনের সিম/মেসেজ অ্যাপ দিয়ে কোনো এক্সট্রা চার্জ ছাড়াই পাঠান" else "Uses your phone's SIM Messages app (no paid API required)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = directPhone,
                                onValueChange = { directPhone = it },
                                label = { Text(if (isBn) "মোবাইল নম্বর (যেমন 017...)" else "Mobile Number (e.g. 017...)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("direct_sms_phone_input"),
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = directName,
                                    onValueChange = { directName = it },
                                    label = { Text(if (isBn) "নাম (ঐচ্ছিক)" else "Name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = directAmount,
                                    onValueChange = { directAmount = it },
                                    label = { Text(if (isBn) "বাকি টাকা (৳)" else "Due Amount (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("direct_sms_amount_input"),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = previewMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val clean = QrAndReminderHelper.sanitizeSmsNumber(directPhone)
                                        if (clean.isBlank()) {
                                            shopViewModel.showToast(if (isBn) "সঠিক মোবাইল নম্বর দিন" else "Enter a valid mobile number")
                                        } else {
                                            QrAndReminderHelper.openSmsReminder(context, clean, previewMsg)
                                                .onSuccess {
                                                    growthViewModel.scheduleReminder(
                                                        customerId = "direct_$clean",
                                                        customerName = directName.ifBlank { clean },
                                                        customerPhone = clean,
                                                        dueAmount = parsedAmt,
                                                        channel = "SMS",
                                                        message = previewMsg,
                                                        scheduledDate = System.currentTimeMillis(),
                                                    )
                                                    shopViewModel.showToast(if (isBn) "SMS অ্যাপ খোলা হয়েছে — Send চাপুন" else "SMS app opened — tap Send")
                                                }
                                                .onFailure { err ->
                                                    shopViewModel.showToast(err.localizedMessage ?: "SMS unavailable")
                                                }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                                    modifier = Modifier.weight(1f).testTag("send_direct_sms_btn"),
                                ) {
                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "SMS পাঠান" else "Send SMS", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clean = QrAndReminderHelper.sanitizeSmsNumber(directPhone)
                                        if (clean.isBlank()) {
                                            shopViewModel.showToast(if (isBn) "সঠিক মোবাইল নম্বর দিন" else "Enter a valid mobile number")
                                        } else {
                                            QrAndReminderHelper.openWhatsAppReminder(context, clean, previewMsg)
                                                .onSuccess {
                                                    growthViewModel.scheduleReminder(
                                                        customerId = "direct_$clean",
                                                        customerName = directName.ifBlank { clean },
                                                        customerPhone = clean,
                                                        dueAmount = parsedAmt,
                                                        channel = "WHATSAPP",
                                                        message = previewMsg,
                                                        scheduledDate = System.currentTimeMillis(),
                                                    )
                                                }
                                                .onFailure { err ->
                                                    shopViewModel.showToast(err.localizedMessage ?: "WhatsApp unavailable")
                                                }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WhatsApp", maxLines = 1)
                                }
                            }
                        }
                    }

                    if (dueCustomers.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.CheckCircle, if (isBn) "কোনো বাকি কাস্টমার নেই!" else "No due customers right now!") }
                    } else {
                        items(dueCustomers, key = { it.id }) { cust ->
                            val msg = QrAndReminderHelper.formatReminderMessage(
                                if (isBn) prefs.reminderTemplateBn else prefs.reminderTemplateEn,
                                cust.name,
                                cust.remainingBalance,
                                cust.nextDueDate,
                                strings.langCode,
                            )
                            HakimCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(cust.phone.ifBlank { if (isBn) "নম্বর নেই" else "No phone" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        Formatters.currency(cust.remainingBalance),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoNumberFamily),
                                        color = hakimColors.royalRed,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            if (cust.phone.isBlank()) {
                                                shopViewModel.showToast(if (isBn) "এই ক্রেতার মোবাইল নম্বর নেই" else "Customer phone number is missing")
                                            } else {
                                                QrAndReminderHelper.openSmsReminder(context, cust.phone, msg)
                                                    .onSuccess {
                                                        growthViewModel.scheduleReminder(cust.id, cust.name, cust.phone, cust.remainingBalance, "SMS", msg, System.currentTimeMillis())
                                                        shopViewModel.showToast(if (isBn) "SMS অ্যাপ খোলা হয়েছে — Send চাপুন" else "SMS app opened — tap Send")
                                                    }
                                                    .onFailure { err ->
                                                        shopViewModel.showToast(err.localizedMessage ?: "SMS unavailable")
                                                    }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("SMS", maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            if (cust.phone.isBlank()) {
                                                shopViewModel.showToast(if (isBn) "এই ক্রেতার মোবাইল নম্বর নেই" else "Customer phone number is missing")
                                            } else {
                                                QrAndReminderHelper.openWhatsAppReminder(context, cust.phone, msg)
                                                    .onSuccess {
                                                        growthViewModel.scheduleReminder(cust.id, cust.name, cust.phone, cust.remainingBalance, "WHATSAPP", msg, System.currentTimeMillis())
                                                    }
                                                    .onFailure { err ->
                                                        shopViewModel.showToast(err.localizedMessage ?: "WhatsApp unavailable")
                                                    }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.success),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WhatsApp", maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = System.currentTimeMillis() + 3 * 86_400_000L
                                            growthViewModel.scheduleReminder(cust.id, cust.name, cust.phone, cust.remainingBalance, "SMS", msg, next)
                                            shopViewModel.showToast(if (isBn) "৩ দিন পরের জন্য শিডিউল হয়েছে" else "Scheduled in 3 days")
                                        },
                                    ) {
                                        Icon(Icons.Default.Schedule, contentDescription = "Schedule", tint = hakimColors.navyBlue)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (reminders.isEmpty()) {
                        item { EmptyListPlaceholder(Icons.Default.Schedule, strings.noDataYet) }
                    } else {
                        items(reminders, key = { it.id }) { rem ->
                            HakimCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rem.customerName} (${rem.channel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${Formatters.currency(rem.dueAmount)} • ${Formatters.dateShort(rem.scheduledDate, strings.langCode)} • ${rem.status}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rem.status == "SENT") hakimColors.success else hakimColors.warning,
                                        )
                                        Text(rem.message, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                    IconButton(onClick = { growthViewModel.deleteReminder(rem) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = hakimColors.royalRed)
                                    }
                                }
                                if (rem.status != "SENT") {
                                    Spacer(Modifier.height(6.dp))
                                    HorizontalDivider()
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val result = if (rem.channel == "SMS") {
                                                    QrAndReminderHelper.openSmsReminder(context, rem.customerPhone, rem.message)
                                                } else {
                                                    QrAndReminderHelper.openWhatsAppReminder(context, rem.customerPhone, rem.message)
                                                }
                                                result.onSuccess {
                                                    growthViewModel.markReminderSent(rem)
                                                    shopViewModel.showToast(if (isBn) "মেসেজ অ্যাপ খোলা হয়েছে" else "Messaging app opened")
                                                }.onFailure { err ->
                                                    shopViewModel.showToast(err.localizedMessage ?: "Unable to send")
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        ) { Text(if (isBn) "এখন পাঠান" else "Send Now") }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        HakimCard(containerColor = hakimColors.successSoft) {
                            Text(
                                text = if (isBn) {
                                    "ফ্রি SMS সিস্টেম: কোনো পেইড SMS গেটওয়ে বা API ছাড়াই আপনার মোবাইলের সিম/মেসেজ অ্যাপ ব্যবহার করে সরাসরি ক্রেতার নম্বরে বাকি রিমাইন্ডার পাঠানো যাবে (অপারেটরের সাধারণ SMS প্যাক/চার্জ প্রযোজ্য)।"
                                } else {
                                    "Free SIM SMS System: Send reminders directly through your phone's default Messages app with zero paid gateway or API fees (standard carrier SMS plan applies)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = hakimColors.success,
                            )
                        }
                    }
                    item {
                        HakimCard {
                            Text(
                                text = if (isBn) "মেসেজ টেমপ্লেট ({name}, {amount}, {date})" else "Message Templates ({name}, {amount}, {date})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = templateBn,
                                onValueChange = { templateBn = it },
                                label = { Text("বাংলা টেমপ্লেট") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = templateEn,
                                onValueChange = { templateEn = it },
                                label = { Text("English Template") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    growthViewModel.saveReminderTemplates(templateBn, templateEn)
                                    shopViewModel.showToast(if (isBn) "টেমপ্লেট সেভ হয়েছে" else "Templates saved")
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(strings.save) }
                        }
                    }
                }
            }
        }
    }
}
