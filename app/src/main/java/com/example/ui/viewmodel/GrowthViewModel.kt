package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BranchEntity
import com.example.data.local.DueReminderEntity
import com.example.data.local.GrowthDao
import com.example.data.local.LoyaltyTransactionEntity
import com.example.data.local.ProductBatchEntity
import com.example.data.local.ProductVariantEntity
import com.example.data.local.QuotationEntity
import com.example.data.local.VoucherEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.ShopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class GrowthViewModel(
    private val growthDao: GrowthDao,
    private val shopRepo: ShopRepository,
    private val settings: SettingsDataStore,
) : ViewModel() {

    init {
        viewModelScope.launch {
            ensureDefaultBranch()
        }
    }

    val preferences: StateFlow<AppPreferences> = settings.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val branches: StateFlow<List<BranchEntity>> = growthDao.observeBranches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val variants: StateFlow<List<ProductVariantEntity>> = growthDao.observeAllVariants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val batches: StateFlow<List<ProductBatchEntity>> = growthDao.observeAllBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quotations: StateFlow<List<QuotationEntity>> = growthDao.observeQuotations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val vouchers: StateFlow<List<VoucherEntity>> = growthDao.observeVouchers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val loyaltyTransactions: StateFlow<List<LoyaltyTransactionEntity>> = growthDao.observeLoyaltyTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dueReminders: StateFlow<List<DueReminderEntity>> = growthDao.observeDueReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    private suspend fun ensureDefaultBranch() {
        if (growthDao.getBranchesOnce().isEmpty()) {
            val prefs = settings.preferences.first()
            growthDao.upsertBranch(
                BranchEntity(
                    id = "branch_main",
                    name = "Main Shop Branch",
                    address = "Primary Outlet",
                    phone = "",
                    businessType = prefs.businessType,
                    isMain = true,
                    monthlyTarget = 100_000.0,
                    createdAt = System.currentTimeMillis(),
                )
            )
            settings.setActiveBranchId("branch_main")
        }
    }

    // --- Theme & Business Category ---
    fun setThemeMode(mode: String) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setBusinessType(typeId: String) {
        viewModelScope.launch { settings.setBusinessType(typeId) }
    }

    // --- Branches ---
    fun saveBranch(
        id: String?,
        name: String,
        address: String,
        phone: String,
        businessType: String,
        monthlyTarget: Double,
        isMain: Boolean = false,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val branchId = id ?: "br_${UUID.randomUUID().toString().take(8)}"
            growthDao.upsertBranch(
                BranchEntity(
                    id = branchId,
                    name = name.trim(),
                    address = address.trim(),
                    phone = phone.trim(),
                    businessType = businessType,
                    isMain = isMain || branchId == "branch_main",
                    monthlyTarget = monthlyTarget.coerceAtLeast(0.0),
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "Branch saved: $name"
        }
    }

    fun selectActiveBranch(branchId: String) {
        viewModelScope.launch {
            settings.setActiveBranchId(branchId)
            val branch = growthDao.getBranchesOnce().firstOrNull { it.id == branchId }
            if (branch != null) {
                settings.setBusinessType(branch.businessType)
                _feedback.value = "Active branch: ${branch.name}"
            }
        }
    }

    fun deleteBranch(branch: BranchEntity) {
        if (branch.isMain) {
            _feedback.value = "Cannot delete the main branch"
            return
        }
        viewModelScope.launch {
            growthDao.deleteBranch(branch)
            if (preferences.value.activeBranchId == branch.id) {
                settings.setActiveBranchId("branch_main")
            }
        }
    }

    // --- Variants & Batches ---
    fun saveVariant(productId: String, variantName: String, sku: String, extraPrice: Double, stockQty: Double) {
        if (productId.isBlank() || variantName.isBlank()) return
        viewModelScope.launch {
            growthDao.upsertVariant(
                ProductVariantEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    variantName = variantName.trim(),
                    sku = sku.trim().ifBlank { "VAR-${System.currentTimeMillis().toString().takeLast(4)}" },
                    extraPrice = extraPrice,
                    stockQty = stockQty.coerceAtLeast(0.0),
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "Variant added: $variantName"
        }
    }

    fun deleteVariant(variant: ProductVariantEntity) {
        viewModelScope.launch { growthDao.deleteVariant(variant) }
    }

    fun saveBatch(productId: String, batchNumber: String, expiryDate: Long?, quantity: Double, unitCost: Double) {
        if (productId.isBlank() || batchNumber.isBlank()) return
        viewModelScope.launch {
            growthDao.upsertBatch(
                ProductBatchEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    batchNumber = batchNumber.trim(),
                    expiryDate = expiryDate,
                    quantity = quantity.coerceAtLeast(0.0),
                    unitCost = unitCost.coerceAtLeast(0.0),
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "Batch added: $batchNumber"
        }
    }

    fun deleteBatch(batch: ProductBatchEntity) {
        viewModelScope.launch { growthDao.deleteBatch(batch) }
    }

    // --- Quotations & Delivery Challans ---
    fun saveQuotation(
        docType: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        subtotal: Double,
        discount: Double,
        advancePaid: Double,
        note: String,
    ) {
        if (customerName.isBlank() || itemsSummary.isBlank()) return
        viewModelScope.launch {
            val prefix = if (docType == "CHALLAN") "CHL" else "QTN"
            val num = "$prefix-${System.currentTimeMillis().toString().takeLast(5)}"
            val total = (subtotal - discount).coerceAtLeast(0.0)
            growthDao.upsertQuotation(
                QuotationEntity(
                    id = UUID.randomUUID().toString(),
                    quoteNo = num,
                    docType = docType,
                    customerName = customerName.trim(),
                    customerPhone = customerPhone.trim(),
                    deliveryAddress = deliveryAddress.trim(),
                    itemsSummary = itemsSummary.trim(),
                    itemsJson = itemsSummary.trim(),
                    subtotal = subtotal.coerceAtLeast(0.0),
                    discount = discount.coerceAtLeast(0.0),
                    totalAmount = total,
                    advancePaid = advancePaid.coerceAtLeast(0.0),
                    status = "DRAFT",
                    note = note.trim(),
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "$num created"
        }
    }

    fun updateQuotationStatus(quotation: QuotationEntity, newStatus: String) {
        viewModelScope.launch {
            growthDao.upsertQuotation(quotation.copy(status = newStatus))
            _feedback.value = "${quotation.quoteNo} → $newStatus"
        }
    }

    fun deleteQuotation(quotation: QuotationEntity) {
        viewModelScope.launch { growthDao.deleteQuotation(quotation) }
    }

    // --- Loyalty Points & Vouchers ---
    fun saveLoyaltyConfig(pointsPer100: Int, redeemValue: Double) {
        viewModelScope.launch {
            settings.setLoyaltyConfig(pointsPer100, redeemValue)
            _feedback.value = "Loyalty rules saved"
        }
    }

    fun recordLoyaltyPoints(customerId: String, customerName: String, pointsDelta: Int, reason: String) {
        if (pointsDelta == 0) return
        viewModelScope.launch {
            growthDao.insertLoyaltyTransaction(
                LoyaltyTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    customerId = customerId,
                    customerName = customerName,
                    pointsDelta = pointsDelta,
                    reason = reason.ifBlank { if (pointsDelta > 0) "Points Earned" else "Points Redeemed" },
                    date = System.currentTimeMillis(),
                )
            )
            _feedback.value = if (pointsDelta > 0) "+$pointsDelta points awarded" else "${pointsDelta} points redeemed"
        }
    }

    fun saveVoucher(code: String, title: String, discountType: String, discountValue: Double, minOrder: Double, maxUses: Int) {
        if (code.isBlank()) return
        viewModelScope.launch {
            growthDao.upsertVoucher(
                VoucherEntity(
                    id = UUID.randomUUID().toString(),
                    code = code.trim().uppercase(),
                    title = title.trim().ifBlank { code.trim().uppercase() },
                    discountType = discountType,
                    discountValue = discountValue.coerceAtLeast(0.0),
                    minOrderAmount = minOrder.coerceAtLeast(0.0),
                    maxUses = maxUses.coerceAtLeast(1),
                    isActive = true,
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "Voucher ${code.trim().uppercase()} created"
        }
    }

    fun toggleVoucherActive(voucher: VoucherEntity) {
        viewModelScope.launch {
            growthDao.upsertVoucher(voucher.copy(isActive = !voucher.isActive))
        }
    }

    fun deleteVoucher(voucher: VoucherEntity) {
        viewModelScope.launch { growthDao.deleteVoucher(voucher) }
    }

    // --- Payment QR & Thermal Printer ---
    fun savePaymentQrConfig(bkash: String, nagad: String, rocket: String, label: String) {
        viewModelScope.launch {
            settings.setPaymentQrConfig(bkash, nagad, rocket, label)
            _feedback.value = "Payment QR numbers saved"
        }
    }

    fun savePrinterConfig(mac: String, name: String, widthMm: Int) {
        viewModelScope.launch {
            settings.setPrinterConfig(mac, name, widthMm)
            _feedback.value = "Printer saved: $name (${widthMm}mm)"
        }
    }

    // --- WhatsApp / SMS Reminders ---
    fun saveReminderTemplates(templateBn: String, templateEn: String) {
        viewModelScope.launch {
            settings.setReminderTemplates(templateBn, templateEn)
            _feedback.value = "Reminder templates saved"
        }
    }

    fun scheduleReminder(
        customerId: String,
        customerName: String,
        customerPhone: String,
        dueAmount: Double,
        channel: String,
        message: String,
        scheduledDate: Long,
    ) {
        viewModelScope.launch {
            growthDao.upsertDueReminder(
                DueReminderEntity(
                    id = UUID.randomUUID().toString(),
                    customerId = customerId,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    dueAmount = dueAmount,
                    scheduledDate = scheduledDate,
                    channel = channel,
                    message = message,
                    status = "PENDING",
                    createdAt = System.currentTimeMillis(),
                )
            )
            _feedback.value = "Reminder scheduled for $customerName"
        }
    }

    fun markReminderSent(reminder: DueReminderEntity) {
        viewModelScope.launch {
            growthDao.upsertDueReminder(reminder.copy(status = "SENT", sentAt = System.currentTimeMillis()))
        }
    }

    fun deleteReminder(reminder: DueReminderEntity) {
        viewModelScope.launch { growthDao.deleteDueReminder(reminder) }
    }
}
