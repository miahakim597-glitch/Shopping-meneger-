package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.Constants
import com.example.core.Formatters
import com.example.core.SecurityUtils
import com.example.data.local.BackupRecordEntity
import com.example.data.local.BankAccountEntity
import com.example.data.local.BankTransactionEntity
import com.example.data.local.CashbookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerTransactionEntity
import com.example.data.local.EmployeeAttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.ReturnEntity
import com.example.data.local.SalaryPaymentEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.WarrantyEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.CloudBackupDoc
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.AuthLocalRepository
import com.example.data.repository.BackupAndAnalyticsRepository
import com.example.data.repository.BusinessAnalytics
import com.example.data.repository.PosCartItem
import com.example.data.repository.ProfitLossSummary
import com.example.data.repository.PurchaseLineInput
import com.example.data.repository.ShopRepository
import com.example.utils.NotificationHelper
import com.example.utils.ParsedVoiceTransaction
import com.example.utils.SoundEffectHelper
import com.example.utils.VoiceTransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardMetrics(
    val todaySales: Double = 0.0,
    val todayPurchases: Double = 0.0,
    val todayProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalCustomerDue: Double = 0.0,
    val totalSupplierDue: Double = 0.0,
    val cashBalance: Double = 0.0,
    val totalProducts: Int = 0,
    val lowStockCount: Int = 0,
    val todayCollected: Double = 0.0,
    val dailySalesPoints: List<Pair<String, Double>> = emptyList(),
    val monthlySalesPoints: List<Pair<String, Double>> = emptyList(),
    val profitPoints: List<Pair<String, Double>> = emptyList(),
)

class ShopViewModel(
    private val shopRepo: ShopRepository,
    private val backupRepo: BackupAndAnalyticsRepository,
    private val authRepo: AuthLocalRepository,
    private val settings: SettingsDataStore,
    private val cloudSyncRepo: CloudSyncRepository,
    private val appContext: Context,
) : ViewModel() {

    init {
        viewModelScope.launch {
            shopRepo.ensureBuiltInCashAccount()
            shopRepo.refreshAlerts()
            if (settings.preferences.first().autoLocalBackup) {
                backupRepo.maybeRunAutoLocalBackup(appContext)
            }
        }
    }

    val preferences: StateFlow<AppPreferences> = settings.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val categories: StateFlow<List<CategoryEntity>> = shopRepo.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val products: StateFlow<List<ProductEntity>> = shopRepo.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stockMovements: StateFlow<List<StockMovementEntity>> = shopRepo.stockMovementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = shopRepo.customersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = shopRepo.paymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val suppliers: StateFlow<List<SupplierEntity>> = shopRepo.suppliersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val purchases: StateFlow<List<PurchaseEntity>> = shopRepo.purchasesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sales: StateFlow<List<SaleEntity>> = shopRepo.salesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val saleItems: StateFlow<List<SaleItemEntity>> = shopRepo.saleItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val returns: StateFlow<List<ReturnEntity>> = shopRepo.returnsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = shopRepo.expensesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cashbook: StateFlow<List<CashbookEntity>> = shopRepo.cashbookFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bankAccounts: StateFlow<List<BankAccountEntity>> = shopRepo.bankAccountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bankTransactions: StateFlow<List<BankTransactionEntity>> = shopRepo.bankTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = shopRepo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unreadCount: StateFlow<Int> = shopRepo.unreadNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val employees: StateFlow<List<EmployeeEntity>> = shopRepo.employeesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val attendances: StateFlow<List<EmployeeAttendanceEntity>> = shopRepo.attendanceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val salaryPayments: StateFlow<List<SalaryPaymentEntity>> = shopRepo.salaryPaymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val warranties: StateFlow<List<WarrantyEntity>> = shopRepo.warrantiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localBackups: StateFlow<List<BackupRecordEntity>> = backupRepo.backupsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Cloud backups observed ONLY when signed in as the designated Super Admin UID
    private val firebaseUserFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { a -> trySend(a.currentUser) }
        Firebase.auth.addAuthStateListener(listener)
        awaitClose { Firebase.auth.removeAuthStateListener(listener) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val cloudBackupsState: StateFlow<UiState<List<CloudBackupDoc>>> =
        firebaseUserFlow.flatMapLatest { user ->
            if (user?.uid == Constants.SUPER_ADMIN_UID) {
                cloudSyncRepo.observeCloudBackups()
                    .map<List<CloudBackupDoc>, UiState<List<CloudBackupDoc>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        emit(UiState.Error(root.message ?: "Cloud sync unavailable offline"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // POS Cart State
    private val _cart = MutableStateFlow<List<PosCartItem>>(emptyList())
    val cart = _cart.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage = _toastMessage.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // Combined Dashboard Metrics
    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        combine(sales, purchases, expenses, returns) { s, p, e, r -> Quad4(s, p, e, r) },
        combine(products, customers, suppliers, cashbook, bankAccounts) { pr, cu, su, cb, ba ->
            Quint5(pr, cu, su, cb, ba)
        },
        payments,
    ) { q, k, pays ->
        val todayStart = Formatters.startOfTodayMillis()
        val todaySalesList = q.a.filter { it.date >= todayStart }
        val todaySalesTotal = todaySalesList.sumOf { it.totalAmount }
        val todayPurchasesTotal = q.b.filter { it.date >= todayStart }.sumOf { it.totalAmount }
        val todayExpensesTotal = q.c.filter { it.date >= todayStart }.sumOf { it.amount }
        val todayPl = backupRepo.computeProfitLoss(q.a, q.d, q.c, todayStart)
        val totalExpensesAll = q.c.sumOf { it.amount }
        val custDue = k.b.sumOf { it.remainingBalance }
        val suppDue = k.c.sumOf { it.remainingDue }
        val cashBal = k.e.firstOrNull { it.accountType == "CASH" }?.balance
            ?: k.e.sumOf { it.balance }
        val lowStock = k.a.count { it.quantity <= it.minStock }
        val todayCollected = todaySalesList.sumOf { it.paidAmount } +
            pays.filter { it.partyType == "CUSTOMER" && it.date >= todayStart }.sumOf { it.amount }

        // Last 7 days sales
        val now = System.currentTimeMillis()
        val dailyPts = (6 downTo 0).map { daysAgo ->
            val dayStart = Formatters.startOfTodayMillis(now - daysAgo * 86_400_000L)
            val dayEnd = dayStart + 86_399_999L
            val label = Formatters.dayKey(dayStart).takeLast(5)
            val amt = q.a.filter { it.date in dayStart..dayEnd }.sumOf { it.totalAmount }
            label to amt
        }

        // Monthly sales (last 6 months)
        val monthlyPts = q.a.groupBy { Formatters.monthKey(it.date) }
            .toSortedMap()
            .map { (m, list) -> m.takeLast(5) to list.sumOf { it.totalAmount } }
            .takeLast(6)

        // Daily profit (last 7 days)
        val profitPts = (6 downTo 0).map { daysAgo ->
            val dayStart = Formatters.startOfTodayMillis(now - daysAgo * 86_400_000L)
            val dayEnd = dayStart + 86_399_999L
            val label = Formatters.dayKey(dayStart).takeLast(5)
            val pl = backupRepo.computeProfitLoss(q.a, q.d, q.c, dayStart, dayEnd)
            label to pl.netProfit
        }

        DashboardMetrics(
            todaySales = todaySalesTotal,
            todayPurchases = todayPurchasesTotal,
            todayProfit = todayPl.netProfit,
            totalExpenses = totalExpensesAll,
            totalCustomerDue = custDue,
            totalSupplierDue = suppDue,
            cashBalance = cashBal,
            totalProducts = k.a.size,
            lowStockCount = lowStock,
            todayCollected = todayCollected,
            dailySalesPoints = dailyPts,
            monthlySalesPoints = monthlyPts,
            profitPoints = profitPts,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    val analytics: StateFlow<BusinessAnalytics> = combine(
        products, saleItems, sales, customers, expenses
    ) { pr, si, sa, cu, ex ->
        backupRepo.computeAnalytics(pr, si, sa, cu, ex)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        BusinessAnalytics(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    )

    fun computeProfitLoss(startMillis: Long, endMillis: Long = Long.MAX_VALUE): ProfitLossSummary {
        return backupRepo.computeProfitLoss(sales.value, returns.value, expenses.value, startMillis, endMillis)
    }

    // --- Cart Actions ---
    fun addToCart(product: ProductEntity, useWholesale: Boolean = false) {
        if (product.quantity <= 0.0) {
            _toastMessage.value = "${product.name}: Out of stock!"
            return
        }
        val price = if (useWholesale && product.wholesalePrice > 0.0) product.wholesalePrice else product.sellingPrice
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            if (existing.quantity + 1.0 <= product.quantity) {
                current[idx] = existing.copy(quantity = existing.quantity + 1.0)
            } else {
                _toastMessage.value = "Max stock reached (${Formatters.number(product.quantity)})"
            }
        } else {
            current.add(PosCartItem(product, 1.0, price))
        }
        _cart.value = current
    }

    fun updateCartItemQty(productId: String, newQty: Double) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            val item = current[idx]
            if (newQty <= 0.0) {
                current.removeAt(idx)
            } else if (newQty <= item.product.quantity) {
                current[idx] = item.copy(quantity = newQty)
            } else {
                _toastMessage.value = "Only ${Formatters.number(item.product.quantity)} in stock"
            }
            _cart.value = current
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun addProductByBarcode(code: String, onNotFound: () -> Unit = {}) {
        viewModelScope.launch {
            val found = shopRepo.findProductByBarcode(code)
            if (found != null) {
                addToCart(found)
            } else {
                onNotFound()
                _toastMessage.value = "Barcode not found: $code"
            }
        }
    }

    fun completePosSale(
        customer: CustomerEntity?,
        discount: Double,
        taxRate: Double,
        paidAmount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
        onComplete: (SaleEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val res = shopRepo.completeSale(
                cart = _cart.value,
                customer = customer,
                discount = discount,
                taxRate = taxRate,
                paidAmount = paidAmount,
                paymentMethod = paymentMethod,
                accountId = accountId,
                note = note,
            )
            res.onSuccess { sale ->
                _cart.value = emptyList()
                maybeNotifySound("Sale Completed", "${sale.invoiceNo}: ${Formatters.currency(sale.totalAmount)}")
                onComplete(sale)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Sale failed"
            }
        }
    }

    suspend fun getSaleItems(saleId: String): List<SaleItemEntity> = shopRepo.getSaleItems(saleId)

    // --- Products & Stock ---
    fun saveProduct(product: ProductEntity, isNew: Boolean) {
        viewModelScope.launch {
            shopRepo.saveProduct(product, isNew)
            _toastMessage.value = "Product saved"
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            shopRepo.deleteProduct(product)
            _toastMessage.value = "Product deleted"
        }
    }

    fun adjustStock(product: ProductEntity, delta: Double, type: String, reason: String) {
        viewModelScope.launch {
            shopRepo.adjustProductStock(product, delta, type, reason)
            _toastMessage.value = "Stock updated"
        }
    }

    // --- Customers & Dues ---
    fun observeCustomer(id: String): Flow<CustomerEntity?> = shopRepo.observeCustomer(id)
    fun observeCustomerLedger(id: String): Flow<List<CustomerTransactionEntity>> = shopRepo.observeCustomerLedger(id)

    fun saveCustomer(customer: CustomerEntity, isNew: Boolean) {
        viewModelScope.launch {
            shopRepo.saveCustomer(customer, isNew)
            _toastMessage.value = "Customer saved"
        }
    }

    fun collectCustomerDue(
        customerId: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ) {
        viewModelScope.launch {
            val res = shopRepo.collectCustomerDue(customerId, amount, paymentMethod, accountId, note)
            res.onSuccess {
                maybeNotifySound("Payment Received", Formatters.currency(amount))
                _toastMessage.value = "Payment collected"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to collect payment"
            }
        }
    }

    // --- Suppliers & Purchases ---
    fun saveSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            shopRepo.saveSupplier(supplier)
            _toastMessage.value = "Supplier saved"
        }
    }

    fun completePurchase(
        supplier: SupplierEntity,
        lines: List<PurchaseLineInput>,
        discount: Double,
        additionalExpenses: Double,
        paidAmount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
        onComplete: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = shopRepo.completePurchase(
                supplier, lines, discount, additionalExpenses, paidAmount, paymentMethod, accountId, note
            )
            res.onSuccess {
                _toastMessage.value = "Purchase ${it.invoiceNo} saved & stock updated"
                onComplete()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Purchase failed"
            }
        }
    }

    fun paySupplierDue(
        supplierId: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ) {
        viewModelScope.launch {
            val res = shopRepo.paySupplierDue(supplierId, amount, paymentMethod, accountId, note)
            res.onSuccess { _toastMessage.value = "Supplier payment recorded" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Payment failed" }
        }
    }

    // --- Returns & Exchanges ---
    fun processReturnOrExchange(
        sale: SaleEntity,
        item: SaleItemEntity,
        returnQty: Double,
        isExchange: Boolean,
        exchangeProduct: ProductEntity?,
        exchangeQty: Double,
        reason: String,
        accountId: String,
        onComplete: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = shopRepo.processReturnOrExchange(
                sale, item, returnQty, isExchange, exchangeProduct, exchangeQty, reason, accountId
            )
            res.onSuccess {
                _toastMessage.value = "${it.returnNo} processed"
                onComplete()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Return failed"
            }
        }
    }

    // --- Expenses, Cashbook, Banks ---
    fun addExpense(
        category: String,
        description: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        receiptUri: String?,
    ) {
        viewModelScope.launch {
            val res = shopRepo.addExpense(category, description, amount, paymentMethod, accountId, receiptUri)
            res.onSuccess { _toastMessage.value = "Expense recorded" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Error" }
        }
    }

    fun addBankAccount(name: String, type: String, number: String, initialBalance: Double) {
        viewModelScope.launch {
            shopRepo.addBankAccount(name, type, number, initialBalance)
            _toastMessage.value = "Account added"
        }
    }

    fun recordBankDepositOrWithdraw(account: BankAccountEntity, amount: Double, isDeposit: Boolean, note: String) {
        viewModelScope.launch {
            val res = shopRepo.recordBankDepositOrWithdrawal(account, amount, isDeposit, note)
            res.onSuccess { _toastMessage.value = "Transaction saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Error" }
        }
    }

    fun transferFunds(from: BankAccountEntity, to: BankAccountEntity, amount: Double, note: String) {
        viewModelScope.launch {
            val res = shopRepo.transferBetweenAccounts(from, to, amount, note)
            res.onSuccess { _toastMessage.value = "Transfer completed" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Transfer failed" }
        }
    }

    // --- Employees & Warranties ---
    fun saveEmployee(employee: EmployeeEntity) {
        viewModelScope.launch {
            shopRepo.saveEmployee(employee)
            _toastMessage.value = "Employee saved"
        }
    }

    fun markAttendance(employeeId: String, dateStr: String, status: String) {
        viewModelScope.launch { shopRepo.markAttendance(employeeId, dateStr, status) }
    }

    fun paySalary(
        employee: EmployeeEntity,
        monthYear: String,
        amount: Double,
        method: String,
        accountId: String,
        note: String,
    ) {
        viewModelScope.launch {
            val res = shopRepo.payEmployeeSalary(employee, monthYear, amount, method, accountId, note)
            res.onSuccess { _toastMessage.value = "Salary paid" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Error" }
        }
    }

    fun claimWarranty(warranty: WarrantyEntity, notes: String) {
        viewModelScope.launch {
            shopRepo.recordWarrantyClaim(warranty, notes)
            _toastMessage.value = "Warranty claim recorded"
        }
    }

    // --- Voice Accounting Confirmation ---
    fun saveVoiceTransaction(parsed: ParsedVoiceTransaction) {
        viewModelScope.launch {
            val cashAccountId = bankAccounts.value.firstOrNull { it.accountType == "CASH" }?.id ?: "acc_cash"
            when (parsed.type) {
                VoiceTransactionType.SALE -> {
                    // Record quick cash sale if amount > 0
                    val now = System.currentTimeMillis()
                    val matchedProduct = products.value.firstOrNull {
                        parsed.partyOrItemName.isNotBlank() &&
                            it.name.contains(parsed.partyOrItemName, ignoreCase = true)
                    }
                    if (matchedProduct != null) {
                        val qty = parsed.quantity.coerceAtLeast(1.0).coerceAtMost(matchedProduct.quantity.coerceAtLeast(1.0))
                        val price = if (parsed.amount > 0.0) parsed.amount / qty else matchedProduct.sellingPrice
                        shopRepo.completeSale(
                            cart = listOf(PosCartItem(matchedProduct, qty, price)),
                            customer = null,
                            discount = 0.0,
                            taxRate = 0.0,
                            paidAmount = qty * price,
                            paymentMethod = "CASH",
                            accountId = cashAccountId,
                            note = "Voice Entry: ${parsed.rawText}",
                        )
                    } else if (parsed.amount > 0.0) {
                        // Direct cashbook + bank sale entry if no product matched
                        val acc = bankAccounts.value.firstOrNull { it.id == cashAccountId }
                        if (acc != null) {
                            shopRepo.recordBankDepositOrWithdrawal(acc, parsed.amount, true, "Voice Sale: ${parsed.rawText}")
                        }
                    }
                    _toastMessage.value = "Voice sale saved (${Formatters.currency(parsed.amount)})"
                }

                VoiceTransactionType.COLLECTION -> {
                    val matchedCustomer = customers.value.firstOrNull {
                        parsed.partyOrItemName.isNotBlank() &&
                            it.name.contains(parsed.partyOrItemName, ignoreCase = true)
                    }
                    if (matchedCustomer != null && parsed.amount > 0.0) {
                        shopRepo.collectCustomerDue(
                            customerId = matchedCustomer.id,
                            amount = parsed.amount,
                            paymentMethod = "CASH",
                            accountId = cashAccountId,
                            note = "Voice: ${parsed.rawText}",
                        )
                        _toastMessage.value = "Collected ${Formatters.currency(parsed.amount)} from ${matchedCustomer.name}"
                    } else {
                        _toastMessage.value = "Customer '${parsed.partyOrItemName}' not found; create customer first."
                    }
                }

                VoiceTransactionType.PURCHASE -> {
                    val matchedProduct = products.value.firstOrNull {
                        parsed.partyOrItemName.isNotBlank() &&
                            it.name.contains(parsed.partyOrItemName, ignoreCase = true)
                    }
                    if (matchedProduct != null) {
                        shopRepo.adjustProductStock(
                            product = matchedProduct,
                            delta = parsed.quantity,
                            movementType = "PURCHASE",
                            reason = "Voice Purchase: ${parsed.rawText}",
                        )
                        _toastMessage.value = "Added ${Formatters.number(parsed.quantity)} to ${matchedProduct.name}"
                    } else if (parsed.amount > 0.0) {
                        shopRepo.addExpense("Purchase", parsed.rawText, parsed.amount, "CASH", cashAccountId, null)
                        _toastMessage.value = "Recorded purchase expense"
                    }
                }

                VoiceTransactionType.EXPENSE -> {
                    if (parsed.amount > 0.0) {
                        shopRepo.addExpense(
                            category = "Voice Expense",
                            description = parsed.rawText,
                            amount = parsed.amount,
                            paymentMethod = "CASH",
                            accountId = cashAccountId,
                            receiptUri = null,
                        )
                        _toastMessage.value = "Expense saved (${Formatters.currency(parsed.amount)})"
                    }
                }
            }
        }
    }

    // --- Notifications ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch { shopRepo.markNotificationRead(id) }
    }

    fun markAllRead() {
        viewModelScope.launch { shopRepo.markAllNotificationsRead() }
    }

    fun refreshAlerts() {
        viewModelScope.launch { shopRepo.refreshAlerts(preferences.value.reminderDays) }
    }

    private fun maybeNotifySound(title: String, message: String) {
        val prefs = preferences.value
        val postedToTray = NotificationHelper.showOfflineAlert(appContext, title, message, prefs.notificationSound)
        if (prefs.notificationSound) {
            if (postedToTray) {
                // Crisp subtle in-app chime only if OS tray notification was posted quietly or for clear POS confirmation
                SoundEffectHelper.playSuccessChime(appContext, enabled = true)
            } else {
                // Fallback when POST_NOTIFICATIONS permission isn't granted yet
                SoundEffectHelper.playAlertTone(appContext, enabled = true)
            }
        }
    }

    fun testAppSound() {
        SoundEffectHelper.playAlertTone(appContext, enabled = true, forcePreview = true)
    }

    // --- Backup & Cloud Sync ---
    fun createLocalBackup(onExported: (String, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = backupRepo.exportLocalBackup(appContext, isAuto = false)
            res.onSuccess { (rec, json) ->
                _toastMessage.value = "Backup saved: ${rec.fileName} (${rec.recordCount} records)"
                onExported(rec.filePath, json)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Backup failed"
            }
        }
    }

    fun verifyBackupChecksum(jsonString: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            onResult(backupRepo.verifyBackupJson(jsonString))
        }
    }

    fun verifyAndRestoreBackup(jsonString: String, onVerified: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val res = backupRepo.restoreFromBackupJson(jsonString)
            res.onSuccess { count ->
                _toastMessage.value = "Restored $count records successfully!"
                onVerified(count)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Restore failed"
            }
        }
    }

    fun uploadCloudBackup() {
        viewModelScope.launch {
            val uid = Firebase.auth.currentUser?.uid
            if (uid != Constants.SUPER_ADMIN_UID) {
                _toastMessage.value = "Cloud backup is not available for this account."
                return@launch
            }
            val (count, checksum, pair) = backupRepo.buildCloudBackupPayload()
            val id = "bkp_${System.currentTimeMillis()}"
            val fileName = "hakim_cloud_${Formatters.dayKey(System.currentTimeMillis())}.json"
            val res = cloudSyncRepo.uploadCloudBackup(
                backupId = id,
                fileName = fileName,
                recordCount = count,
                checksum = checksum,
                summary = pair.first,
                snapshot = pair.second,
            )
            res.onSuccess {
                _toastMessage.value = "Cloud backup synced ($count records)"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Cloud backup failed"
            }
        }
    }

    fun restoreCloudBackup(doc: CloudBackupDoc) {
        viewModelScope.launch {
            if (doc.snapshot.isEmpty()) {
                _toastMessage.value = "Cloud backup snapshot is empty."
                return@launch
            }
            backupRepo.restoreFromCloudSnapshot(doc.snapshot)
                .onSuccess { count ->
                    _toastMessage.value = "Restored $count records from cloud backup!"
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Cloud restore failed"
                }
        }
    }

    fun deleteCloudBackup(backupId: String) {
        viewModelScope.launch {
            cloudSyncRepo.deleteCloudBackup(backupId)
                .onSuccess { _toastMessage.value = "Cloud backup deleted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Settings ---
    fun setLanguage(lang: String) {
        viewModelScope.launch { settings.setLanguage(lang) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settings.setDarkTheme(enabled) }
    }

    fun setTaxRate(rate: Double) {
        viewModelScope.launch { settings.setDefaultTaxRate(rate) }
    }

    fun setInvoiceFooter(footer: String) {
        viewModelScope.launch { settings.setInvoiceFooter(footer) }
    }

    fun setNotificationSound(enabled: Boolean) {
        viewModelScope.launch { settings.setNotificationSound(enabled) }
    }

    fun setReminderDays(days: Int) {
        viewModelScope.launch { settings.setReminderDays(days) }
    }

    fun setAutoLockMinutes(minutes: Int) {
        viewModelScope.launch { settings.setAutoLockMinutes(minutes) }
    }

    fun setAutoLocalBackup(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoLocalBackup(enabled) }
    }

    fun setOpeningCash(amount: Double) {
        viewModelScope.launch { settings.setOpeningCash(amount) }
    }

    fun changePassword(current: String, next: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            authRepo.changePassword(current, next)
                .onSuccess { onDone(true, "Password updated") }
                .onFailure { onDone(false, it.localizedMessage ?: "Failed") }
        }
    }

    fun changePin(current: String, next: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            authRepo.changePin(current, next)
                .onSuccess { onDone(true, "PIN updated") }
                .onFailure { onDone(false, it.localizedMessage ?: "Failed") }
        }
    }

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch { authRepo.updateBiometricEnabled(enabled) }
    }

    fun setShopPhotoUri(uri: String) {
        viewModelScope.launch { settings.setShopPhotoUri(uri) }
    }

    fun updateOwnerProfile(name: String, email: String, phone: String) {
        viewModelScope.launch {
            authRepo.updateOwnerContact(name, email, phone)
            _toastMessage.value = "Owner profile updated"
        }
    }
}

private data class Quad4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Quint5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
