package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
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
import com.example.data.local.HakimDatabase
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ProfitLossSummary(
    val salesRevenue: Double,
    val costOfGoodsSold: Double,
    val discounts: Double,
    val returns: Double,
    val grossProfit: Double,
    val operatingExpenses: Double,
    val netProfit: Double,
)

data class ProductStat(
    val productId: String,
    val productName: String,
    val unitsSold: Double,
    val revenue: Double,
    val profit: Double,
    val currentStock: Double,
)

data class BusinessAnalytics(
    val bestSelling: List<ProductStat>,
    val slowMoving: List<ProductEntity>,
    val mostProfitable: List<ProductStat>,
    val highestDueCustomers: List<CustomerEntity>,
    val monthlySalesTrend: List<Pair<String, Double>>,
    val expenseByCategory: List<Pair<String, Double>>,
    val purchaseSuggestions: List<ProductEntity>,
)

class BackupAndAnalyticsRepository(private val db: HakimDatabase) {
    val backupsFlow: Flow<List<BackupRecordEntity>> = db.operationsDao().observeBackups()

    fun computeProfitLoss(
        sales: List<SaleEntity>,
        returns: List<ReturnEntity>,
        expenses: List<ExpenseEntity>,
        startMillis: Long,
        endMillis: Long = Long.MAX_VALUE,
    ): ProfitLossSummary {
        val periodSales = sales.filter { it.date in startMillis..endMillis }
        val periodReturns = returns.filter { it.date in startMillis..endMillis }
        val periodExpenses = expenses.filter { it.date in startMillis..endMillis }

        // Avoid double counting: SaleEntity.totalAmount is already net of discount, so gross revenue = subtotal + taxAmount
        val grossRevenue = periodSales.sumOf { it.subtotal + it.taxAmount }
        val discounts = periodSales.sumOf { it.discount }
        val returnsTotal = periodReturns.sumOf { it.refundAmount }
        val cogs = periodSales.sumOf { it.totalCostOfGoods }
        val grossProfit = grossRevenue - discounts - returnsTotal - cogs
        val operatingExpenses = periodExpenses.sumOf { it.amount }
        val netProfit = grossProfit - operatingExpenses

        return ProfitLossSummary(
            salesRevenue = grossRevenue,
            costOfGoodsSold = cogs,
            discounts = discounts,
            returns = returnsTotal,
            grossProfit = grossProfit,
            operatingExpenses = operatingExpenses,
            netProfit = netProfit,
        )
    }

    fun computeAnalytics(
        products: List<ProductEntity>,
        saleItems: List<SaleItemEntity>,
        sales: List<SaleEntity>,
        customers: List<CustomerEntity>,
        expenses: List<ExpenseEntity>,
    ): BusinessAnalytics {
        val byProduct = saleItems.groupBy { it.productId }
        val stats = byProduct.map { (productId, items) ->
            val pName = items.firstOrNull()?.productName ?: ""
            val qty = items.sumOf { it.quantity }
            val rev = items.sumOf { it.totalPrice }
            val cost = items.sumOf { it.unitCost * it.quantity }
            val stock = products.firstOrNull { it.id == productId }?.quantity ?: 0.0
            ProductStat(
                productId = productId,
                productName = pName,
                unitsSold = qty,
                revenue = rev,
                profit = rev - cost,
                currentStock = stock,
            )
        }

        val bestSelling = stats.sortedByDescending { it.unitsSold }.take(5)
        val mostProfitable = stats.sortedByDescending { it.profit }.take(5)
        val soldIds = byProduct.keys
        val slowMoving = products.filter { it.id !in soldIds || (byProduct[it.id]?.sumOf { s -> s.quantity } ?: 0.0) <= 2.0 }
            .sortedBy { it.quantity }
            .reversed()
            .take(5)
        val highestDueCustomers = customers.filter { it.remainingBalance > 0.0 }
            .sortedByDescending { it.remainingBalance }
            .take(5)
        val monthlySalesTrend = sales.groupBy { Formatters.monthKey(it.date) }
            .toSortedMap()
            .map { (month, list) -> month to list.sumOf { it.totalAmount } }
            .takeLast(6)
        val expenseByCategory = expenses.groupBy { it.category }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
        val purchaseSuggestions = products.filter { it.quantity <= it.minStock }
            .sortedBy { it.quantity }

        return BusinessAnalytics(
            bestSelling = bestSelling,
            slowMoving = slowMoving,
            mostProfitable = mostProfitable,
            highestDueCustomers = highestDueCustomers,
            monthlySalesTrend = monthlySalesTrend,
            expenseByCategory = expenseByCategory,
            purchaseSuggestions = purchaseSuggestions,
        )
    }

    suspend fun exportLocalBackup(context: Context, isAuto: Boolean = false): Result<Pair<BackupRecordEntity, String>> {
        return try {
            val payload = buildBackupJson()
            val root = payload.first
            val jsonString = root.toString(2)
            val recordCount = payload.second
            val checksum = root.getString("checksum")

            // Duplicate protection: skip redundant auto-backup if latest local record has identical data checksum
            val existingLatest = db.operationsDao().getBackupsOnce().firstOrNull { it.location == "LOCAL" }
            if (isAuto && existingLatest != null && existingLatest.checksum == checksum) {
                val existingFile = File(existingLatest.filePath)
                val existingJson = if (existingFile.exists()) existingFile.readText(Charsets.UTF_8) else jsonString
                return Result.success(existingLatest to existingJson)
            }

            val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
            val now = System.currentTimeMillis()
            val stamp = Formatters.dayKey(now) + "_" + (now % 100000)
            val prefix = if (isAuto) "auto" else "manual"
            val fileName = "hakim_backup_${prefix}_$stamp.json"
            val outFile = File(backupDir, fileName)
            outFile.writeText(jsonString, Charsets.UTF_8)

            val record = BackupRecordEntity(
                id = SecurityUtils.newId("bkp"),
                fileName = fileName,
                filePath = outFile.absolutePath,
                location = "LOCAL",
                recordCount = recordCount,
                checksum = checksum,
                createdAt = now,
            )
            db.operationsDao().insertBackupRecord(record)
            Result.success(record to jsonString)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun maybeRunAutoLocalBackup(
        context: Context,
        minIntervalMillis: Long = 24L * 60L * 60L * 1000L,
    ): Boolean {
        val (root, count) = buildBackupJson()
        if (count == 0) return false
        val checksum = root.getString("checksum")
        val latest = db.operationsDao().getBackupsOnce().firstOrNull { it.location == "LOCAL" }
        val now = System.currentTimeMillis()
        if (latest != null) {
            if (latest.checksum == checksum) return false
            if (now - latest.createdAt < minIntervalMillis) return false
        }
        return exportLocalBackup(context, isAuto = true).isSuccess
    }

    suspend fun buildCloudBackupPayload(): Triple<Int, String, Pair<Map<String, Any>, Map<String, Any>>> {
        val (root, count) = buildBackupJson()
        val data = root.getJSONObject("data")
        val checksum = root.getString("checksum")
        val summary = mapOf<String, Any>(
            "productsCount" to data.getJSONArray("products").length().toLong(),
            "customersCount" to data.getJSONArray("customers").length().toLong(),
            "salesCount" to data.getJSONArray("sales").length().toLong(),
            "purchasesCount" to data.getJSONArray("purchases").length().toLong(),
        )
        val snapshot = linkedMapOf<String, Any>(
            "version" to 1L,
            "checksum" to checksum,
        )
        val keys = data.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            snapshot[k] = jsonArrayToList(data.getJSONArray(k))
        }
        return Triple(count, checksum, summary to snapshot)
    }

    suspend fun restoreFromCloudSnapshot(snapshot: Map<String, Any>): Result<Int> {
        return try {
            val dataObj = JSONObject()
            snapshot.forEach { (key, value) ->
                if (key != "version" && key != "checksum") {
                    dataObj.put(key, anyToJsonValue(value))
                }
            }
            restoreFromDataJson(dataObj)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            if (root.optString("appName") != "HAKIM SHOP MANAGER") {
                return Result.failure(IllegalArgumentException("Invalid backup file: app mismatch"))
            }
            val data = root.getJSONObject("data")
            val storedChecksum = root.optString("checksum", "")
            val computed = SecurityUtils.sha256(data.toString())
            if (storedChecksum.isNotBlank() && storedChecksum != computed) {
                return Result.failure(IllegalStateException("Backup checksum verification failed"))
            }
            val count = countRecordsInJson(data)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            val data = if (root.has("data")) root.getJSONObject("data") else root
            if (root.has("checksum")) {
                val expected = root.getString("checksum")
                val actual = SecurityUtils.sha256(data.toString())
                if (expected != actual) {
                    return Result.failure(IllegalStateException("Backup integrity check failed"))
                }
            }
            restoreFromDataJson(data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun restoreFromDataJson(data: JSONObject): Result<Int> {
        return try {
            var restored = 0
            db.withTransaction {
                val categories = parseCategories(data.optJSONArray("categories"))
                val products = parseProducts(data.optJSONArray("products"))
                val customers = parseCustomers(data.optJSONArray("customers"))
                val custTx = parseCustomerTx(data.optJSONArray("customerTransactions"))
                val payments = parsePayments(data.optJSONArray("payments"))
                val suppliers = parseSuppliers(data.optJSONArray("suppliers"))
                val purchases = parsePurchases(data.optJSONArray("purchases"))
                val purchaseItems = parsePurchaseItems(data.optJSONArray("purchaseItems"))
                val sales = parseSales(data.optJSONArray("sales"))
                val saleItems = parseSaleItems(data.optJSONArray("saleItems"))
                val returns = parseReturns(data.optJSONArray("returns"))
                val expenses = parseExpenses(data.optJSONArray("expenses"))
                val cashbook = parseCashbook(data.optJSONArray("cashbook"))
                val accounts = parseBankAccounts(data.optJSONArray("bankAccounts"))
                val bankTx = parseBankTx(data.optJSONArray("bankTransactions"))
                val stockMovs = parseStockMovements(data.optJSONArray("stockMovements"))
                val employees = parseEmployees(data.optJSONArray("employees"))
                val attendances = parseAttendances(data.optJSONArray("attendances"))
                val salaries = parseSalaries(data.optJSONArray("salaries"))
                val warranties = parseWarranties(data.optJSONArray("warranties"))

                db.productDao().insertCategories(categories)
                db.productDao().insertProducts(products)
                db.customerDao().insertCustomers(customers)
                db.customerDao().insertCustomerTransactions(custTx)
                db.customerDao().insertPayments(payments)
                db.supplierDao().insertSuppliers(suppliers)
                db.supplierDao().insertPurchases(purchases)
                db.supplierDao().insertPurchaseItems(purchaseItems)
                db.salesDao().insertSales(sales)
                db.salesDao().insertSaleItems(saleItems)
                db.salesDao().insertReturns(returns)
                db.accountingDao().insertExpenses(expenses)
                db.accountingDao().insertCashbookEntries(cashbook)
                db.accountingDao().insertBankAccounts(accounts)
                db.accountingDao().insertBankTransactions(bankTx)
                db.productDao().insertStockMovements(stockMovs)
                db.operationsDao().insertEmployees(employees)
                db.operationsDao().insertAttendances(attendances)
                db.operationsDao().insertSalaryPayments(salaries)
                db.operationsDao().insertWarranties(warranties)

                restored = categories.size + products.size + customers.size + suppliers.size +
                    sales.size + purchases.size + expenses.size + accounts.size
            }
            Result.success(restored)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun buildBackupJson(): Pair<JSONObject, Int> {
        val categories = db.productDao().getCategoriesOnce()
        val products = db.productDao().getProductsOnce()
        val customers = db.customerDao().getCustomersOnce()
        val custTx = db.customerDao().getCustomerTransactionsOnce()
        val payments = db.customerDao().getPaymentsOnce()
        val suppliers = db.supplierDao().getSuppliersOnce()
        val purchases = db.supplierDao().getPurchasesOnce()
        val purchaseItems = db.supplierDao().getAllPurchaseItemsOnce()
        val sales = db.salesDao().getSalesOnce()
        val saleItems = db.salesDao().getAllSaleItemsOnce()
        val returns = db.salesDao().getReturnsOnce()
        val expenses = db.accountingDao().getExpensesOnce()
        val cashbook = db.accountingDao().getCashbookOnce()
        val accounts = db.accountingDao().getBankAccountsOnce()
        val bankTx = db.accountingDao().getBankTransactionsOnce()
        val stockMovs = db.productDao().getStockMovementsOnce()
        val employees = db.operationsDao().getEmployeesOnce()
        val attendances = db.operationsDao().getAttendanceOnce()
        val salaries = db.operationsDao().getSalaryPaymentsOnce()
        val warranties = db.operationsDao().getWarrantiesOnce()

        val data = JSONObject().apply {
            put("categories", JSONArray(categories.map {
                JSONObject().put("id", it.id).put("name", it.name).put("createdAt", it.createdAt)
            }))
            put("products", JSONArray(products.map { p ->
                JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("code", p.code)
                    put("barcode", p.barcode); put("categoryName", p.categoryName)
                    put("brand", p.brand); put("purchasePrice", p.purchasePrice)
                    put("sellingPrice", p.sellingPrice); put("wholesalePrice", p.wholesalePrice)
                    put("quantity", p.quantity); put("minStock", p.minStock)
                    put("unit", p.unit); put("imageUri", p.imageUri ?: "")
                    put("expiryDate", p.expiryDate ?: 0L); put("warrantyMonths", p.warrantyMonths)
                    put("description", p.description); put("createdAt", p.createdAt)
                    put("updatedAt", p.updatedAt)
                }
            }))
            put("customers", JSONArray(customers.map { c ->
                JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("phone", c.phone)
                    put("address", c.address); put("photoUri", c.photoUri ?: "")
                    put("previousBalance", c.previousBalance); put("totalPurchases", c.totalPurchases)
                    put("totalPayments", c.totalPayments); put("remainingBalance", c.remainingBalance)
                    put("nextDueDate", c.nextDueDate ?: 0L); put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                }
            }))
            put("customerTransactions", JSONArray(custTx.map { t ->
                JSONObject().apply {
                    put("id", t.id); put("customerId", t.customerId); put("type", t.type)
                    put("referenceId", t.referenceId); put("amount", t.amount)
                    put("balanceAfter", t.balanceAfter); put("note", t.note); put("date", t.date)
                }
            }))
            put("payments", JSONArray(payments.map { p ->
                JSONObject().apply {
                    put("id", p.id); put("partyType", p.partyType); put("partyId", p.partyId)
                    put("partyName", p.partyName); put("amount", p.amount)
                    put("paymentMethod", p.paymentMethod); put("accountId", p.accountId)
                    put("referenceNo", p.referenceNo); put("note", p.note); put("date", p.date)
                }
            }))
            put("suppliers", JSONArray(suppliers.map { s ->
                JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("phone", s.phone)
                    put("address", s.address); put("totalPurchases", s.totalPurchases)
                    put("totalPayments", s.totalPayments); put("remainingDue", s.remainingDue)
                    put("createdAt", s.createdAt); put("updatedAt", s.updatedAt)
                }
            }))
            put("purchases", JSONArray(purchases.map { p ->
                JSONObject().apply {
                    put("id", p.id); put("invoiceNo", p.invoiceNo); put("supplierId", p.supplierId)
                    put("supplierName", p.supplierName); put("subtotal", p.subtotal)
                    put("discount", p.discount); put("additionalExpenses", p.additionalExpenses)
                    put("totalAmount", p.totalAmount); put("paidAmount", p.paidAmount)
                    put("remainingDue", p.remainingDue); put("paymentMethod", p.paymentMethod)
                    put("accountId", p.accountId); put("note", p.note); put("date", p.date)
                }
            }))
            put("purchaseItems", JSONArray(purchaseItems.map { i ->
                JSONObject().apply {
                    put("id", i.id); put("purchaseId", i.purchaseId); put("productId", i.productId)
                    put("productName", i.productName); put("quantity", i.quantity)
                    put("unitCost", i.unitCost); put("totalCost", i.totalCost)
                }
            }))
            put("sales", JSONArray(sales.map { s ->
                JSONObject().apply {
                    put("id", s.id); put("invoiceNo", s.invoiceNo); put("customerId", s.customerId ?: "")
                    put("customerName", s.customerName); put("subtotal", s.subtotal)
                    put("discount", s.discount); put("taxRate", s.taxRate)
                    put("taxAmount", s.taxAmount); put("totalAmount", s.totalAmount)
                    put("paidAmount", s.paidAmount); put("dueAmount", s.dueAmount)
                    put("paymentMethod", s.paymentMethod); put("accountId", s.accountId)
                    put("note", s.note); put("totalCostOfGoods", s.totalCostOfGoods); put("date", s.date)
                }
            }))
            put("saleItems", JSONArray(saleItems.map { i ->
                JSONObject().apply {
                    put("id", i.id); put("saleId", i.saleId); put("productId", i.productId)
                    put("productName", i.productName); put("quantity", i.quantity)
                    put("unitPrice", i.unitPrice); put("unitCost", i.unitCost); put("totalPrice", i.totalPrice)
                }
            }))
            put("returns", JSONArray(returns.map { r ->
                JSONObject().apply {
                    put("id", r.id); put("returnNo", r.returnNo); put("originalSaleId", r.originalSaleId)
                    put("originalInvoiceNo", r.originalInvoiceNo); put("productId", r.productId)
                    put("productName", r.productName); put("customerId", r.customerId ?: "")
                    put("customerName", r.customerName); put("quantity", r.quantity)
                    put("refundAmount", r.refundAmount); put("returnType", r.returnType)
                    put("exchangeProductId", r.exchangeProductId ?: "")
                    put("exchangeProductName", r.exchangeProductName ?: "")
                    put("exchangeQuantity", r.exchangeQuantity); put("exchangeDifference", r.exchangeDifference)
                    put("reason", r.reason); put("date", r.date)
                }
            }))
            put("expenses", JSONArray(expenses.map { e ->
                JSONObject().apply {
                    put("id", e.id); put("category", e.category); put("description", e.description)
                    put("amount", e.amount); put("paymentMethod", e.paymentMethod)
                    put("accountId", e.accountId); put("receiptImageUri", e.receiptImageUri ?: "")
                    put("date", e.date)
                }
            }))
            put("cashbook", JSONArray(cashbook.map { c ->
                JSONObject().apply {
                    put("id", c.id); put("date", c.date); put("type", c.type)
                    put("category", c.category); put("amount", c.amount)
                    put("description", c.description); put("referenceId", c.referenceId)
                    put("accountId", c.accountId)
                }
            }))
            put("bankAccounts", JSONArray(accounts.map { a ->
                JSONObject().apply {
                    put("id", a.id); put("name", a.name); put("accountType", a.accountType)
                    put("accountNumber", a.accountNumber); put("balance", a.balance)
                    put("createdAt", a.createdAt)
                }
            }))
            put("bankTransactions", JSONArray(bankTx.map { t ->
                JSONObject().apply {
                    put("id", t.id); put("accountId", t.accountId); put("accountName", t.accountName)
                    put("type", t.type); put("amount", t.amount)
                    put("targetAccountId", t.targetAccountId ?: ""); put("note", t.note); put("date", t.date)
                }
            }))
            put("stockMovements", JSONArray(stockMovs.map { m ->
                JSONObject().apply {
                    put("id", m.id); put("productId", m.productId); put("productName", m.productName)
                    put("movementType", m.movementType); put("quantityChange", m.quantityChange)
                    put("stockAfter", m.stockAfter); put("reason", m.reason)
                    put("referenceId", m.referenceId); put("date", m.date)
                }
            }))
            put("employees", JSONArray(employees.map { e ->
                JSONObject().apply {
                    put("id", e.id); put("name", e.name); put("phone", e.phone)
                    put("role", e.role); put("monthlySalary", e.monthlySalary)
                    put("joinedDate", e.joinedDate); put("isActive", e.isActive)
                }
            }))
            put("attendances", JSONArray(attendances.map { a ->
                JSONObject().apply {
                    put("id", a.id); put("employeeId", a.employeeId)
                    put("dateStr", a.dateStr); put("status", a.status)
                }
            }))
            put("salaries", JSONArray(salaries.map { s ->
                JSONObject().apply {
                    put("id", s.id); put("employeeId", s.employeeId); put("employeeName", s.employeeName)
                    put("monthYear", s.monthYear); put("amountPaid", s.amountPaid)
                    put("salaryDueAfter", s.salaryDueAfter); put("paymentMethod", s.paymentMethod)
                    put("accountId", s.accountId); put("note", s.note); put("date", s.date)
                }
            }))
            put("warranties", JSONArray(warranties.map { w ->
                JSONObject().apply {
                    put("id", w.id); put("productId", w.productId); put("productName", w.productName)
                    put("customerId", w.customerId ?: ""); put("customerName", w.customerName)
                    put("customerPhone", w.customerPhone); put("saleId", w.saleId)
                    put("invoiceNo", w.invoiceNo); put("purchaseDate", w.purchaseDate)
                    put("expirationDate", w.expirationDate); put("warrantyMonths", w.warrantyMonths)
                    put("status", w.status); put("claimNotes", w.claimNotes)
                    put("claimDate", w.claimDate ?: 0L)
                }
            }))
        }

        val count = countRecordsInJson(data)
        val root = JSONObject().apply {
            put("appName", "HAKIM SHOP MANAGER")
            put("version", 1)
            put("createdAt", System.currentTimeMillis())
            put("checksum", SecurityUtils.sha256(data.toString()))
            put("data", data)
        }
        return root to count
    }

    private fun countRecordsInJson(data: JSONObject): Int {
        var total = 0
        val keys = data.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            total += data.optJSONArray(k)?.length() ?: 0
        }
        return total
    }

    private fun anyToJsonValue(value: Any?): Any {
        return when (value) {
            null -> JSONObject.NULL
            is Map<*, *> -> JSONObject().apply {
                value.forEach { (k, v) ->
                    if (k is String) put(k, anyToJsonValue(v))
                }
            }
            is List<*> -> JSONArray().apply {
                value.forEach { put(anyToJsonValue(it)) }
            }
            is Boolean, is Int, is Long, is Double, is Float, is String -> value
            is Number -> value.toDouble()
            else -> value.toString()
        }
    }

    private fun jsonArrayToList(arr: JSONArray): List<Map<String, Any>> {
        val list = mutableListOf<Map<String, Any>>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val map = mutableMapOf<String, Any>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.get(k)
                if (v != JSONObject.NULL) map[k] = v
            }
            list.add(map)
        }
        return list
    }

    private fun parseCategories(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(CategoryEntity(o.getString("id"), o.getString("name"), o.optLong("createdAt")))
        }
    }

    private fun parseProducts(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val exp = o.optLong("expiryDate", 0L).takeIf { it > 0L }
            val img = o.optString("imageUri", "").takeIf { it.isNotBlank() }
            add(
                ProductEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    code = o.optString("code"),
                    barcode = o.optString("barcode"),
                    categoryName = o.optString("categoryName", "General"),
                    brand = o.optString("brand"),
                    purchasePrice = o.optDouble("purchasePrice", 0.0),
                    sellingPrice = o.optDouble("sellingPrice", 0.0),
                    wholesalePrice = o.optDouble("wholesalePrice", 0.0),
                    quantity = o.optDouble("quantity", 0.0),
                    minStock = o.optDouble("minStock", 5.0),
                    unit = o.optString("unit", "pcs"),
                    imageUri = img,
                    expiryDate = exp,
                    warrantyMonths = o.optInt("warrantyMonths", 0),
                    description = o.optString("description"),
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt"),
                )
            )
        }
    }

    private fun parseCustomers(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                CustomerEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    photoUri = o.optString("photoUri").takeIf { it.isNotBlank() },
                    previousBalance = o.optDouble("previousBalance", 0.0),
                    totalPurchases = o.optDouble("totalPurchases", 0.0),
                    totalPayments = o.optDouble("totalPayments", 0.0),
                    remainingBalance = o.optDouble("remainingBalance", 0.0),
                    nextDueDate = o.optLong("nextDueDate", 0L).takeIf { it > 0L },
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt"),
                )
            )
        }
    }

    private fun parseCustomerTx(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                CustomerTransactionEntity(
                    id = o.getString("id"),
                    customerId = o.getString("customerId"),
                    type = o.getString("type"),
                    referenceId = o.optString("referenceId"),
                    amount = o.optDouble("amount"),
                    balanceAfter = o.optDouble("balanceAfter"),
                    note = o.optString("note"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parsePayments(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                PaymentEntity(
                    id = o.getString("id"),
                    partyType = o.getString("partyType"),
                    partyId = o.getString("partyId"),
                    partyName = o.getString("partyName"),
                    amount = o.optDouble("amount"),
                    paymentMethod = o.optString("paymentMethod"),
                    accountId = o.optString("accountId"),
                    referenceNo = o.optString("referenceNo"),
                    note = o.optString("note"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseSuppliers(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SupplierEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    totalPurchases = o.optDouble("totalPurchases"),
                    totalPayments = o.optDouble("totalPayments"),
                    remainingDue = o.optDouble("remainingDue"),
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt"),
                )
            )
        }
    }

    private fun parsePurchases(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                PurchaseEntity(
                    id = o.getString("id"),
                    invoiceNo = o.getString("invoiceNo"),
                    supplierId = o.getString("supplierId"),
                    supplierName = o.getString("supplierName"),
                    subtotal = o.optDouble("subtotal"),
                    discount = o.optDouble("discount"),
                    additionalExpenses = o.optDouble("additionalExpenses"),
                    totalAmount = o.optDouble("totalAmount"),
                    paidAmount = o.optDouble("paidAmount"),
                    remainingDue = o.optDouble("remainingDue"),
                    paymentMethod = o.optString("paymentMethod"),
                    accountId = o.optString("accountId"),
                    note = o.optString("note"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parsePurchaseItems(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                PurchaseItemEntity(
                    id = o.getString("id"),
                    purchaseId = o.getString("purchaseId"),
                    productId = o.getString("productId"),
                    productName = o.getString("productName"),
                    quantity = o.optDouble("quantity"),
                    unitCost = o.optDouble("unitCost"),
                    totalCost = o.optDouble("totalCost"),
                )
            )
        }
    }

    private fun parseSales(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SaleEntity(
                    id = o.getString("id"),
                    invoiceNo = o.getString("invoiceNo"),
                    customerId = o.optString("customerId").takeIf { it.isNotBlank() },
                    customerName = o.getString("customerName"),
                    subtotal = o.optDouble("subtotal"),
                    discount = o.optDouble("discount"),
                    taxRate = o.optDouble("taxRate"),
                    taxAmount = o.optDouble("taxAmount"),
                    totalAmount = o.optDouble("totalAmount"),
                    paidAmount = o.optDouble("paidAmount"),
                    dueAmount = o.optDouble("dueAmount"),
                    paymentMethod = o.optString("paymentMethod"),
                    accountId = o.optString("accountId"),
                    note = o.optString("note"),
                    totalCostOfGoods = o.optDouble("totalCostOfGoods"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseSaleItems(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SaleItemEntity(
                    id = o.getString("id"),
                    saleId = o.getString("saleId"),
                    productId = o.getString("productId"),
                    productName = o.getString("productName"),
                    quantity = o.optDouble("quantity"),
                    unitPrice = o.optDouble("unitPrice"),
                    unitCost = o.optDouble("unitCost"),
                    totalPrice = o.optDouble("totalPrice"),
                )
            )
        }
    }

    private fun parseReturns(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ReturnEntity(
                    id = o.getString("id"),
                    returnNo = o.getString("returnNo"),
                    originalSaleId = o.getString("originalSaleId"),
                    originalInvoiceNo = o.getString("originalInvoiceNo"),
                    productId = o.getString("productId"),
                    productName = o.getString("productName"),
                    customerId = o.optString("customerId").takeIf { it.isNotBlank() },
                    customerName = o.getString("customerName"),
                    quantity = o.optDouble("quantity"),
                    refundAmount = o.optDouble("refundAmount"),
                    returnType = o.optString("returnType"),
                    exchangeProductId = o.optString("exchangeProductId").takeIf { it.isNotBlank() },
                    exchangeProductName = o.optString("exchangeProductName").takeIf { it.isNotBlank() },
                    exchangeQuantity = o.optDouble("exchangeQuantity"),
                    exchangeDifference = o.optDouble("exchangeDifference"),
                    reason = o.optString("reason"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseExpenses(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ExpenseEntity(
                    id = o.getString("id"),
                    category = o.getString("category"),
                    description = o.optString("description"),
                    amount = o.optDouble("amount"),
                    paymentMethod = o.optString("paymentMethod"),
                    accountId = o.optString("accountId"),
                    receiptImageUri = o.optString("receiptImageUri").takeIf { it.isNotBlank() },
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseCashbook(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                CashbookEntity(
                    id = o.getString("id"),
                    date = o.optLong("date"),
                    type = o.getString("type"),
                    category = o.getString("category"),
                    amount = o.optDouble("amount"),
                    description = o.optString("description"),
                    referenceId = o.optString("referenceId"),
                    accountId = o.optString("accountId"),
                )
            )
        }
    }

    private fun parseBankAccounts(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                BankAccountEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    accountType = o.getString("accountType"),
                    accountNumber = o.optString("accountNumber"),
                    balance = o.optDouble("balance"),
                    createdAt = o.optLong("createdAt"),
                )
            )
        }
    }

    private fun parseBankTx(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                BankTransactionEntity(
                    id = o.getString("id"),
                    accountId = o.getString("accountId"),
                    accountName = o.getString("accountName"),
                    type = o.getString("type"),
                    amount = o.optDouble("amount"),
                    targetAccountId = o.optString("targetAccountId").takeIf { it.isNotBlank() },
                    note = o.optString("note"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseStockMovements(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                StockMovementEntity(
                    id = o.getString("id"),
                    productId = o.getString("productId"),
                    productName = o.getString("productName"),
                    movementType = o.getString("movementType"),
                    quantityChange = o.optDouble("quantityChange"),
                    stockAfter = o.optDouble("stockAfter"),
                    reason = o.optString("reason"),
                    referenceId = o.optString("referenceId"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseEmployees(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                EmployeeEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone"),
                    role = o.optString("role"),
                    monthlySalary = o.optDouble("monthlySalary"),
                    joinedDate = o.optLong("joinedDate"),
                    isActive = o.optBoolean("isActive", true),
                )
            )
        }
    }

    private fun parseAttendances(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                EmployeeAttendanceEntity(
                    id = o.getString("id"),
                    employeeId = o.getString("employeeId"),
                    dateStr = o.getString("dateStr"),
                    status = o.getString("status"),
                )
            )
        }
    }

    private fun parseSalaries(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SalaryPaymentEntity(
                    id = o.getString("id"),
                    employeeId = o.getString("employeeId"),
                    employeeName = o.getString("employeeName"),
                    monthYear = o.getString("monthYear"),
                    amountPaid = o.optDouble("amountPaid"),
                    salaryDueAfter = o.optDouble("salaryDueAfter"),
                    paymentMethod = o.optString("paymentMethod"),
                    accountId = o.optString("accountId"),
                    note = o.optString("note"),
                    date = o.optLong("date"),
                )
            )
        }
    }

    private fun parseWarranties(arr: JSONArray?) = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                WarrantyEntity(
                    id = o.getString("id"),
                    productId = o.getString("productId"),
                    productName = o.getString("productName"),
                    customerId = o.optString("customerId").takeIf { it.isNotBlank() },
                    customerName = o.getString("customerName"),
                    customerPhone = o.optString("customerPhone"),
                    saleId = o.getString("saleId"),
                    invoiceNo = o.getString("invoiceNo"),
                    purchaseDate = o.optLong("purchaseDate"),
                    expirationDate = o.optLong("expirationDate"),
                    warrantyMonths = o.optInt("warrantyMonths"),
                    status = o.getString("status"),
                    claimNotes = o.optString("claimNotes"),
                    claimDate = o.optLong("claimDate", 0L).takeIf { it > 0L },
                )
            )
        }
    }
}
