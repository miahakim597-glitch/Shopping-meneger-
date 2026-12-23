package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.remote.CloudBackupDoc
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimCircularLogo
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.ui.viewmodel.UiState
import com.example.utils.GoogleSignInHelper
import com.example.utils.PdfAndCsvGenerator
import java.io.File

@Composable
fun NotificationsScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val notifications by shopViewModel.notifications.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = strings.notificationsTitle,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { shopViewModel.refreshAlerts() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Alerts", tint = hakimColors.navyBlue)
                    }
                    IconButton(onClick = { shopViewModel.markAllRead() }) {
                        Icon(Icons.Default.DoneAll, contentDescription = "Mark All Read", tint = hakimColors.success)
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    HakimCard(containerColor = hakimColors.warningSoft) {
                        Text(
                            text = if (strings.langCode == "bn") "নোটিফিকেশনের জন্য অনুমতি দিন" else "Enable device alerts for overdue dues & low stock",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (strings.langCode == "bn") "নোটিফিকেশন চালু করুন" else "Allow Notifications")
                        }
                    }
                }
            }

            item {
                HakimCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.langCode == "bn") "অ্যাপ ও নোটিফিকেশন সাউন্ড" else "App & Notification Sound",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (strings.langCode == "bn") {
                                    "ওপেনিং, বিক্রয়, বাকি আদায়, বারকোড ও অ্যালার্ট সাউন্ড"
                                } else {
                                    "Startup, sales, due collection, barcode & alert tones"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.notificationSound,
                            onCheckedChange = {
                                shopViewModel.setNotificationSound(it)
                                if (it) shopViewModel.testAppSound()
                            },
                            modifier = Modifier.testTag("notif_sound_switch"),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            shopViewModel.testAppSound()
                            shopViewModel.showToast(
                                if (strings.langCode == "bn") "সাউন্ড টেস্ট চালু হয়েছে!" else "Playing test sound!"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("notif_test_sound_btn"),
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.langCode == "bn") "সাউন্ড টেস্ট করুন" else "Test Sound")
                    }
                }
            }

            if (notifications.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.Notifications, strings.noDataYet) }
            } else {
                items(notifications, key = { it.id }) { n ->
                    val unread = !n.isRead
                    HakimCard(
                        onClick = { shopViewModel.markNotificationRead(n.id) },
                        containerColor = if (unread) hakimColors.royalRedSoft else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = n.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = n.type,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unread) hakimColors.royalRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.dateTime(n.createdAt, strings.langCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    shopViewModel: ShopViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current

    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
    val localBackups by shopViewModel.localBackups.collectAsStateWithLifecycle()
    val cloudState by shopViewModel.cloudBackupsState.collectAsStateWithLifecycle()

    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreCount by remember { mutableStateOf(0) }
    var pendingCloudRestoreDoc by remember { mutableStateOf<CloudBackupDoc?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    shopViewModel.verifyBackupChecksum(json) { res ->
                        res.onSuccess { count ->
                            pendingRestoreJson = json
                            pendingRestoreCount = count
                        }.onFailure { err ->
                            shopViewModel.showToast(err.localizedMessage ?: "Invalid backup checksum")
                        }
                    }
                }
            } catch (e: Exception) {
                shopViewModel.showToast(e.localizedMessage ?: "Failed to read backup file")
            }
        }
    }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.backupRestoreTitle, onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Text(
                        text = if (strings.langCode == "bn") "লোকাল ব্যাকআপ (SHA-256)" else "Local Backup (SHA-256 Verified)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (strings.langCode == "bn") "স্বয়ংক্রিয় লোকাল ব্যাকআপ" else "Auto Local Backup",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = prefs.autoLocalBackup,
                            onCheckedChange = { shopViewModel.setAutoLocalBackup(it) },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                shopViewModel.createLocalBackup { path, _ ->
                                    val file = File(path)
                                    if (file.exists()) {
                                        PdfAndCsvGenerator.shareFile(context, file, "application/json", "Export Backup")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_local_backup_btn"),
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (strings.langCode == "bn") "ব্যাকআপ তৈরি" else "Backup Now")
                        }
                        OutlinedButton(
                            onClick = { openDocLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_backup_btn"),
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (strings.langCode == "bn") "ফাইল রিস্টোর" else "Restore File")
                        }
                    }
                }
            }

            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = hakimColors.navyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.langCode == "bn") "Google অ্যাকাউন্ট ও ব্যাকআপ" else "Google Account & Sync",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (authState.isSuperAdminVerified) {
                        Button(
                            onClick = { shopViewModel.uploadCloudBackup() },
                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_cloud_backup_btn"),
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (strings.langCode == "bn") "ক্লাউড ব্যাকআপ আপলোড করুন" else "Upload Cloud Backup")
                        }
                    } else if (authState.firebaseUser != null) {
                        Text(
                            text = "${strings.superAdminVerified}: ${authState.firebaseUser?.email ?: authState.firebaseUser?.displayName.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = hakimColors.success,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (strings.langCode == "bn") {
                                "আপনার সব ডেটা নিরাপদে এই ফোনেই সংরক্ষিত আছে। উপর থেকে যেকোনো সময় লোকাল ফাইল ব্যাকআপ ও রিস্টোর করতে পারবেন।"
                            } else {
                                "Your data is safely stored on this device. Use local backup export/restore above anytime."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = if (strings.langCode == "bn") {
                                "Google অ্যাকাউন্ট সংযুক্ত করুন অথবা লোকাল ব্যাকআপ ব্যবহার করুন।"
                            } else {
                                "Connect a Google account or use local backups above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                GoogleSignInHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { uid -> authViewModel.signInOrRegisterWithGoogle(uid, null, null) },
                                    onAuthUser = { uid, displayName, email ->
                                        authViewModel.signInOrRegisterWithGoogle(uid, displayName, email)
                                    },
                                    onAuthError = { err -> authViewModel.setAuthError(err) },
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_google_signin_btn"),
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.googleAdminVerify)
                        }
                    }
                }
            }

            if (authState.isSuperAdminVerified) {
                item {
                    Text(
                        text = if (strings.langCode == "bn") "ক্লাউড ব্যাকআপ তালিকা" else "Cloud Backups",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                when (val cs = cloudState) {
                    is UiState.Loading -> item { CircularProgressIndicator() }
                    is UiState.Error -> item {
                        HakimCard(containerColor = hakimColors.royalRedSoft) {
                            Text(cs.message, color = hakimColors.royalRed)
                        }
                    }
                    is UiState.Success -> {
                        if (cs.data.isEmpty()) {
                            item { Text(strings.noDataYet, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(cs.data, key = { it.id }) { doc ->
                                HakimCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.fileName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${doc.recordCount} records • SHA: ${doc.checksum.take(10)}...",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { pendingCloudRestoreDoc = doc },
                                                modifier = Modifier.testTag("restore_cloud_backup_btn"),
                                            ) {
                                                Icon(
                                                    Icons.Default.CloudDownload,
                                                    contentDescription = if (strings.langCode == "bn") "ক্লাউড রিস্টোর" else "Restore from Cloud",
                                                    tint = hakimColors.navyBlue,
                                                )
                                            }
                                            IconButton(onClick = { shopViewModel.deleteCloudBackup(doc.id) }) {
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

            item {
                Text(
                    text = if (strings.langCode == "bn") "লোকাল ব্যাকআপ ইতিহাস" else "Local Backup History",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (localBackups.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.Backup, strings.noDataYet) }
            } else {
                items(localBackups, key = { it.id }) { rec ->
                    HakimCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.fileName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${rec.recordCount} records • ${Formatters.dateTime(rec.createdAt, strings.langCode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "SHA256: ${rec.checksum.take(16)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoNumberFamily),
                                )
                            }
                            IconButton(
                                onClick = {
                                    val f = File(rec.filePath)
                                    if (f.exists()) {
                                        PdfAndCsvGenerator.shareFile(context, f, "application/json", rec.fileName)
                                    } else {
                                        shopViewModel.showToast("Backup file not found")
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Backup", tint = hakimColors.navyBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestoreJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text(if (strings.langCode == "bn") "রিস্টোর নিশ্চিত করুন" else "Confirm Backup Restore") },
            text = {
                Text(
                    if (strings.langCode == "bn") {
                        "ব্যাকআপ চেকসাম যাচাই সফল ($pendingRestoreCount রেকর্ড)। এটি বর্তমান ডেটাবেস আপডেট/ওভাররাইট করবে।"
                    } else {
                        "Checksum verified ($pendingRestoreCount records). Proceeding will overwrite matching local records."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.verifyAndRestoreBackup(json)
                        pendingRestoreJson = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) { Text(strings.cancel) }
            },
        )
    }

    pendingCloudRestoreDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingCloudRestoreDoc = null },
            title = { Text(if (strings.langCode == "bn") "ক্লাউড রিস্টোর নিশ্চিত করুন" else "Confirm Cloud Restore") },
            text = {
                Text(
                    if (strings.langCode == "bn") {
                        "${doc.fileName} (${doc.recordCount} রেকর্ড) থেকে লোকাল ডেটাবেসে রিস্টোর করবেন? একই আইডির তথ্য আপডেট হবে।"
                    } else {
                        "Restore ${doc.fileName} (${doc.recordCount} records) into your local database? Matching records will be updated."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.restoreCloudBackup(doc)
                        pendingCloudRestoreDoc = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                    modifier = Modifier.testTag("confirm_cloud_restore_btn"),
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCloudRestoreDoc = null }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
fun SettingsScreen(
    shopViewModel: ShopViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current

    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val purchases by shopViewModel.purchases.collectAsStateWithLifecycle()

    var taxInput by remember(prefs.defaultTaxRate) { mutableStateOf(prefs.defaultTaxRate.toString()) }
    var footerInput by remember(prefs.invoiceFooter) { mutableStateOf(prefs.invoiceFooter) }
    var reminderDaysInput by remember(prefs.reminderDays) { mutableStateOf(prefs.reminderDays.toString()) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showChangePin by remember { mutableStateOf(false) }
    var showEditOwner by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.settingsTitle, onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Brand & Owner Identity
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HakimCircularLogo(size = 60.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(Constants.OFFICIAL_APP_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                authState.owner?.ownerName ?: "Owner",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "${authState.owner?.email.orEmpty()} • ${authState.owner?.phone.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(onClick = { showEditOwner = true }) { Text(strings.edit) }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (authState.firebaseUser == null) {
                        OutlinedButton(
                            onClick = {
                                GoogleSignInHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { uid -> authViewModel.signInOrRegisterWithGoogle(uid, null, null) },
                                    onAuthUser = { uid, displayName, email ->
                                        authViewModel.signInOrRegisterWithGoogle(uid, displayName, email)
                                    },
                                    onAuthError = { err -> authViewModel.setAuthError(err) },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(strings.googleAdminVerify) }
                    } else {
                        Text(
                            text = "${strings.superAdminVerified}: ${authState.firebaseUser?.email ?: authState.firebaseUser?.displayName.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = hakimColors.success,
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { GoogleSignInHelper.signOutGoogle(credentialManager, scope) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Disconnect Google Account") }
                    }
                }
            }

            // Language, Theme & Currency
            item {
                HakimCard {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == "bn",
                            onClick = { shopViewModel.setLanguage("bn") },
                            label = { Text(strings.bengali) },
                            modifier = Modifier.testTag("lang_bn_chip"),
                        )
                        FilterChip(
                            selected = prefs.language == "en",
                            onClick = { shopViewModel.setLanguage("en") },
                            label = { Text(strings.english) },
                            modifier = Modifier.testTag("lang_en_chip"),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.darkTheme, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.darkTheme, onCheckedChange = { shopViewModel.setDarkTheme(it) })
                    }
                    Text(
                        "Currency: Bangladeshi Taka (${Constants.CURRENCY_SYMBOL})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Tax, Invoice Footer & Notifications
            item {
                HakimCard {
                    Text("POS, Invoice & Alerts", style = MaterialTheme.typography.titleSmall)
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
                        label = { Text("Invoice Footer") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reminderDaysInput,
                        onValueChange = { reminderDaysInput = it },
                        label = { Text("Due / Expiry Reminder Days") },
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
                            shopViewModel.showToast("Settings saved")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(strings.save) }
                }
            }

            // Security & Auto-Lock
            item {
                HakimCard {
                    Text("Security & Access Control", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    if (authState.biometricAvailable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.unlockWithFingerprint)
                            Switch(
                                checked = authState.owner?.biometricEnabled == true,
                                onCheckedChange = { shopViewModel.toggleBiometric(it) },
                            )
                        }
                    }
                    Text("Auto-Lock Timeout (minutes)", style = MaterialTheme.typography.bodySmall)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showChangePassword = true }, modifier = Modifier.weight(1f)) {
                            Text(strings.changePassword)
                        }
                        OutlinedButton(onClick = { showChangePin = true }, modifier = Modifier.weight(1f)) {
                            Text("Change PIN")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { authViewModel.lockNow() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.lockAppNow)
                        }
                        Button(
                            onClick = { authViewModel.secureLogout() },
                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("secure_logout_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.logout)
                        }
                    }
                }
            }

            // Database Statistics
            item {
                HakimCard {
                    Text("Database Statistics", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Products: ${products.size} | Customers: ${customers.size} | Sales: ${sales.size} | Purchases: ${purchases.size}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                    )
                }
            }

            // Session History
            item {
                Text(strings.activeSessions, style = MaterialTheme.typography.titleMedium)
            }
            items(authState.sessions.take(10), key = { it.id }) { sess ->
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
            title = { Text("Change Security PIN") },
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
            title = { Text("Edit Owner Profile") },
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
