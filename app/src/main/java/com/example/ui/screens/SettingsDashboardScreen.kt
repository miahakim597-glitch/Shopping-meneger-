package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BusinessCategories
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimCircularLogo
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.components.PhotoPickerControls
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.BiometricHelper
import com.example.utils.BiometricStatus
import com.example.utils.GoogleSignInHelper
import com.example.utils.PhotoStorageHelper
import com.example.utils.rememberLiveDeviceClock

private data class ModuleShortcut(
    val titleBn: String,
    val titleEn: String,
    val route: String,
    val icon: ImageVector,
    val isRed: Boolean,
)

@Composable
fun SettingsDashboardScreen(
    shopViewModel: ShopViewModel,
    authViewModel: AuthViewModel,
    growthViewModel: GrowthViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current

    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val prefs by growthViewModel.preferences.collectAsStateWithLifecycle()
    val branches by growthViewModel.branches.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()

    val activeBranch = branches.firstOrNull { it.id == prefs.activeBranchId } ?: branches.firstOrNull()
    val activeCategory = BusinessCategories.byId(prefs.businessType)

    var taxInput by remember(prefs.defaultTaxRate) { mutableStateOf(prefs.defaultTaxRate.toString()) }
    var footerInput by remember(prefs.invoiceFooter) { mutableStateOf(prefs.invoiceFooter) }
    var reminderDaysInput by remember(prefs.reminderDays) { mutableStateOf(prefs.reminderDays.toString()) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showChangePin by remember { mutableStateOf(false) }
    var showEditOwner by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }

    // Silent 7-tap access state for verified private console (invisible to normal users)
    var logoTapCount by remember { mutableIntStateOf(0) }
    var lastLogoTapAt by remember { mutableLongStateOf(0L) }
    val liveClock = rememberLiveDeviceClock(strings.langCode)

    val shortcuts = remember {
        listOf(
            ModuleShortcut("ব্লুটুথ প্রিন্টার", "Thermal Printer", Routes.THERMAL_PRINTER, Icons.Default.Print, false),
            ModuleShortcut("bKash/Nagad QR", "Payment QR", Routes.PAYMENT_QR, Icons.Default.QrCode2, true),
            ModuleShortcut("বাকি রিমাইন্ডার", "Due Reminders", Routes.DUE_REMINDERS, Icons.Default.Sms, false),
            ModuleShortcut("ভ্যারিয়েন্ট/ব্যাচ", "Variants & Batch", Routes.VARIANTS_BATCHES, Icons.Default.Inventory, true),
            ModuleShortcut("মাল্টি-ব্রাঞ্চ", "Multi-Branch", Routes.BRANCHES, Icons.Default.Store, false),
            ModuleShortcut("কোটেশন ও চালান", "Quotes & Challan", Routes.QUOTATIONS, Icons.Default.Description, true),
            ModuleShortcut("লয়্যালটি ও ভাউচার", "Loyalty/Vouchers", Routes.LOYALTY_VOUCHERS, Icons.Default.CardGiftcard, false),
            ModuleShortcut("AI ইনসাইট", "AI Insights", Routes.AI_INSIGHTS, Icons.Default.AutoAwesome, true),
        )
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "সেটিংস ড্যাশবোর্ড" else "Settings Dashboard",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Branded Hero Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    shadowElevation = 4.dp,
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
                                Box(
                                    modifier = Modifier.clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) {
                                        val now = System.currentTimeMillis()
                                        if (now - lastLogoTapAt > 2500L) {
                                            logoTapCount = 1
                                        } else {
                                            logoTapCount += 1
                                        }
                                        lastLogoTapAt = now
                                        if (logoTapCount >= 7) {
                                            logoTapCount = 0
                                            if (authState.isSuperAdminVerified) {
                                                onNavigate(Routes.PRIVATE_CONSOLE)
                                            }
                                        }
                                    },
                                ) {
                                    HakimCircularLogo(
                                        size = 62.dp,
                                        customPhotoUri = prefs.shopPhotoUri,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        Constants.OFFICIAL_APP_NAME,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        authState.owner?.ownerName ?: "Owner",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.95f),
                                    )
                                    Text(
                                        "${activeBranch?.name ?: "Main Branch"} • ${activeCategory.displayName(strings.langCode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showEditOwner = true },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                ) {
                                    Text(strings.edit, color = Color.White)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MiniStatPill(if (isBn) "পণ্য" else "Products", products.size.toString())
                                MiniStatPill(if (isBn) "কাস্টমার" else "Customers", customers.size.toString())
                                MiniStatPill(if (isBn) "ব্রাঞ্চ" else "Branches", branches.size.toString())
                                MiniStatPill(if (isBn) "বিক্রি" else "Sales", sales.size.toString())
                            }
                        }
                    }
                }
            }

            // Shop Photo / Logo Upload Card (Gallery & Files)
            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = hakimColors.royalRed)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "দোকানের ছবি / লোগো" else "Shop Photo / Logo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "গ্যালারি বা ফাইল থেকে দোকানের ছবি যোগ করুন" else "Upload your shop photo from Gallery or Files",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PhotoPickerControls(
                        currentUri = prefs.shopPhotoUri.takeIf { it.isNotBlank() },
                        storagePrefix = "shop_logo",
                        label = if (isBn) "ছবি নির্বাচন করুন" else "Choose Image",
                        onPhotoSelected = { newUri ->
                            val oldUri = prefs.shopPhotoUri
                            if (newUri == null) {
                                PhotoStorageHelper.deleteStoredPhoto(oldUri)
                                shopViewModel.setShopPhotoUri("")
                                shopViewModel.showToast(if (isBn) "দোকানের ছবি মুছে ফেলা হয়েছে" else "Shop photo removed")
                            } else {
                                PhotoStorageHelper.deleteStoredPhoto(oldUri)
                                shopViewModel.setShopPhotoUri(newUri)
                                shopViewModel.showToast(if (isBn) "দোকানের ছবি সংরক্ষিত হয়েছে" else "Shop photo saved")
                            }
                        },
                        onError = { shopViewModel.showToast(it) },
                        modifier = Modifier.testTag("shop_photo_picker"),
                    )
                }
            }

            // Live Mobile Date & Time Card
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = if (isBn) "মোবাইলের সময় ও তারিখ" else "Device Date & Time",
                                tint = hakimColors.royalRed,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isBn) "মোবাইলের লাইভ তারিখ ও সময়" else "Live Mobile Date & Time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${liveClock.formattedDay}, ${liveClock.formattedDate}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = hakimColors.navyBlue,
                                )
                                Text(
                                    text = liveClock.timeZoneId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = hakimColors.navyBlue,
                        ) {
                            Text(
                                text = liveClock.formattedTime,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoNumberFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // 2. Theme Mode (Light / Dark / System) & Language
            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = hakimColors.navyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "থিম ও ভাষা (Appearance & Language)" else "Appearance & Language",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (isBn) "অ্যাপ থিম নির্বাচন করুন" else "Select App Theme",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeModeChip(
                            label = if (isBn) "লাইট" else "Light",
                            icon = Icons.Default.LightMode,
                            selected = prefs.themeMode == "LIGHT",
                            onClick = { growthViewModel.setThemeMode("LIGHT") },
                            modifier = Modifier.weight(1f).testTag("theme_light_btn"),
                        )
                        ThemeModeChip(
                            label = if (isBn) "ডার্ক" else "Dark",
                            icon = Icons.Default.DarkMode,
                            selected = prefs.themeMode == "DARK",
                            onClick = { growthViewModel.setThemeMode("DARK") },
                            modifier = Modifier.weight(1f).testTag("theme_dark_btn"),
                        )
                        ThemeModeChip(
                            label = if (isBn) "সিস্টেম" else "System",
                            icon = Icons.Default.BrightnessAuto,
                            selected = prefs.themeMode == "SYSTEM",
                            onClick = { growthViewModel.setThemeMode("SYSTEM") },
                            modifier = Modifier.weight(1f).testTag("theme_system_btn"),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = hakimColors.royalRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == "bn",
                            onClick = { shopViewModel.setLanguage("bn") },
                            label = { Text("বাংলা (Bengali)") },
                            modifier = Modifier.testTag("lang_bn_chip"),
                        )
                        FilterChip(
                            selected = prefs.language == "en",
                            onClick = { shopViewModel.setLanguage("en") },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip"),
                        )
                    }
                }
            }

            // 3. Business Category Selector (Mudi, Electric, Pharmacy, etc.)
            item {
                HakimCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "ব্যবসার ক্যাটাগরি (Business Type)" else "Business Category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = activeCategory.displaySubtitle(strings.langCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showAllCategories = !showAllCategories }) {
                            Text(if (showAllCategories) (if (isBn) "কম দেখুন" else "Less") else (if (isBn) "সব দেখুন (১২)" else "All (12)"))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val displayCats = if (showAllCategories) BusinessCategories.all else BusinessCategories.all.take(6)
                    if (showAllCategories) {
                        displayCats.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { cat ->
                                    val selected = cat.id == prefs.businessType
                                    Surface(
                                        onClick = { growthViewModel.setBusinessType(cat.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) hakimColors.navySoft else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (selected) BorderStroke(1.5.dp, hakimColors.royalRed) else null,
                                        modifier = Modifier.weight(1f).height(58.dp).testTag("biz_${cat.id.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(cat.icon, contentDescription = null, tint = if (selected) hakimColors.royalRed else hakimColors.navyBlue, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                cat.displayName(strings.langCode),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(displayCats, key = { it.id }) { cat ->
                                val selected = cat.id == prefs.businessType
                                FilterChip(
                                    selected = selected,
                                    onClick = { growthViewModel.setBusinessType(cat.id) },
                                    leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text(cat.displayName(strings.langCode)) },
                                    modifier = Modifier.testTag("biz_${cat.id.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }

            // 4. Smart Business Tools & Pro Modules Grid
            item {
                Text(
                    text = if (isBn) "প্রো ফিচার ও টুলস" else "Business Tools & Pro Modules",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shortcuts.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { item ->
                                val accent = if (item.isRed) hakimColors.royalRed else hakimColors.navyBlue
                                val soft = if (item.isRed) hakimColors.royalRedSoft else hakimColors.navySoft
                                HakimCard(
                                    onClick = { onNavigate(item.route) },
                                    modifier = Modifier.weight(1f).testTag("settings_nav_${item.route}"),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(soft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(item.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isBn) item.titleBn else item.titleEn,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. POS, Tax, Invoice & Alerts
            item {
                HakimCard {
                    Text(
                        text = if (isBn) "POS, ভ্যাট, ইনভয়েস ও অ্যালার্ট" else "POS, Tax, Invoice & Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = taxInput,
                        onValueChange = { taxInput = it },
                        label = { Text(strings.taxPercent) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = footerInput,
                        onValueChange = { footerInput = it },
                        label = { Text(if (isBn) "ইনভয়েস ফুটার" else "Invoice Footer") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reminderDaysInput,
                        onValueChange = { reminderDaysInput = it },
                        label = { Text(if (isBn) "বাকি/মেয়াদ রিমাইন্ডার (দিন)" else "Due / Expiry Reminder Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            shopViewModel.setTaxRate(taxInput.toDoubleOrNull() ?: 0.0)
                            shopViewModel.setInvoiceFooter(footerInput)
                            shopViewModel.setReminderDays(reminderDaysInput.toIntOrNull() ?: 7)
                            shopViewModel.showToast(if (isBn) "সেটিংস সংরক্ষিত হয়েছে" else "Settings saved")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(strings.save) }
                }
            }

            // 6. Security, Backup & Google Account
            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = hakimColors.royalRed)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "নিরাপত্তা ও অ্যাকাউন্ট" else "Security & Account",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val bioStatus = remember(authState.biometricAvailable) { BiometricHelper.getStatus(context) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = hakimColors.navyBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.unlockWithFingerprint, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = BiometricHelper.statusMessage(context, strings.langCode),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bioStatus == BiometricStatus.READY) hakimColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = authState.owner?.biometricEnabled == true,
                            onCheckedChange = { enabled ->
                                if (enabled && bioStatus != BiometricStatus.READY) {
                                    shopViewModel.showToast(BiometricHelper.statusMessage(context, strings.langCode))
                                } else {
                                    shopViewModel.toggleBiometric(enabled)
                                    shopViewModel.showToast(
                                        if (enabled) {
                                            if (isBn) "ফিঙ্গারপ্রিন্ট লক চালু হয়েছে" else "Fingerprint lock enabled"
                                        } else {
                                            if (isBn) "ফিঙ্গারপ্রিন্ট লক বন্ধ হয়েছে" else "Fingerprint lock disabled"
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("fingerprint_lock_switch"),
                        )
                    }
                    if (bioStatus == BiometricStatus.READY) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                BiometricHelper.authenticate(
                                    context = context,
                                    title = Constants.OFFICIAL_APP_NAME,
                                    subtitle = if (isBn) "ফিঙ্গারপ্রিন্ট যাচাই করুন" else "Verify fingerprint",
                                    negativeButtonText = strings.cancel,
                                    onSuccess = {
                                        shopViewModel.toggleBiometric(true)
                                        shopViewModel.showToast(if (isBn) "ফিঙ্গারপ্রিন্ট যাচাই সফল হয়েছে!" else "Fingerprint verified!")
                                    },
                                    onError = { shopViewModel.showToast(it) },
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("test_fingerprint_btn"),
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "ফিঙ্গারপ্রিন্ট টেস্ট করুন" else "Test Fingerprint Lock")
                        }
                    } else if (bioStatus == BiometricStatus.NONE_ENROLLED) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { BiometricHelper.openBiometricEnrollSettings(context) },
                            modifier = Modifier.fillMaxWidth().testTag("enroll_fingerprint_btn"),
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "ফোনের Settings থেকে ফিঙ্গারপ্রিন্ট যোগ করুন" else "Add Fingerprint in Phone Settings")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = hakimColors.navyBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) "অ্যাপ ও নোটিফিকেশন সাউন্ড" else "App & Notification Sound",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Text(
                                text = if (isBn) "ওপেনিং, বিক্রয়, বারকোড ও নোটিফিকেশন সাউন্ড" else "Startup chime, sale, barcode & alert sounds",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.notificationSound,
                            onCheckedChange = { enabled ->
                                shopViewModel.setNotificationSound(enabled)
                                if (enabled) shopViewModel.testAppSound()
                            },
                            modifier = Modifier.testTag("settings_sound_switch"),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            shopViewModel.testAppSound()
                            shopViewModel.showToast(if (isBn) "সাউন্ড টেস্ট চালু হয়েছে!" else "Playing test sound!")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_test_sound_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "সাউন্ড টেস্ট করুন" else "Test Sound")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(if (isBn) "অটো-লক টাইমআউট" else "Auto-Lock Timeout", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 5, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = prefs.autoLockMinutes == mins,
                                onClick = { shopViewModel.setAutoLockMinutes(mins) },
                                label = { Text("${mins}m") },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onNavigate(Routes.BACKUP) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.backupRestoreTitle)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (authState.firebaseUser == null) {
                        OutlinedButton(
                            onClick = {
                                GoogleSignInHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { uid ->
                                        authViewModel.signInOrRegisterWithGoogle(uid, null, null)
                                    },
                                    onAuthUser = { uid, displayName, email ->
                                        authViewModel.signInOrRegisterWithGoogle(uid, displayName, email)
                                    },
                                    onAuthError = { err -> authViewModel.setAuthError(err) },
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("settings_google_connect_btn"),
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.googleAdminVerify)
                        }
                    } else {
                        val fbUser = authState.firebaseUser
                        val identityLabel = fbUser?.email?.takeIf { it.isNotBlank() }
                            ?: fbUser?.displayName.orEmpty()
                        Text(
                            text = "${strings.superAdminVerified}: $identityLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = hakimColors.success,
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { GoogleSignInHelper.signOutGoogle(credentialManager, scope) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (isBn) "Google অ্যাকাউন্ট সংযোগ বিচ্ছিন্ন করুন" else "Disconnect Google Account") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showChangePassword = true }, modifier = Modifier.weight(1f)) {
                            Text(strings.changePassword, maxLines = 1)
                        }
                        OutlinedButton(onClick = { showChangePin = true }, modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "PIN পরিবর্তন" else "Change PIN", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { authViewModel.lockNow() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.lockAppNow, maxLines = 1)
                        }
                        Button(
                            onClick = { authViewModel.secureLogout() },
                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                            modifier = Modifier.weight(1f).testTag("secure_logout_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.logout, maxLines = 1)
                        }
                    }
                }
            }

            item {
                Text(strings.activeSessions, style = MaterialTheme.typography.titleMedium)
            }
            items(authState.sessions.take(5), key = { it.id }) { sess ->
                HakimCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("${sess.loginMethod} • ${sess.deviceInfo}", style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.dateTime(sess.timestamp, strings.langCode), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            text = if (sess.active) "ACTIVE" else "ENDED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sess.active) hakimColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showChangePassword) {
        var cur by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            title = { Text(strings.changePassword) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cur, onValueChange = { cur = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = next, onValueChange = { next = it }, label = { Text("New Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    shopViewModel.changePassword(cur, next) { ok, msg ->
                        shopViewModel.showToast(msg)
                        if (ok) showChangePassword = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showChangePassword = false }) { Text(strings.cancel) } },
        )
    }

    if (showChangePin) {
        var cur by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePin = false },
            title = { Text(if (isBn) "নিরাপত্তা PIN পরিবর্তন" else "Change Security PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cur, onValueChange = { cur = it }, label = { Text("Current PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = next, onValueChange = { next = it }, label = { Text("New PIN (4-6 digits)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    shopViewModel.changePin(cur, next) { ok, msg ->
                        shopViewModel.showToast(msg)
                        if (ok) showChangePin = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showChangePin = false }) { Text(strings.cancel) } },
        )
    }

    if (showEditOwner) {
        var name by remember { mutableStateOf(authState.owner?.ownerName.orEmpty()) }
        var email by remember { mutableStateOf(authState.owner?.email.orEmpty()) }
        var phone by remember { mutableStateOf(authState.owner?.phone.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditOwner = false },
            title = { Text(if (isBn) "মালিকের তথ্য সম্পাদনা" else "Edit Owner Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Owner Name") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.email) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    shopViewModel.updateOwnerProfile(name, email, phone)
                    showEditOwner = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditOwner = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
private fun MiniStatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily), color = Color.White, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun ThemeModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hakimColors = LocalHakimColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) hakimColors.navyBlue else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
