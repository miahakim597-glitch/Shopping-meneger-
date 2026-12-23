package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val businessType: String = "GENERAL",
    val isMain: Boolean = false,
    val monthlyTarget: Double = 0.0,
    val createdAt: Long,
)

@Entity(tableName = "product_variants", indices = [Index("productId")])
data class ProductVariantEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val variantName: String,
    val sku: String,
    val extraPrice: Double = 0.0,
    val stockQty: Double = 0.0,
    val createdAt: Long,
)

@Entity(tableName = "product_batches", indices = [Index("productId"), Index("expiryDate")])
data class ProductBatchEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val batchNumber: String,
    val manufacturingDate: Long? = null,
    val expiryDate: Long? = null,
    val quantity: Double = 0.0,
    val unitCost: Double = 0.0,
    val createdAt: Long,
)

@Entity(tableName = "quotations", indices = [Index("docType"), Index("status"), Index("createdAt")])
data class QuotationEntity(
    @PrimaryKey val id: String,
    val quoteNo: String,
    val docType: String, // QUOTATION, CHALLAN
    val customerId: String? = null,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String = "",
    val itemsSummary: String,
    val itemsJson: String,
    val subtotal: Double,
    val discount: Double = 0.0,
    val totalAmount: Double,
    val advancePaid: Double = 0.0,
    val status: String = "DRAFT", // DRAFT, SENT, ACCEPTED, DELIVERED, CONVERTED
    val validUntil: Long? = null,
    val note: String = "",
    val createdAt: Long,
)

@Entity(tableName = "vouchers", indices = [Index("code")])
data class VoucherEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val discountType: String = "FIXED", // FIXED, PERCENT
    val discountValue: Double,
    val minOrderAmount: Double = 0.0,
    val expiryDate: Long? = null,
    val usedCount: Int = 0,
    val maxUses: Int = 100,
    val isActive: Boolean = true,
    val createdAt: Long,
)

@Entity(tableName = "loyalty_transactions", indices = [Index("customerId"), Index("date")])
data class LoyaltyTransactionEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val pointsDelta: Int,
    val reason: String,
    val saleId: String = "",
    val date: Long,
)

@Entity(tableName = "due_reminders", indices = [Index("customerId"), Index("scheduledDate")])
data class DueReminderEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val dueAmount: Double,
    val scheduledDate: Long,
    val channel: String = "WHATSAPP", // WHATSAPP, SMS
    val message: String,
    val status: String = "PENDING", // PENDING, SENT
    val sentAt: Long? = null,
    val createdAt: Long,
)
