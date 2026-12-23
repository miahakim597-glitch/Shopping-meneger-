package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.Formatters
import com.example.core.SecurityUtils
import com.example.data.local.BankAccountEntity
import com.example.data.local.BankTransactionEntity
import com.example.data.local.CashbookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerTransactionEntity
import com.example.data.local.EmployeeAttendanceEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.HakimDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.PurchaseItemEntity
import com.example.data.local.ReturnEntity
import com.example.data.local.SalaryPaymentEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.WarrantyEntity
import kotlinx.coroutines.flow.Flow

data class PosCartItem(
    val product: ProductEntity,
    val quantity: Double,
    val unitPrice: Double,
)

data class PurchaseLineInput(
    val product: ProductEntity,
    val quantity: Double,
    val unitCost: Double,
)

class ShopRepository(private val db: HakimDatabase) {
    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val supplierDao = db.supplierDao()
    private val salesDao = db.salesDao()
    private val accountingDao = db.accountingDao()
    private val operationsDao = db.operationsDao()

    val categoriesFlow: Flow<List<CategoryEntity>> = productDao.observeCategories()
    val productsFlow: Flow<List<ProductEntity>> = productDao.observeProducts()
    val stockMovementsFlow: Flow<List<StockMovementEntity>> = productDao.observeStockMovements()
    val customersFlow: Flow<List<CustomerEntity>> = customerDao.observeCustomers()
    val allCustomerTxFlow: Flow<List<CustomerTransactionEntity>> = customerDao.observeAllCustomerTransactions()
    val paymentsFlow: Flow<List<PaymentEntity>> = customerDao.observePayments()
    val suppliersFlow: Flow<List<SupplierEntity>> = supplierDao.observeSuppliers()
    val purchasesFlow: Flow<List<PurchaseEntity>> = supplierDao.observePurchases()
    val salesFlow: Flow<List<SaleEntity>> = salesDao.observeSales()
    val saleItemsFlow: Flow<List<SaleItemEntity>> = salesDao.observeAllSaleItems()
    val returnsFlow: Flow<List<ReturnEntity>> = salesDao.observeReturns()
    val expensesFlow: Flow<List<ExpenseEntity>> = accountingDao.observeExpenses()
    val cashbookFlow: Flow<List<CashbookEntity>> = accountingDao.observeCashbook()
    val bankAccountsFlow: Flow<List<BankAccountEntity>> = accountingDao.observeBankAccounts()
    val bankTransactionsFlow: Flow<List<BankTransactionEntity>> = accountingDao.observeBankTransactions()
    val notificationsFlow: Flow<List<NotificationEntity>> = operationsDao.observeNotifications()
    val unreadNotificationsFlow: Flow<Int> = operationsDao.observeUnreadCount()
    val employeesFlow: Flow<List<EmployeeEntity>> = operationsDao.observeEmployees()
    val attendanceFlow: Flow<List<EmployeeAttendanceEntity>> = operationsDao.observeAttendance()
    val salaryPaymentsFlow: Flow<List<SalaryPaymentEntity>> = operationsDao.observeSalaryPayments()
    val warrantiesFlow: Flow<List<WarrantyEntity>> = operationsDao.observeWarranties()

    suspend fun ensureBuiltInCashAccount() {
        val accounts = accountingDao.getBankAccountsOnce()
        if (accounts.isEmpty()) {
            accountingDao.upsertBankAccount(
                BankAccountEntity(
                    id = "acc_cash",
                    name = "Cash Drawer / নগদ ক্যাশ",
                    accountType = "CASH",
                    accountNumber = "MAIN-CASH",
                    balance = 0.0,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    // --- Categories & Products ---
    suspend fun saveCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        productDao.insertCategory(
            CategoryEntity(
                id = SecurityUtils.newId("cat"),
                name = clean,
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun saveProduct(product: ProductEntity, isNew: Boolean) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val finalCategory = product.categoryName.trim().ifBlank { "General" }
            val existingCats = productDao.getCategoriesOnce()
            if (existingCats.none { it.name.equals(finalCategory, ignoreCase = true) }) {
                productDao.insertCategory(CategoryEntity(SecurityUtils.newId("cat"), finalCategory, now))
            }
            val finalProduct = product.copy(
                categoryName = finalCategory,
                updatedAt = now,
                createdAt = if (isNew) now else product.createdAt,
            )
            productDao.upsertProduct(finalProduct)
            if (isNew && finalProduct.quantity > 0.0) {
                productDao.insertStockMovement(
                    StockMovementEntity(
                        id = SecurityUtils.newId("stk"),
                        productId = finalProduct.id,
                        productName = finalProduct.name,
                        movementType = "ADJUSTMENT_IN",
                        quantityChange = finalProduct.quantity,
                        stockAfter = finalProduct.quantity,
                        reason = "Initial Stock",
                        referenceId = finalProduct.id,
                        date = now,
                    )
                )
            }
        }
        refreshAlerts()
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.deleteProduct(product)
    }

    suspend fun findProductByBarcode(code: String): ProductEntity? {
        return productDao.findByBarcodeOrCode(code.trim())
    }

    suspend fun adjustProductStock(
        product: ProductEntity,
        delta: Double,
        movementType: String,
        reason: String,
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val updatedQty = (product.quantity + delta).coerceAtLeast(0.0)
            productDao.upsertProduct(product.copy(quantity = updatedQty, updatedAt = now))
            productDao.insertStockMovement(
                StockMovementEntity(
                    id = SecurityUtils.newId("stk"),
                    productId = product.id,
                    productName = product.name,
                    movementType = movementType,
                    quantityChange = delta,
                    stockAfter = updatedQty,
                    reason = reason.ifBlank { movementType },
                    referenceId = product.id,
                    date = now,
                )
            )
        }
        refreshAlerts()
    }

    // --- Customers & Due Management ---
    fun observeCustomer(id: String): Flow<CustomerEntity?> = customerDao.observeCustomerById(id)
    fun observeCustomerLedger(customerId: String): Flow<List<CustomerTransactionEntity>> =
        customerDao.observeCustomerTransactions(customerId)

    suspend fun saveCustomer(customer: CustomerEntity, isNew: Boolean) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val finalCustomer = if (isNew) {
                customer.copy(
                    remainingBalance = customer.previousBalance,
                    createdAt = now,
                    updatedAt = now,
                )
            } else {
                customer.copy(updatedAt = now)
            }
            customerDao.upsertCustomer(finalCustomer)
            if (isNew && finalCustomer.previousBalance > 0.0) {
                customerDao.insertCustomerTransaction(
                    CustomerTransactionEntity(
                        id = SecurityUtils.newId("ctx"),
                        customerId = finalCustomer.id,
                        type = "OPENING_BALANCE",
                        referenceId = finalCustomer.id,
                        amount = finalCustomer.previousBalance,
                        balanceAfter = finalCustomer.remainingBalance,
                        note = "Previous balance",
                        date = now,
                    )
                )
            }
        }
        refreshAlerts()
    }

    suspend fun collectCustomerDue(
        customerId: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ): Result<Unit> {
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Amount must be greater than zero"))
        val now = System.currentTimeMillis()
        return try {
            db.withTransaction {
                val customer = customerDao.getCustomerById(customerId)
                    ?: error("Customer not found")
                val newPaid = customer.totalPayments + amount
                val newRemaining = (customer.remainingBalance - amount).coerceAtLeast(0.0)
                customerDao.upsertCustomer(
                    customer.copy(
                        totalPayments = newPaid,
                        remainingBalance = newRemaining,
                        updatedAt = now,
                    )
                )
                val paymentId = SecurityUtils.newId("pay")
                customerDao.insertPayment(
                    PaymentEntity(
                        id = paymentId,
                        partyType = "CUSTOMER",
                        partyId = customer.id,
                        partyName = customer.name,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        accountId = accountId,
                        referenceNo = paymentId.uppercase(),
                        note = note.ifBlank { "Due collection" },
                        date = now,
                    )
                )
                // NEVER delete old transactions; append new ledger record
                customerDao.insertCustomerTransaction(
                    CustomerTransactionEntity(
                        id = SecurityUtils.newId("ctx"),
                        customerId = customer.id,
                        type = "PAYMENT",
                        referenceId = paymentId,
                        amount = amount,
                        balanceAfter = newRemaining,
                        note = note.ifBlank { "Due collected ($paymentMethod)" },
                        date = now,
                    )
                )
                creditAccountAndCashbook(
                    accountId = accountId,
                    amount = amount,
                    cashbookCategory = "COLLECTION",
                    bankTxType = "COLLECTION_IN",
                    description = "Due collected from ${customer.name}",
                    referenceId = paymentId,
                    date = now,
                )
                val notifType = if (newRemaining > 0.0) "PARTIAL_PAYMENT" else "PAYMENT_RECEIVED"
                val msg = if (newRemaining > 0.0) {
                    "${customer.name}: ${Formatters.currency(amount)} received. Remaining due: ${Formatters.currency(newRemaining)}"
                } else {
                    "${customer.name}: Full payment ${Formatters.currency(amount)} received."
                }
                operationsDao.insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.newId("ntf"),
                        title = if (newRemaining > 0.0) "Partial Payment Received" else "Payment Received",
                        message = msg,
                        type = notifType,
                        referenceId = customer.id,
                        isRead = false,
                        createdAt = now,
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Suppliers & Purchases ---
    suspend fun saveSupplier(supplier: SupplierEntity) {
        supplierDao.upsertSupplier(supplier.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun getPurchaseItems(purchaseId: String): List<PurchaseItemEntity> =
        supplierDao.getPurchaseItems(purchaseId)

    suspend fun completePurchase(
        supplier: SupplierEntity,
        lines: List<PurchaseLineInput>,
        discount: Double,
        additionalExpenses: Double,
        paidAmount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ): Result<PurchaseEntity> {
        if (lines.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one product"))
        val now = System.currentTimeMillis()
        return try {
            val purchase = db.withTransaction {
                val subtotal = lines.sumOf { it.quantity * it.unitCost }
                val totalAmount = (subtotal - discount + additionalExpenses).coerceAtLeast(0.0)
                val actualPaid = paidAmount.coerceIn(0.0, totalAmount)
                val remainingDue = (totalAmount - actualPaid).coerceAtLeast(0.0)
                val purchaseId = SecurityUtils.newId("pur")
                val invoiceNo = "PUR-${(now / 1000L) % 1000000L}"

                val entity = PurchaseEntity(
                    id = purchaseId,
                    invoiceNo = invoiceNo,
                    supplierId = supplier.id,
                    supplierName = supplier.name,
                    subtotal = subtotal,
                    discount = discount,
                    additionalExpenses = additionalExpenses,
                    totalAmount = totalAmount,
                    paidAmount = actualPaid,
                    remainingDue = remainingDue,
                    paymentMethod = paymentMethod,
                    accountId = accountId,
                    note = note,
                    date = now,
                )
                supplierDao.insertPurchase(entity)

                val itemEntities = lines.map { line ->
                    PurchaseItemEntity(
                        id = SecurityUtils.newId("pit"),
                        purchaseId = purchaseId,
                        productId = line.product.id,
                        productName = line.product.name,
                        quantity = line.quantity,
                        unitCost = line.unitCost,
                        totalCost = line.quantity * line.unitCost,
                    )
                }
                supplierDao.insertPurchaseItems(itemEntities)

                // Automatically increase product stock & update purchase price
                lines.forEach { line ->
                    val fresh = productDao.getProductById(line.product.id) ?: line.product
                    val newQty = fresh.quantity + line.quantity
                    productDao.upsertProduct(
                        fresh.copy(
                            quantity = newQty,
                            purchasePrice = line.unitCost,
                            updatedAt = now,
                        )
                    )
                    productDao.insertStockMovement(
                        StockMovementEntity(
                            id = SecurityUtils.newId("stk"),
                            productId = fresh.id,
                            productName = fresh.name,
                            movementType = "PURCHASE",
                            quantityChange = line.quantity,
                            stockAfter = newQty,
                            reason = "Purchase $invoiceNo",
                            referenceId = purchaseId,
                            date = now,
                        )
                    )
                }

                // Update supplier ledger totals
                val freshSupplier = supplierDao.getSupplierById(supplier.id) ?: supplier
                supplierDao.upsertSupplier(
                    freshSupplier.copy(
                        totalPurchases = freshSupplier.totalPurchases + totalAmount,
                        totalPayments = freshSupplier.totalPayments + actualPaid,
                        remainingDue = freshSupplier.remainingDue + remainingDue,
                        updatedAt = now,
                    )
                )

                if (actualPaid > 0.0) {
                    debitAccountAndCashbook(
                        accountId = accountId,
                        amount = actualPaid,
                        cashbookCategory = "PURCHASE",
                        bankTxType = "PAYMENT_OUT",
                        description = "Purchase $invoiceNo (${supplier.name})",
                        referenceId = purchaseId,
                        date = now,
                    )
                }
                entity
            }
            refreshAlerts()
            Result.success(purchase)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun paySupplierDue(
        supplierId: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ): Result<Unit> {
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Invalid amount"))
        val now = System.currentTimeMillis()
        return try {
            db.withTransaction {
                val supplier = supplierDao.getSupplierById(supplierId) ?: error("Supplier not found")
                val newDue = (supplier.remainingDue - amount).coerceAtLeast(0.0)
                supplierDao.upsertSupplier(
                    supplier.copy(
                        totalPayments = supplier.totalPayments + amount,
                        remainingDue = newDue,
                        updatedAt = now,
                    )
                )
                val payId = SecurityUtils.newId("spay")
                customerDao.insertPayment(
                    PaymentEntity(
                        id = payId,
                        partyType = "SUPPLIER",
                        partyId = supplier.id,
                        partyName = supplier.name,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        accountId = accountId,
                        referenceNo = payId.uppercase(),
                        note = note.ifBlank { "Supplier due payment" },
                        date = now,
                    )
                )
                debitAccountAndCashbook(
                    accountId = accountId,
                    amount = amount,
                    cashbookCategory = "SUPPLIER_PAYMENT",
                    bankTxType = "PAYMENT_OUT",
                    description = "Paid supplier ${supplier.name}",
                    referenceId = payId,
                    date = now,
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Sales & POS ---
    suspend fun getSaleItems(saleId: String): List<SaleItemEntity> = salesDao.getSaleItems(saleId)

    suspend fun completeSale(
        cart: List<PosCartItem>,
        customer: CustomerEntity?,
        discount: Double,
        taxRate: Double,
        paidAmount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ): Result<SaleEntity> {
        if (cart.isEmpty()) return Result.failure(IllegalArgumentException("Cart is empty"))
        val now = System.currentTimeMillis()
        return try {
            val sale = db.withTransaction {
                val subtotal = cart.sumOf { it.quantity * it.unitPrice }
                val discounted = (subtotal - discount).coerceAtLeast(0.0)
                val taxAmount = discounted * (taxRate / 100.0)
                val grandTotal = discounted + taxAmount
                val actualPaid = paidAmount.coerceIn(0.0, grandTotal)
                val dueAmount = (grandTotal - actualPaid).coerceAtLeast(0.0)

                if (dueAmount > 0.0 && customer == null) {
                    error("Please select a customer for credit/due sales.")
                }

                var totalCostOfGoods = 0.0
                val saleId = SecurityUtils.newId("sal")
                val invoiceNo = "INV-${(now / 1000L) % 1000000L}"

                val saleItems = cart.map { item ->
                    val fresh = productDao.getProductById(item.product.id) ?: item.product
                    if (fresh.quantity < item.quantity) {
                        error("Insufficient stock for ${fresh.name} (Available: ${fresh.quantity})")
                    }
                    totalCostOfGoods += fresh.purchasePrice * item.quantity
                    val newQty = (fresh.quantity - item.quantity).coerceAtLeast(0.0)
                    productDao.upsertProduct(fresh.copy(quantity = newQty, updatedAt = now))
                    productDao.insertStockMovement(
                        StockMovementEntity(
                            id = SecurityUtils.newId("stk"),
                            productId = fresh.id,
                            productName = fresh.name,
                            movementType = "SALE",
                            quantityChange = -item.quantity,
                            stockAfter = newQty,
                            reason = "Sale $invoiceNo",
                            referenceId = saleId,
                            date = now,
                        )
                    )
                    if (fresh.warrantyMonths > 0) {
                        operationsDao.upsertWarranty(
                            WarrantyEntity(
                                id = SecurityUtils.newId("war"),
                                productId = fresh.id,
                                productName = fresh.name,
                                customerId = customer?.id,
                                customerName = customer?.name ?: "Walk-in Customer",
                                customerPhone = customer?.phone ?: "",
                                saleId = saleId,
                                invoiceNo = invoiceNo,
                                purchaseDate = now,
                                expirationDate = Formatters.addMonthsMillis(now, fresh.warrantyMonths),
                                warrantyMonths = fresh.warrantyMonths,
                                status = "ACTIVE",
                            )
                        )
                    }
                    SaleItemEntity(
                        id = SecurityUtils.newId("sit"),
                        saleId = saleId,
                        productId = fresh.id,
                        productName = fresh.name,
                        quantity = item.quantity,
                        unitPrice = item.unitPrice,
                        unitCost = fresh.purchasePrice,
                        totalPrice = item.quantity * item.unitPrice,
                    )
                }

                val saleEntity = SaleEntity(
                    id = saleId,
                    invoiceNo = invoiceNo,
                    customerId = customer?.id,
                    customerName = customer?.name ?: "Walk-in Customer",
                    subtotal = subtotal,
                    discount = discount,
                    taxRate = taxRate,
                    taxAmount = taxAmount,
                    totalAmount = grandTotal,
                    paidAmount = actualPaid,
                    dueAmount = dueAmount,
                    paymentMethod = paymentMethod,
                    accountId = accountId,
                    note = note,
                    totalCostOfGoods = totalCostOfGoods,
                    date = now,
                )
                salesDao.insertSale(saleEntity)
                salesDao.insertSaleItems(saleItems)

                if (customer != null) {
                    val freshCustomer = customerDao.getCustomerById(customer.id) ?: customer
                    val newPurchases = freshCustomer.totalPurchases + grandTotal
                    val newPayments = freshCustomer.totalPayments + actualPaid
                    val newRemaining = freshCustomer.remainingBalance + dueAmount
                    customerDao.upsertCustomer(
                        freshCustomer.copy(
                            totalPurchases = newPurchases,
                            totalPayments = newPayments,
                            remainingBalance = newRemaining,
                            nextDueDate = if (dueAmount > 0.0 && freshCustomer.nextDueDate == null) {
                                now + 7L * 24L * 3600L * 1000L
                            } else freshCustomer.nextDueDate,
                            updatedAt = now,
                        )
                    )
                    if (dueAmount > 0.0) {
                        customerDao.insertCustomerTransaction(
                            CustomerTransactionEntity(
                                id = SecurityUtils.newId("ctx"),
                                customerId = freshCustomer.id,
                                type = "SALE_CREDIT",
                                referenceId = saleId,
                                amount = grandTotal,
                                balanceAfter = newRemaining,
                                note = "Invoice $invoiceNo (Paid: ${Formatters.currency(actualPaid)}, Due: ${Formatters.currency(dueAmount)})",
                                date = now,
                            )
                        )
                    } else if (actualPaid > 0.0) {
                        customerDao.insertCustomerTransaction(
                            CustomerTransactionEntity(
                                id = SecurityUtils.newId("ctx"),
                                customerId = freshCustomer.id,
                                type = "PAYMENT",
                                referenceId = saleId,
                                amount = actualPaid,
                                balanceAfter = newRemaining,
                                note = "Cash Sale $invoiceNo",
                                date = now,
                            )
                        )
                    }
                }

                if (actualPaid > 0.0) {
                    creditAccountAndCashbook(
                        accountId = accountId,
                        amount = actualPaid,
                        cashbookCategory = "SALE",
                        bankTxType = "SALE_IN",
                        description = "Sale $invoiceNo (${saleEntity.customerName})",
                        referenceId = saleId,
                        date = now,
                    )
                }
                saleEntity
            }
            refreshAlerts()
            Result.success(sale)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Returns & Exchanges ---
    suspend fun processReturnOrExchange(
        sale: SaleEntity,
        returnedItem: SaleItemEntity,
        returnQty: Double,
        isExchange: Boolean,
        exchangeProduct: ProductEntity?,
        exchangeQty: Double,
        reason: String,
        accountId: String,
    ): Result<ReturnEntity> {
        if (returnQty <= 0.0 || returnQty > returnedItem.quantity) {
            return Result.failure(IllegalArgumentException("Invalid return quantity"))
        }
        val now = System.currentTimeMillis()
        return try {
            val ret = db.withTransaction {
                val refundAmount = returnQty * returnedItem.unitPrice
                val retProduct = productDao.getProductById(returnedItem.productId)
                if (retProduct != null) {
                    val restoredQty = retProduct.quantity + returnQty
                    productDao.upsertProduct(retProduct.copy(quantity = restoredQty, updatedAt = now))
                    productDao.insertStockMovement(
                        StockMovementEntity(
                            id = SecurityUtils.newId("stk"),
                            productId = retProduct.id,
                            productName = retProduct.name,
                            movementType = "RETURN",
                            quantityChange = returnQty,
                            stockAfter = restoredQty,
                            reason = reason.ifBlank { "Return ${sale.invoiceNo}" },
                            referenceId = sale.id,
                            date = now,
                        )
                    )
                }

                var exchangeDiff = 0.0
                if (isExchange && exchangeProduct != null && exchangeQty > 0.0) {
                    val freshEx = productDao.getProductById(exchangeProduct.id) ?: exchangeProduct
                    if (freshEx.quantity < exchangeQty) {
                        error("Insufficient exchange stock for ${freshEx.name}")
                    }
                    val newExQty = freshEx.quantity - exchangeQty
                    productDao.upsertProduct(freshEx.copy(quantity = newExQty, updatedAt = now))
                    productDao.insertStockMovement(
                        StockMovementEntity(
                            id = SecurityUtils.newId("stk"),
                            productId = freshEx.id,
                            productName = freshEx.name,
                            movementType = "EXCHANGE_OUT",
                            quantityChange = -exchangeQty,
                            stockAfter = newExQty,
                            reason = "Exchange ${sale.invoiceNo}",
                            referenceId = sale.id,
                            date = now,
                        )
                    )
                    val exValue = exchangeQty * freshEx.sellingPrice
                    exchangeDiff = exValue - refundAmount
                    if (exchangeDiff > 0.0) {
                        creditAccountAndCashbook(
                            accountId = accountId,
                            amount = exchangeDiff,
                            cashbookCategory = "SALE",
                            bankTxType = "SALE_IN",
                            description = "Exchange difference ${sale.invoiceNo}",
                            referenceId = sale.id,
                            date = now,
                        )
                    } else if (exchangeDiff < 0.0) {
                        debitAccountAndCashbook(
                            accountId = accountId,
                            amount = -exchangeDiff,
                            cashbookCategory = "RETURN_REFUND",
                            bankTxType = "PAYMENT_OUT",
                            description = "Exchange refund ${sale.invoiceNo}",
                            referenceId = sale.id,
                            date = now,
                        )
                    }
                } else {
                    // Pure return: reduce customer due first if customer has due, otherwise refund cash
                    val custId = sale.customerId
                    if (custId != null) {
                        val cust = customerDao.getCustomerById(custId)
                        if (cust != null && cust.remainingBalance > 0.0) {
                            val dueReduction = minOf(cust.remainingBalance, refundAmount)
                            val cashRefund = (refundAmount - dueReduction).coerceAtLeast(0.0)
                            val newBal = (cust.remainingBalance - dueReduction).coerceAtLeast(0.0)
                            customerDao.upsertCustomer(cust.copy(remainingBalance = newBal, updatedAt = now))
                            customerDao.insertCustomerTransaction(
                                CustomerTransactionEntity(
                                    id = SecurityUtils.newId("ctx"),
                                    customerId = cust.id,
                                    type = "RETURN_REFUND",
                                    referenceId = sale.id,
                                    amount = refundAmount,
                                    balanceAfter = newBal,
                                    note = "Return ${sale.invoiceNo}: $reason",
                                    date = now,
                                )
                            )
                            if (cashRefund > 0.0) {
                                debitAccountAndCashbook(
                                    accountId = accountId,
                                    amount = cashRefund,
                                    cashbookCategory = "RETURN_REFUND",
                                    bankTxType = "PAYMENT_OUT",
                                    description = "Cash refund ${sale.invoiceNo}",
                                    referenceId = sale.id,
                                    date = now,
                                )
                            }
                        } else {
                            debitAccountAndCashbook(
                                accountId = accountId,
                                amount = refundAmount,
                                cashbookCategory = "RETURN_REFUND",
                                bankTxType = "PAYMENT_OUT",
                                description = "Return refund ${sale.invoiceNo}",
                                referenceId = sale.id,
                                date = now,
                            )
                        }
                    } else {
                        debitAccountAndCashbook(
                            accountId = accountId,
                            amount = refundAmount,
                            cashbookCategory = "RETURN_REFUND",
                            bankTxType = "PAYMENT_OUT",
                            description = "Return refund ${sale.invoiceNo}",
                            referenceId = sale.id,
                            date = now,
                        )
                    }
                }

                val retEntity = ReturnEntity(
                    id = SecurityUtils.newId("ret"),
                    returnNo = "RET-${(now / 1000L) % 1000000L}",
                    originalSaleId = sale.id,
                    originalInvoiceNo = sale.invoiceNo,
                    productId = returnedItem.productId,
                    productName = returnedItem.productName,
                    customerId = sale.customerId,
                    customerName = sale.customerName,
                    quantity = returnQty,
                    refundAmount = if (isExchange) 0.0 else refundAmount,
                    returnType = if (isExchange) "EXCHANGE" else "RETURN",
                    exchangeProductId = exchangeProduct?.id,
                    exchangeProductName = exchangeProduct?.name,
                    exchangeQuantity = exchangeQty,
                    exchangeDifference = exchangeDiff,
                    reason = reason.ifBlank { if (isExchange) "Product Exchange" else "Product Return" },
                    date = now,
                )
                salesDao.insertReturn(retEntity)
                retEntity
            }
            refreshAlerts()
            Result.success(ret)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Expenses ---
    suspend fun addExpense(
        category: String,
        description: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        receiptUri: String?,
        date: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Expense amount must be positive"))
        return try {
            db.withTransaction {
                val id = SecurityUtils.newId("exp")
                accountingDao.insertExpense(
                    ExpenseEntity(
                        id = id,
                        category = category.trim().ifBlank { "General" },
                        description = description.trim(),
                        amount = amount,
                        paymentMethod = paymentMethod,
                        accountId = accountId,
                        receiptImageUri = receiptUri,
                        date = date,
                    )
                )
                debitAccountAndCashbook(
                    accountId = accountId,
                    amount = amount,
                    cashbookCategory = "EXPENSE",
                    bankTxType = "EXPENSE_OUT",
                    description = "$category: ${description.ifBlank { "Shop Expense" }}",
                    referenceId = id,
                    date = date,
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Bank & Mobile Banking ---
    suspend fun addBankAccount(name: String, type: String, accountNumber: String, initialBalance: Double) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val accId = SecurityUtils.newId("acc")
            accountingDao.upsertBankAccount(
                BankAccountEntity(
                    id = accId,
                    name = name.trim(),
                    accountType = type,
                    accountNumber = accountNumber.trim(),
                    balance = initialBalance,
                    createdAt = now,
                )
            )
            if (initialBalance > 0.0) {
                accountingDao.insertBankTransaction(
                    BankTransactionEntity(
                        id = SecurityUtils.newId("btx"),
                        accountId = accId,
                        accountName = name.trim(),
                        type = "DEPOSIT",
                        amount = initialBalance,
                        note = "Opening balance",
                        date = now,
                    )
                )
            }
        }
    }

    suspend fun recordBankDepositOrWithdrawal(
        account: BankAccountEntity,
        amount: Double,
        isDeposit: Boolean,
        note: String,
    ): Result<Unit> {
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val now = System.currentTimeMillis()
        return try {
            db.withTransaction {
                val delta = if (isDeposit) amount else -amount
                accountingDao.adjustAccountBalance(account.id, delta)
                accountingDao.insertBankTransaction(
                    BankTransactionEntity(
                        id = SecurityUtils.newId("btx"),
                        accountId = account.id,
                        accountName = account.name,
                        type = if (isDeposit) "DEPOSIT" else "WITHDRAWAL",
                        amount = amount,
                        note = note.ifBlank { if (isDeposit) "Deposit" else "Withdrawal" },
                        date = now,
                    )
                )
                accountingDao.insertCashbookEntry(
                    CashbookEntity(
                        id = SecurityUtils.newId("cbk"),
                        date = now,
                        type = if (isDeposit) "CASH_IN" else "CASH_OUT",
                        category = if (isDeposit) "BANK_DEPOSIT" else "BANK_WITHDRAWAL",
                        amount = amount,
                        description = "${account.name}: ${note.ifBlank { if (isDeposit) "Deposit" else "Withdrawal" }}",
                        referenceId = account.id,
                        accountId = account.id,
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun transferBetweenAccounts(
        from: BankAccountEntity,
        to: BankAccountEntity,
        amount: Double,
        note: String,
    ): Result<Unit> {
        if (from.id == to.id) return Result.failure(IllegalArgumentException("Select two different accounts"))
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val now = System.currentTimeMillis()
        return try {
            db.withTransaction {
                accountingDao.adjustAccountBalance(from.id, -amount)
                accountingDao.adjustAccountBalance(to.id, amount)
                accountingDao.insertBankTransaction(
                    BankTransactionEntity(
                        id = SecurityUtils.newId("btx"),
                        accountId = from.id,
                        accountName = from.name,
                        type = "TRANSFER_OUT",
                        amount = amount,
                        targetAccountId = to.id,
                        note = "To ${to.name}: $note",
                        date = now,
                    )
                )
                accountingDao.insertBankTransaction(
                    BankTransactionEntity(
                        id = SecurityUtils.newId("btx"),
                        accountId = to.id,
                        accountName = to.name,
                        type = "TRANSFER_IN",
                        amount = amount,
                        targetAccountId = from.id,
                        note = "From ${from.name}: $note",
                        date = now,
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Employees & Salary ---
    suspend fun saveEmployee(employee: EmployeeEntity) {
        operationsDao.upsertEmployee(employee)
    }

    suspend fun markAttendance(employeeId: String, dateStr: String, status: String) {
        operationsDao.upsertAttendance(
            EmployeeAttendanceEntity(
                id = "${employeeId}_$dateStr",
                employeeId = employeeId,
                dateStr = dateStr,
                status = status,
            )
        )
    }

    suspend fun payEmployeeSalary(
        employee: EmployeeEntity,
        monthYear: String,
        amount: Double,
        paymentMethod: String,
        accountId: String,
        note: String,
    ): Result<Unit> {
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val now = System.currentTimeMillis()
        return try {
            db.withTransaction {
                val paidThisMonth = operationsDao.getSalaryPaymentsOnce()
                    .filter { it.employeeId == employee.id && it.monthYear == monthYear }
                    .sumOf { it.amountPaid }
                val dueAfter = (employee.monthlySalary - paidThisMonth - amount).coerceAtLeast(0.0)
                val id = SecurityUtils.newId("salp")
                operationsDao.insertSalaryPayment(
                    SalaryPaymentEntity(
                        id = id,
                        employeeId = employee.id,
                        employeeName = employee.name,
                        monthYear = monthYear,
                        amountPaid = amount,
                        salaryDueAfter = dueAfter,
                        paymentMethod = paymentMethod,
                        accountId = accountId,
                        note = note,
                        date = now,
                    )
                )
                accountingDao.insertExpense(
                    ExpenseEntity(
                        id = SecurityUtils.newId("exp"),
                        category = "Salary",
                        description = "Salary: ${employee.name} ($monthYear)",
                        amount = amount,
                        paymentMethod = paymentMethod,
                        accountId = accountId,
                        date = now,
                    )
                )
                debitAccountAndCashbook(
                    accountId = accountId,
                    amount = amount,
                    cashbookCategory = "SALARY",
                    bankTxType = "EXPENSE_OUT",
                    description = "Salary paid to ${employee.name} ($monthYear)",
                    referenceId = id,
                    date = now,
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Warranty ---
    suspend fun recordWarrantyClaim(warranty: WarrantyEntity, notes: String) {
        operationsDao.upsertWarranty(
            warranty.copy(
                status = "CLAIMED",
                claimNotes = notes,
                claimDate = System.currentTimeMillis(),
            )
        )
    }

    // --- Notifications ---
    suspend fun markNotificationRead(id: String) = operationsDao.markAsRead(id)
    suspend fun markAllNotificationsRead() = operationsDao.markAllAsRead()

    suspend fun refreshAlerts(reminderDays: Int = 7) {
        val now = System.currentTimeMillis()
        val recentCutoff = now - 24L * 3600L * 1000L

        val products = productDao.getProductsOnce()
        for (p in products) {
            if (p.quantity <= 0.0) {
                insertAlertIfNew(
                    type = "OUT_OF_STOCK",
                    refId = p.id,
                    title = "Out of Stock: ${p.name}",
                    message = "${p.name} has 0 ${p.unit} remaining.",
                    since = recentCutoff,
                    now = now,
                )
            } else if (p.quantity <= p.minStock) {
                insertAlertIfNew(
                    type = "LOW_STOCK",
                    refId = p.id,
                    title = "Low Stock: ${p.name}",
                    message = "Only ${Formatters.number(p.quantity)} ${p.unit} left (Min: ${Formatters.number(p.minStock)}).",
                    since = recentCutoff,
                    now = now,
                )
            }
            if (p.expiryDate != null && p.expiryDate <= now) {
                insertAlertIfNew(
                    type = "EXPIRED",
                    refId = p.id,
                    title = "Expired Product: ${p.name}",
                    message = "${p.name} expired on ${Formatters.dateShort(p.expiryDate, "en")}.",
                    since = recentCutoff,
                    now = now,
                )
            }
        }

        val customers = customerDao.getCustomersOnce()
        val overdueThreshold = now - reminderDays.toLong() * 24L * 3600L * 1000L
        for (c in customers) {
            if (c.remainingBalance > 0.0) {
                val isOverdue = (c.nextDueDate != null && c.nextDueDate <= now) || c.updatedAt <= overdueThreshold
                if (isOverdue) {
                    insertAlertIfNew(
                        type = "OVERDUE",
                        refId = c.id,
                        title = "Payment Overdue: ${c.name}",
                        message = "Due balance: ${Formatters.currency(c.remainingBalance)}.",
                        since = recentCutoff,
                        now = now,
                    )
                }
            }
        }

        val warranties = operationsDao.getWarrantiesOnce()
        val warrantySoon = now + 7L * 24L * 3600L * 1000L
        for (w in warranties) {
            if (w.status == "ACTIVE" && w.expirationDate in now..warrantySoon) {
                insertAlertIfNew(
                    type = "WARRANTY_EXPIRING",
                    refId = w.id,
                    title = "Warranty Expiring: ${w.productName}",
                    message = "${w.customerName} (${w.invoiceNo}) expires ${Formatters.dateShort(w.expirationDate, "en")}.",
                    since = recentCutoff,
                    now = now,
                )
            }
        }
    }

    private suspend fun insertAlertIfNew(
        type: String,
        refId: String,
        title: String,
        message: String,
        since: Long,
        now: Long,
    ) {
        val existing = operationsDao.findRecentNotification(type, refId, since)
        if (existing == null) {
            operationsDao.insertNotification(
                NotificationEntity(
                    id = SecurityUtils.newId("ntf"),
                    title = title,
                    message = message,
                    type = type,
                    referenceId = refId,
                    isRead = false,
                    createdAt = now,
                )
            )
        }
    }

    private suspend fun creditAccountAndCashbook(
        accountId: String,
        amount: Double,
        cashbookCategory: String,
        bankTxType: String,
        description: String,
        referenceId: String,
        date: Long,
    ) {
        val account = accountingDao.getBankAccountById(accountId) ?: accountingDao.getBankAccountsOnce().firstOrNull()
        if (account != null) {
            accountingDao.adjustAccountBalance(account.id, amount)
            accountingDao.insertBankTransaction(
                BankTransactionEntity(
                    id = SecurityUtils.newId("btx"),
                    accountId = account.id,
                    accountName = account.name,
                    type = bankTxType,
                    amount = amount,
                    note = description,
                    date = date,
                )
            )
        }
        accountingDao.insertCashbookEntry(
            CashbookEntity(
                id = SecurityUtils.newId("cbk"),
                date = date,
                type = "CASH_IN",
                category = cashbookCategory,
                amount = amount,
                description = description,
                referenceId = referenceId,
                accountId = account?.id ?: accountId,
            )
        )
    }

    private suspend fun debitAccountAndCashbook(
        accountId: String,
        amount: Double,
        cashbookCategory: String,
        bankTxType: String,
        description: String,
        referenceId: String,
        date: Long,
    ) {
        val account = accountingDao.getBankAccountById(accountId) ?: accountingDao.getBankAccountsOnce().firstOrNull()
        if (account != null) {
            accountingDao.adjustAccountBalance(account.id, -amount)
            accountingDao.insertBankTransaction(
                BankTransactionEntity(
                    id = SecurityUtils.newId("btx"),
                    accountId = account.id,
                    accountName = account.name,
                    type = bankTxType,
                    amount = amount,
                    note = description,
                    date = date,
                )
            )
        }
        accountingDao.insertCashbookEntry(
            CashbookEntity(
                id = SecurityUtils.newId("cbk"),
                date = date,
                type = "CASH_OUT",
                category = cashbookCategory,
                amount = amount,
                description = description,
                referenceId = referenceId,
                accountId = account?.id ?: accountId,
            )
        )
    }
}
