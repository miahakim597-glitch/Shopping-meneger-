package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hakim_settings")

data class AppPreferences(
    val language: String = Constants.DEFAULT_LANGUAGE,
    val darkTheme: Boolean = false,
    val themeMode: String = "LIGHT", // LIGHT, DARK, SYSTEM
    val businessType: String = "MUDI",
    val activeBranchId: String = "branch_main",
    val defaultTaxRate: Double = 0.0,
    val invoiceFooter: String = "ধন্যবাদ! আবার আসবেন। | Thank you for shopping with HAKIM SHOP MANAGER.",
    val notificationSound: Boolean = true,
    val reminderDays: Int = 7,
    val autoLockMinutes: Int = 5,
    val autoLocalBackup: Boolean = true,
    val openingCash: Double = 0.0,
    val lastBackgroundAt: Long = 0L,
    val isAppLocked: Boolean = false,
    // Mobile Wallet / Payment QR
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val rocketNumber: String = "",
    val merchantLabel: String = Constants.OFFICIAL_APP_NAME,
    // Thermal Bluetooth Printer
    val printerMacAddress: String = "",
    val printerName: String = "",
    val printerPaperWidth: Int = 58, // 58 or 80 mm
    // Loyalty Program
    val loyaltyPointsPer100: Int = 2,
    val loyaltyRedeemValue: Double = 1.0,
    // WhatsApp / SMS Reminders
    val reminderTemplateBn: String = "আসসালামু আলাইকুম {name}, HAKIM SHOP MANAGER-এ আপনার বাকি {amount}। সুবিধামতো পরিশোধ করার অনুরোধ রইল। ধন্যবাদ।",
    val reminderTemplateEn: String = "Hello {name}, your remaining due at HAKIM SHOP MANAGER is {amount}. Please settle at your convenience. Thank you.",
    // Custom Shop Photo / Logo
    val shopPhotoUri: String = "",
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BUSINESS_TYPE = stringPreferencesKey("business_type")
        val ACTIVE_BRANCH_ID = stringPreferencesKey("active_branch_id")
        val TAX_RATE = doublePreferencesKey("tax_rate")
        val INVOICE_FOOTER = stringPreferencesKey("invoice_footer")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound")
        val REMINDER_DAYS = intPreferencesKey("reminder_days")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val AUTO_LOCAL_BACKUP = booleanPreferencesKey("auto_local_backup")
        val OPENING_CASH = doublePreferencesKey("opening_cash")
        val LAST_BACKGROUND_AT = longPreferencesKey("last_background_at")
        val IS_APP_LOCKED = booleanPreferencesKey("is_app_locked")
        val BKASH_NUMBER = stringPreferencesKey("bkash_number")
        val NAGAD_NUMBER = stringPreferencesKey("nagad_number")
        val ROCKET_NUMBER = stringPreferencesKey("rocket_number")
        val MERCHANT_LABEL = stringPreferencesKey("merchant_label")
        val PRINTER_MAC = stringPreferencesKey("printer_mac")
        val PRINTER_NAME = stringPreferencesKey("printer_name")
        val PRINTER_WIDTH = intPreferencesKey("printer_width")
        val LOYALTY_PER_100 = intPreferencesKey("loyalty_per_100")
        val LOYALTY_REDEEM_VAL = doublePreferencesKey("loyalty_redeem_val")
        val REMINDER_TEMPLATE_BN = stringPreferencesKey("reminder_template_bn")
        val REMINDER_TEMPLATE_EN = stringPreferencesKey("reminder_template_en")
        val SHOP_PHOTO_URI = stringPreferencesKey("shop_photo_uri")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val legacyDark = prefs[Keys.DARK_THEME] ?: false
        val resolvedMode = prefs[Keys.THEME_MODE] ?: if (legacyDark) "DARK" else "LIGHT"
        AppPreferences(
            language = prefs[Keys.LANGUAGE] ?: Constants.DEFAULT_LANGUAGE,
            darkTheme = resolvedMode == "DARK",
            themeMode = resolvedMode,
            businessType = prefs[Keys.BUSINESS_TYPE] ?: "MUDI",
            activeBranchId = prefs[Keys.ACTIVE_BRANCH_ID] ?: "branch_main",
            defaultTaxRate = prefs[Keys.TAX_RATE] ?: 0.0,
            invoiceFooter = prefs[Keys.INVOICE_FOOTER]
                ?: "ধন্যবাদ! আবার আসবেন। | Thank you for shopping with HAKIM SHOP MANAGER.",
            notificationSound = prefs[Keys.NOTIFICATION_SOUND] ?: true,
            reminderDays = prefs[Keys.REMINDER_DAYS] ?: 7,
            autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 5,
            autoLocalBackup = prefs[Keys.AUTO_LOCAL_BACKUP] ?: true,
            openingCash = prefs[Keys.OPENING_CASH] ?: 0.0,
            lastBackgroundAt = prefs[Keys.LAST_BACKGROUND_AT] ?: 0L,
            isAppLocked = prefs[Keys.IS_APP_LOCKED] ?: false,
            bkashNumber = prefs[Keys.BKASH_NUMBER] ?: "",
            nagadNumber = prefs[Keys.NAGAD_NUMBER] ?: "",
            rocketNumber = prefs[Keys.ROCKET_NUMBER] ?: "",
            merchantLabel = prefs[Keys.MERCHANT_LABEL] ?: Constants.OFFICIAL_APP_NAME,
            printerMacAddress = prefs[Keys.PRINTER_MAC] ?: "",
            printerName = prefs[Keys.PRINTER_NAME] ?: "",
            printerPaperWidth = prefs[Keys.PRINTER_WIDTH] ?: 58,
            loyaltyPointsPer100 = prefs[Keys.LOYALTY_PER_100] ?: 2,
            loyaltyRedeemValue = prefs[Keys.LOYALTY_REDEEM_VAL] ?: 1.0,
            reminderTemplateBn = prefs[Keys.REMINDER_TEMPLATE_BN]
                ?: "আসসালামু আলাইকুম {name}, HAKIM SHOP MANAGER-এ আপনার বাকি {amount}। সুবিধামতো পরিশোধ করার অনুরোধ রইল। ধন্যবাদ।",
            reminderTemplateEn = prefs[Keys.REMINDER_TEMPLATE_EN]
                ?: "Hello {name}, your remaining due at HAKIM SHOP MANAGER is {amount}. Please settle at your convenience. Thank you.",
            shopPhotoUri = prefs[Keys.SHOP_PHOTO_URI] ?: "",
        )
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.DARK_THEME] = enabled
            it[Keys.THEME_MODE] = if (enabled) "DARK" else "LIGHT"
        }
    }

    suspend fun setThemeMode(mode: String) {
        val clean = if (mode in setOf("LIGHT", "DARK", "SYSTEM")) mode else "LIGHT"
        context.dataStore.edit {
            it[Keys.THEME_MODE] = clean
            it[Keys.DARK_THEME] = clean == "DARK"
        }
    }

    suspend fun setBusinessType(type: String) {
        context.dataStore.edit { it[Keys.BUSINESS_TYPE] = type }
    }

    suspend fun setActiveBranchId(branchId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_BRANCH_ID] = branchId }
    }

    suspend fun setPaymentQrConfig(bkash: String, nagad: String, rocket: String, label: String) {
        context.dataStore.edit {
            it[Keys.BKASH_NUMBER] = bkash.trim()
            it[Keys.NAGAD_NUMBER] = nagad.trim()
            it[Keys.ROCKET_NUMBER] = rocket.trim()
            it[Keys.MERCHANT_LABEL] = label.trim().ifBlank { Constants.OFFICIAL_APP_NAME }
        }
    }

    suspend fun setPrinterConfig(mac: String, name: String, widthMm: Int) {
        context.dataStore.edit {
            it[Keys.PRINTER_MAC] = mac.trim()
            it[Keys.PRINTER_NAME] = name.trim()
            it[Keys.PRINTER_WIDTH] = if (widthMm == 80) 80 else 58
        }
    }

    suspend fun setLoyaltyConfig(pointsPer100: Int, redeemValue: Double) {
        context.dataStore.edit {
            it[Keys.LOYALTY_PER_100] = pointsPer100.coerceIn(0, 50)
            it[Keys.LOYALTY_REDEEM_VAL] = redeemValue.coerceIn(0.1, 100.0)
        }
    }

    suspend fun setReminderTemplates(templateBn: String, templateEn: String) {
        context.dataStore.edit {
            it[Keys.REMINDER_TEMPLATE_BN] = templateBn
            it[Keys.REMINDER_TEMPLATE_EN] = templateEn
        }
    }

    suspend fun setDefaultTaxRate(rate: Double) {
        context.dataStore.edit { it[Keys.TAX_RATE] = rate.coerceIn(0.0, 50.0) }
    }

    suspend fun setInvoiceFooter(footer: String) {
        context.dataStore.edit { it[Keys.INVOICE_FOOTER] = footer }
    }

    suspend fun setNotificationSound(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_SOUND] = enabled }
    }

    suspend fun setReminderDays(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_DAYS] = days.coerceIn(1, 60) }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_MINUTES] = minutes }
    }

    suspend fun setAutoLocalBackup(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LOCAL_BACKUP] = enabled }
    }

    suspend fun setOpeningCash(amount: Double) {
        context.dataStore.edit { it[Keys.OPENING_CASH] = amount }
    }

    suspend fun setLastBackgroundAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKGROUND_AT] = timestamp }
    }

    suspend fun setLocked(locked: Boolean) {
        context.dataStore.edit { it[Keys.IS_APP_LOCKED] = locked }
    }

    suspend fun setShopPhotoUri(uri: String) {
        context.dataStore.edit { it[Keys.SHOP_PHOTO_URI] = uri.trim() }
    }
}
