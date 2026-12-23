package com.example.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.remote.CloudBackupDoc
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.ui.viewmodel.UiState
import com.example.utils.rememberLiveDeviceClock

@Composable
fun PrivateAdminConsoleScreen(
    shopViewModel: ShopViewModel,
    authViewModel: AuthViewModel,
    growthViewModel: GrowthViewModel,
    onBack: () -> Unit,
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()

    // Strict silent guard: render nothing and immediately return if not verified
    if (!authState.isSuperAdminVerified) {
        LaunchedEffect(Unit) { onBack() }
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val isBn = strings.langCode == "bn"
    val liveClock = rememberLiveDeviceClock(strings.langCode)

    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val purchases by shopViewModel.purchases.collectAsStateWithLifecycle()
    val branches by growthViewModel.branches.collectAsStateWithLifecycle()
    val vouchers by growthViewModel.vouchers.collectAsStateWithLifecycle()
    val reminders by growthViewModel.dueReminders.collectAsStateWithLifecycle()
    val quotations by growthViewModel.quotations.collectAsStateWithLifecycle()
    val cloudState by shopViewModel.cloudBackupsState.collectAsStateWithLifecycle()

    var pendingRestoreDoc by remember { mutableStateOf<CloudBackupDoc?>(null) }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = if (isBn) "প্রাইভেট সিস্টেম কনসোল" else "Private System Console",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Verified identity & device diagnostics
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = hakimColors.success)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "যাচাইকৃত অ্যাক্সেস" else "Verified Console Access",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "UID: ${Constants.SUPER_ADMIN_UID}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoNumberFamily),
                        color = hakimColors.success,
                    )
                    Text(
                        text = "Email: ${authState.firebaseUser?.email.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            // Live Mobile Clock & Device Diagnostics
            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Devices, contentDescription = null, tint = hakimColors.navyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "ডিভাইস ও সময় তথ্য" else "Device & Clock Diagnostics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = hakimColors.royalRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${liveClock.formattedDay}, ${liveClock.formattedDate} • ${liveClock.formattedTime} (${liveClock.timeZoneId})",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoNumberFamily),
                        )
                    }
                }
            }

            // Database statistics & quick alert refresh
            item {
                HakimCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = hakimColors.navyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "ডেটাবেস পরিসংখ্যান" else "Database Statistics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Products: ${products.size} | Customers: ${customers.size} | Sales: ${sales.size} | Purchases: ${purchases.size}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Branches: ${branches.size} | Quotations: ${quotations.size} | Vouchers: ${vouchers.size} | Reminders: ${reminders.size}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            shopViewModel.refreshAlerts()
                            shopViewModel.showToast(if (isBn) "অ্যালার্ট রিফ্রেশ হয়েছে" else "Alerts refreshed")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "অ্যালার্ট রিফ্রেশ করুন" else "Refresh Alerts")
                    }
                }
            }

            // Cloud Backups Control
            item {
                HakimCard {
                    Text(
                        text = if (isBn) "ক্লাউড ব্যাকআপ ম্যানেজার" else "Cloud Backup Manager",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { shopViewModel.uploadCloudBackup() },
                        colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "ক্লাউড ব্যাকআপ আপলোড করুন" else "Upload Cloud Backup")
                    }
                }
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
                        item {
                            Text(
                                text = strings.noDataYet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
                                        IconButton(onClick = { pendingRestoreDoc = doc }) {
                                            Icon(Icons.Default.CloudDownload, contentDescription = "Restore Cloud Backup", tint = hakimColors.navyBlue)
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

            // Active sessions list
            item {
                Text(strings.activeSessions, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(authState.sessions.take(10), key = { it.id }) { sess ->
                HakimCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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

    pendingRestoreDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingRestoreDoc = null },
            title = { Text(if (isBn) "ক্লাউড রিস্টোর নিশ্চিত করুন" else "Confirm Cloud Restore") },
            text = {
                Text(
                    if (isBn) {
                        "${doc.fileName} (${doc.recordCount} রেকর্ড) থেকে লোকাল ডেটাবেসে রিস্টোর করবেন?"
                    } else {
                        "Restore ${doc.fileName} (${doc.recordCount} records) into local database?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.restoreCloudBackup(doc)
                        pendingRestoreDoc = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreDoc = null }) { Text(strings.cancel) }
            },
        )
    }
}
