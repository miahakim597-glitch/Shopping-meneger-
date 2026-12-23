package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        LoginSessionEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        CustomerTransactionEntity::class,
        PaymentEntity::class,
        SupplierEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        ReturnEntity::class,
        ExpenseEntity::class,
        CashbookEntity::class,
        BankAccountEntity::class,
        BankTransactionEntity::class,
        StockMovementEntity::class,
        NotificationEntity::class,
        EmployeeEntity::class,
        EmployeeAttendanceEntity::class,
        SalaryPaymentEntity::class,
        WarrantyEntity::class,
        BackupRecordEntity::class,
        // Growth suite tables (v2)
        BranchEntity::class,
        ProductVariantEntity::class,
        ProductBatchEntity::class,
        QuotationEntity::class,
        VoucherEntity::class,
        LoyaltyTransactionEntity::class,
        DueReminderEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class HakimDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun salesDao(): SalesDao
    abstract fun accountingDao(): AccountingDao
    abstract fun operationsDao(): OperationsDao
    abstract fun growthDao(): GrowthDao

    companion object {
        @Volatile
        private var INSTANCE: HakimDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `branches` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `businessType` TEXT NOT NULL,
                        `isMain` INTEGER NOT NULL,
                        `monthlyTarget` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `product_variants` (
                        `id` TEXT NOT NULL,
                        `productId` TEXT NOT NULL,
                        `variantName` TEXT NOT NULL,
                        `sku` TEXT NOT NULL,
                        `extraPrice` REAL NOT NULL,
                        `stockQty` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_variants_productId` ON `product_variants` (`productId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `product_batches` (
                        `id` TEXT NOT NULL,
                        `productId` TEXT NOT NULL,
                        `batchNumber` TEXT NOT NULL,
                        `manufacturingDate` INTEGER,
                        `expiryDate` INTEGER,
                        `quantity` REAL NOT NULL,
                        `unitCost` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_batches_productId` ON `product_batches` (`productId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_batches_expiryDate` ON `product_batches` (`expiryDate`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quotations` (
                        `id` TEXT NOT NULL,
                        `quoteNo` TEXT NOT NULL,
                        `docType` TEXT NOT NULL,
                        `customerId` TEXT,
                        `customerName` TEXT NOT NULL,
                        `customerPhone` TEXT NOT NULL,
                        `deliveryAddress` TEXT NOT NULL,
                        `itemsSummary` TEXT NOT NULL,
                        `itemsJson` TEXT NOT NULL,
                        `subtotal` REAL NOT NULL,
                        `discount` REAL NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `advancePaid` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `validUntil` INTEGER,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_docType` ON `quotations` (`docType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_status` ON `quotations` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_createdAt` ON `quotations` (`createdAt`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vouchers` (
                        `id` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `discountType` TEXT NOT NULL,
                        `discountValue` REAL NOT NULL,
                        `minOrderAmount` REAL NOT NULL,
                        `expiryDate` INTEGER,
                        `usedCount` INTEGER NOT NULL,
                        `maxUses` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vouchers_code` ON `vouchers` (`code`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loyalty_transactions` (
                        `id` TEXT NOT NULL,
                        `customerId` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `pointsDelta` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `saleId` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loyalty_transactions_customerId` ON `loyalty_transactions` (`customerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loyalty_transactions_date` ON `loyalty_transactions` (`date`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `due_reminders` (
                        `id` TEXT NOT NULL,
                        `customerId` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `customerPhone` TEXT NOT NULL,
                        `dueAmount` REAL NOT NULL,
                        `scheduledDate` INTEGER NOT NULL,
                        `channel` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `sentAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_reminders_customerId` ON `due_reminders` (`customerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_due_reminders_scheduledDate` ON `due_reminders` (`scheduledDate`)")
            }
        }

        fun getInstance(context: Context): HakimDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HakimDatabase::class.java,
                    "hakim_shop_manager.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
