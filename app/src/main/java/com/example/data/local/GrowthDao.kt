package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowthDao {
    // Branches
    @Query("SELECT * FROM branches ORDER BY isMain DESC, createdAt ASC")
    fun observeBranches(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches ORDER BY isMain DESC, createdAt ASC")
    suspend fun getBranchesOnce(): List<BranchEntity>

    @Upsert
    suspend fun upsertBranch(branch: BranchEntity)

    @Delete
    suspend fun deleteBranch(branch: BranchEntity)

    // Variants
    @Query("SELECT * FROM product_variants ORDER BY createdAt DESC")
    fun observeAllVariants(): Flow<List<ProductVariantEntity>>

    @Query("SELECT * FROM product_variants WHERE productId = :productId ORDER BY variantName ASC")
    fun observeVariantsForProduct(productId: String): Flow<List<ProductVariantEntity>>

    @Upsert
    suspend fun upsertVariant(variant: ProductVariantEntity)

    @Delete
    suspend fun deleteVariant(variant: ProductVariantEntity)

    // Batches
    @Query("SELECT * FROM product_batches ORDER BY expiryDate ASC")
    fun observeAllBatches(): Flow<List<ProductBatchEntity>>

    @Query("SELECT * FROM product_batches WHERE productId = :productId ORDER BY expiryDate ASC")
    fun observeBatchesForProduct(productId: String): Flow<List<ProductBatchEntity>>

    @Upsert
    suspend fun upsertBatch(batch: ProductBatchEntity)

    @Delete
    suspend fun deleteBatch(batch: ProductBatchEntity)

    // Quotations & Challans
    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    fun observeQuotations(): Flow<List<QuotationEntity>>

    @Upsert
    suspend fun upsertQuotation(quotation: QuotationEntity)

    @Delete
    suspend fun deleteQuotation(quotation: QuotationEntity)

    // Vouchers
    @Query("SELECT * FROM vouchers ORDER BY createdAt DESC")
    fun observeVouchers(): Flow<List<VoucherEntity>>

    @Query("SELECT * FROM vouchers WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun findVoucherByCode(code: String): VoucherEntity?

    @Upsert
    suspend fun upsertVoucher(voucher: VoucherEntity)

    @Delete
    suspend fun deleteVoucher(voucher: VoucherEntity)

    // Loyalty Points
    @Query("SELECT * FROM loyalty_transactions ORDER BY date DESC LIMIT 300")
    fun observeLoyaltyTransactions(): Flow<List<LoyaltyTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoyaltyTransaction(tx: LoyaltyTransactionEntity)

    // Due Reminders
    @Query("SELECT * FROM due_reminders ORDER BY scheduledDate ASC, createdAt DESC")
    fun observeDueReminders(): Flow<List<DueReminderEntity>>

    @Upsert
    suspend fun upsertDueReminder(reminder: DueReminderEntity)

    @Delete
    suspend fun deleteDueReminder(reminder: DueReminderEntity)
}
