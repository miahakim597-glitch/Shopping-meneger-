package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val ownerName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val passwordSalt: String,
    val pinHash: String,
    val pinSalt: String,
    val recoveryCodeHash: String,
    val recoveryCodeSalt: String,
    val biometricEnabled: Boolean = false,
    val firebaseUid: String? = null,
    val role: String = "OWNER",
    val createdAt: Long,
    val lastLoginAt: Long,
)

@Entity(tableName = "login_sessions")
data class LoginSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val loginMethod: String, // PASSWORD, PIN, BIOMETRIC, GOOGLE
    val deviceInfo: String,
    val timestamp: Long,
    val active: Boolean = true,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "products",
    indices = [Index("barcode"), Index("code"), Index("categoryName")]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val barcode: String,
    val categoryName: String,
    val brand: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val wholesalePrice: Double,
    val quantity: Double,
    val minStock: Double,
    val unit: String,
    val imageUri: String? = null,
    val expiryDate: Long? = null,
    val warrantyMonths: Int = 0,
    val description: String = "",
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "customers", indices = [Index("phone"), Index("name")])
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val photoUri: String? = null,
    val previousBalance: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalPayments: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val nextDueDate: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "customer_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("date")]
)
data class CustomerTransactionEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val type: String, // OPENING_BALANCE, SALE_CREDIT, PAYMENT, RETURN_REFUND
    val referenceId: String,
    val amount: Double,
    val balanceAfter: Double,
    val note: String,
    val date: Long,
)

@Entity(tableName = "payments", indices = [Index("partyId"), Index("date")])
data class PaymentEntity(
    @PrimaryKey val id: String,
    val partyType: String, // CUSTOMER, SUPPLIER
    val partyId: String,
    val partyName: String,
    val amount: Double,
    val paymentMethod: String,
    val accountId: String,
    val referenceNo: String,
    val note: String,
    val date: Long,
)

@Entity(tableName = "suppliers", indices = [Index("phone"), Index("name")])
data class SupplierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val totalPurchases: Double = 0.0,
    val totalPayments: Double = 0.0,
    val remainingDue: Double = 0.0,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "purchases", indices = [Index("supplierId"), Index("date")])
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val invoiceNo: String,
    val supplierId: String,
    val supplierName: String,
    val subtotal: Double,
    val discount: Double,
    val additionalExpenses: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingDue: Double,
    val paymentMethod: String,
    val accountId: String,
    val note: String,
    val date: Long,
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("purchaseId"), Index("productId")]
)
data class PurchaseItemEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitCost: Double,
    val totalCost: Double,
)

@Entity(tableName = "sales", indices = [Index("customerId"), Index("date")])
data class SaleEntity(
    @PrimaryKey val id: String,
    val invoiceNo: String,
    val customerId: String?,
    val customerName: String,
    val subtotal: Double,
    val discount: Double,
    val taxRate: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val paymentMethod: String, // CASH, DUE, PARTIAL, BANK, BKASH, NAGAD, ROCKET, MULTI
    val accountId: String,
    val note: String,
    val totalCostOfGoods: Double,
    val date: Long,
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId"), Index("productId")]
)
data class SaleItemEntity(
    @PrimaryKey val id: String,
    val saleId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val unitCost: Double,
    val totalPrice: Double,
)

@Entity(tableName = "returns", indices = [Index("originalSaleId"), Index("date")])
data class ReturnEntity(
    @PrimaryKey val id: String,
    val returnNo: String,
    val originalSaleId: String,
    val originalInvoiceNo: String,
    val productId: String,
    val productName: String,
    val customerId: String?,
    val customerName: String,
    val quantity: Double,
    val refundAmount: Double,
    val returnType: String, // RETURN, EXCHANGE
    val exchangeProductId: String? = null,
    val exchangeProductName: String? = null,
    val exchangeQuantity: Double = 0.0,
    val exchangeDifference: Double = 0.0,
    val reason: String,
    val date: Long,
)

@Entity(tableName = "expenses", indices = [Index("category"), Index("date")])
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val description: String,
    val amount: Double,
    val paymentMethod: String,
    val accountId: String,
    val receiptImageUri: String? = null,
    val date: Long,
)

@Entity(tableName = "cashbook", indices = [Index("date"), Index("type")])
data class CashbookEntity(
    @PrimaryKey val id: String,
    val date: Long,
    val type: String, // CASH_IN, CASH_OUT
    val category: String, // OPENING, SALE, COLLECTION, PURCHASE, SUPPLIER_PAYMENT, EXPENSE, RETURN_REFUND, BANK_DEPOSIT, BANK_WITHDRAWAL, SALARY
    val amount: Double,
    val description: String,
    val referenceId: String,
    val accountId: String,
)

@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accountType: String, // CASH, BANK, BKASH, NAGAD, ROCKET, OTHER
    val accountNumber: String,
    val balance: Double,
    val createdAt: Long,
)

@Entity(tableName = "bank_transactions", indices = [Index("accountId"), Index("date")])
data class BankTransactionEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val accountName: String,
    val type: String, // DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT, SALE_IN, EXPENSE_OUT, COLLECTION_IN, PAYMENT_OUT
    val amount: Double,
    val targetAccountId: String? = null,
    val note: String,
    val date: Long,
)

@Entity(tableName = "stock_movements", indices = [Index("productId"), Index("date")])
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val movementType: String, // PURCHASE, SALE, RETURN, EXCHANGE_OUT, ADJUSTMENT_IN, ADJUSTMENT_OUT, DAMAGED
    val quantityChange: Double,
    val stockAfter: Double,
    val reason: String,
    val referenceId: String,
    val date: Long,
)

@Entity(tableName = "notifications", indices = [Index("createdAt"), Index("isRead")])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val type: String, // DUE_REMINDER, OVERDUE, PAYMENT_RECEIVED, PARTIAL_PAYMENT, REMAINING_BALANCE, LOW_STOCK, OUT_OF_STOCK, EXPIRED, WARRANTY_EXPIRING, DAILY_CLOSING, BACKUP_REMINDER
    val referenceId: String,
    val isRead: Boolean = false,
    val createdAt: Long,
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val role: String,
    val monthlySalary: Double,
    val joinedDate: Long,
    val isActive: Boolean = true,
)

@Entity(tableName = "employee_attendance", indices = [Index("employeeId"), Index("dateStr")])
data class EmployeeAttendanceEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val dateStr: String,
    val status: String, // PRESENT, ABSENT, HALF_DAY, LEAVE
)

@Entity(tableName = "salary_payments", indices = [Index("employeeId"), Index("date")])
data class SalaryPaymentEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val monthYear: String,
    val amountPaid: Double,
    val salaryDueAfter: Double,
    val paymentMethod: String,
    val accountId: String,
    val note: String,
    val date: Long,
)

@Entity(tableName = "warranties", indices = [Index("productId"), Index("expirationDate")])
data class WarrantyEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val customerId: String?,
    val customerName: String,
    val customerPhone: String,
    val saleId: String,
    val invoiceNo: String,
    val purchaseDate: Long,
    val expirationDate: Long,
    val warrantyMonths: Int,
    val status: String, // ACTIVE, CLAIMED, EXPIRED
    val claimNotes: String = "",
    val claimDate: Long? = null,
)

@Entity(tableName = "backups")
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val filePath: String,
    val location: String, // LOCAL, CLOUD
    val recordCount: Int,
    val checksum: String,
    val createdAt: Long,
)
