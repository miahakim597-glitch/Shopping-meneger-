package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users LIMIT 1")
    fun observeOwner(): Flow<UserEntity?>

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun getOwnerOnce(): UserEntity?

    @Upsert
    suspend fun upsertOwner(user: UserEntity)

    @Query("SELECT * FROM login_sessions ORDER BY timestamp DESC LIMIT 30")
    fun observeSessions(): Flow<List<LoginSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: LoginSessionEntity)

    @Query("UPDATE login_sessions SET active = 0")
    suspend fun deactivateAllSessions()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode OR code = :barcode LIMIT 1")
    suspend fun findByBarcodeOrCode(barcode: String): ProductEntity?

    @Upsert
    suspend fun upsertProduct(product: ProductEntity)

    @Upsert
    suspend fun insertProducts(products: List<ProductEntity>)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET quantity = quantity + :delta, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun adjustStock(productId: String, delta: Double, updatedAt: Long)

    @Query("SELECT * FROM stock_movements ORDER BY date DESC LIMIT 200")
    fun observeStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements")
    suspend fun getStockMovementsOnce(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovements(movements: List<StockMovementEntity>)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY updatedAt DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    fun observeCustomerById(id: String): Flow<CustomerEntity?>

    @Upsert
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Upsert
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Query("SELECT * FROM customer_transactions WHERE customerId = :customerId ORDER BY date DESC")
    fun observeCustomerTransactions(customerId: String): Flow<List<CustomerTransactionEntity>>

    @Query("SELECT * FROM customer_transactions ORDER BY date DESC")
    fun observeAllCustomerTransactions(): Flow<List<CustomerTransactionEntity>>

    @Query("SELECT * FROM customer_transactions")
    suspend fun getCustomerTransactionsOnce(): List<CustomerTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomerTransaction(tx: CustomerTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomerTransactions(txs: List<CustomerTransactionEntity>)

    @Query("SELECT * FROM payments ORDER BY date DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY updatedAt DESC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers")
    suspend fun getSuppliersOnce(): List<SupplierEntity>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: String): SupplierEntity?

    @Upsert
    suspend fun upsertSupplier(supplier: SupplierEntity)

    @Upsert
    suspend fun insertSuppliers(suppliers: List<SupplierEntity>)

    @Query("SELECT * FROM purchases ORDER BY date DESC")
    fun observePurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases")
    suspend fun getPurchasesOnce(): List<PurchaseEntity>

    @Upsert
    suspend fun insertPurchase(purchase: PurchaseEntity)

    @Upsert
    suspend fun insertPurchases(purchases: List<PurchaseEntity>)

    @Query("SELECT * FROM purchase_items WHERE purchaseId = :purchaseId")
    suspend fun getPurchaseItems(purchaseId: String): List<PurchaseItemEntity>

    @Query("SELECT * FROM purchase_items")
    suspend fun getAllPurchaseItemsOnce(): List<PurchaseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseItems(items: List<PurchaseItemEntity>)
}

@Dao
interface SalesDao {
    @Query("SELECT * FROM sales ORDER BY date DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales")
    suspend fun getSalesOnce(): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
    suspend fun getSaleById(saleId: String): SaleEntity?

    @Upsert
    suspend fun insertSale(sale: SaleEntity)

    @Upsert
    suspend fun insertSales(sales: List<SaleEntity>)

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItems(saleId: String): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items ORDER BY id DESC")
    fun observeAllSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllSaleItemsOnce(): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("SELECT * FROM returns ORDER BY date DESC")
    fun observeReturns(): Flow<List<ReturnEntity>>

    @Query("SELECT * FROM returns")
    suspend fun getReturnsOnce(): List<ReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(ret: ReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturns(returns: List<ReturnEntity>)
}

@Dao
interface AccountingDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("SELECT * FROM cashbook ORDER BY date DESC")
    fun observeCashbook(): Flow<List<CashbookEntity>>

    @Query("SELECT * FROM cashbook")
    suspend fun getCashbookOnce(): List<CashbookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashbookEntry(entry: CashbookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashbookEntries(entries: List<CashbookEntity>)

    @Query("SELECT * FROM bank_accounts ORDER BY createdAt ASC")
    fun observeBankAccounts(): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts")
    suspend fun getBankAccountsOnce(): List<BankAccountEntity>

    @Query("SELECT * FROM bank_accounts WHERE id = :id LIMIT 1")
    suspend fun getBankAccountById(id: String): BankAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBankAccount(account: BankAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccounts(accounts: List<BankAccountEntity>)

    @Query("UPDATE bank_accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun adjustAccountBalance(accountId: String, delta: Double)

    @Query("SELECT * FROM bank_transactions ORDER BY date DESC LIMIT 200")
    fun observeBankTransactions(): Flow<List<BankTransactionEntity>>

    @Query("SELECT * FROM bank_transactions")
    suspend fun getBankTransactionsOnce(): List<BankTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankTransaction(tx: BankTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankTransactions(txs: List<BankTransactionEntity>)
}

@Dao
interface OperationsDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 200")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT * FROM notifications WHERE type = :type AND referenceId = :refId AND createdAt >= :since LIMIT 1")
    suspend fun findRecentNotification(type: String, refId: String, since: Long): NotificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("SELECT * FROM employees ORDER BY name ASC")
    fun observeEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees")
    suspend fun getEmployeesOnce(): List<EmployeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployee(employee: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployees(employees: List<EmployeeEntity>)

    @Query("SELECT * FROM employee_attendance ORDER BY dateStr DESC")
    fun observeAttendance(): Flow<List<EmployeeAttendanceEntity>>

    @Query("SELECT * FROM employee_attendance")
    suspend fun getAttendanceOnce(): List<EmployeeAttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(attendance: EmployeeAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendances(attendances: List<EmployeeAttendanceEntity>)

    @Query("SELECT * FROM salary_payments ORDER BY date DESC")
    fun observeSalaryPayments(): Flow<List<SalaryPaymentEntity>>

    @Query("SELECT * FROM salary_payments")
    suspend fun getSalaryPaymentsOnce(): List<SalaryPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryPayment(payment: SalaryPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryPayments(payments: List<SalaryPaymentEntity>)

    @Query("SELECT * FROM warranties ORDER BY expirationDate ASC")
    fun observeWarranties(): Flow<List<WarrantyEntity>>

    @Query("SELECT * FROM warranties")
    suspend fun getWarrantiesOnce(): List<WarrantyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWarranty(warranty: WarrantyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarranties(warranties: List<WarrantyEntity>)

    @Query("SELECT * FROM backups ORDER BY createdAt DESC")
    fun observeBackups(): Flow<List<BackupRecordEntity>>

    @Query("SELECT * FROM backups ORDER BY createdAt DESC")
    suspend fun getBackupsOnce(): List<BackupRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupRecord(record: BackupRecordEntity)
}
