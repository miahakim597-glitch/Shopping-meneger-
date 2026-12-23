package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.Constants
import com.example.core.SecurityUtils
import com.example.data.local.CustomerEntity
import com.example.data.local.HakimDatabase
import com.example.data.local.ProductEntity
import com.example.data.local.SupplierEntity
import com.example.data.repository.AuthLocalRepository
import com.example.data.repository.BackupAndAnalyticsRepository
import com.example.data.repository.PosCartItem
import com.example.data.repository.PurchaseLineInput
import com.example.data.repository.ShopRepository
import com.example.utils.BarcodeUtils
import com.example.utils.VoiceAccountingParser
import com.example.utils.VoiceTransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShopManagerTests {

    private lateinit var context: Context
    private lateinit var db: HakimDatabase
    private lateinit var authRepo: AuthLocalRepository
    private lateinit var shopRepo: ShopRepository
    private lateinit var backupRepo: BackupAndAnalyticsRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HakimDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        authRepo = AuthLocalRepository(db)
        shopRepo = ShopRepository(db)
        backupRepo = BackupAndAnalyticsRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `official brand and super admin UID constants and clean empty database`() = runBlocking {
        assertEquals("HAKIM SHOP MANAGER", Constants.OFFICIAL_APP_NAME)
        assertEquals("FlV9o9TyHGS1UbdpXPbkbL3khZe2", Constants.SUPER_ADMIN_UID)
        assertEquals("৳", Constants.CURRENCY_SYMBOL)
        assertEquals("bn", Constants.DEFAULT_LANGUAGE)

        // Zero fake/demo business records on first launch
        assertTrue(shopRepo.productsFlow.first().isEmpty())
        assertTrue(shopRepo.customersFlow.first().isEmpty())
        assertTrue(shopRepo.suppliersFlow.first().isEmpty())
        assertTrue(shopRepo.salesFlow.first().isEmpty())
        assertTrue(shopRepo.purchasesFlow.first().isEmpty())
        assertTrue(shopRepo.expensesFlow.first().isEmpty())
    }

    @Test
    fun `owner-only auth setup login PIN recovery and session lock`() = runBlocking {
        val created = authRepo.createOwnerAccount(
            ownerName = "Hakim",
            email = "owner@hakimshop.com",
            phone = "01711000000",
            password = "Secret#123",
            pin = "4826",
            recoveryCode = "REC-9988",
            biometricEnabled = true,
        )
        assertTrue(created.isSuccess)

        // Public registration blocked after owner created
        val duplicate = authRepo.createOwnerAccount(
            ownerName = "Other",
            email = "other@test.com",
            phone = "01800000000",
            password = "Password1",
            pin = "1234",
            recoveryCode = "CODE1",
            biometricEnabled = false,
        )
        assertTrue(duplicate.isFailure)

        // Login with email & phone
        assertTrue(authRepo.loginWithCredentials("owner@hakimshop.com", "Secret#123").isSuccess)
        assertTrue(authRepo.loginWithCredentials("01711000000", "Secret#123").isSuccess)
        assertTrue(authRepo.loginWithCredentials("owner@hakimshop.com", "wrong").isFailure)

        // PIN unlock
        assertTrue(authRepo.unlockWithPin("4826").isSuccess)
        assertTrue(authRepo.unlockWithPin("0000").isFailure)

        // Recovery updates password and PIN
        val recRes = authRepo.recoverAccountWithCode("owner@hakimshop.com", "REC-9988", "NewPass#456", "9090")
        assertTrue(recRes.isSuccess)
        assertTrue(authRepo.loginWithCredentials("owner@hakimshop.com", "NewPass#456").isSuccess)
        assertTrue(authRepo.unlockWithPin("9090").isSuccess)
    }

    @Test
    fun `end to end offline purchase POS sale due collection preserving history and P&L`() = runBlocking {
        shopRepo.ensureBuiltInCashAccount()
        val accounts = shopRepo.bankAccountsFlow.first()
        val cashAcc = accounts.first { it.accountType == "CASH" }
        shopRepo.recordBankDepositOrWithdrawal(cashAcc, 50_000.0, isDeposit = true, note = "Opening capital")

        val now = System.currentTimeMillis()
        val product = ProductEntity(
            id = "prod_1",
            name = "Miniket Rice 25kg",
            code = "MR25",
            barcode = BarcodeUtils.generateUniqueEan13(),
            categoryName = "Groceries",
            brand = "Hakim Select",
            purchasePrice = 1500.0,
            sellingPrice = 1800.0,
            wholesalePrice = 1700.0,
            quantity = 0.0,
            minStock = 3.0,
            unit = "bag",
            warrantyMonths = 12,
            createdAt = now,
            updatedAt = now,
        )
        shopRepo.saveProduct(product, isNew = true)

        val supplier = SupplierEntity(
            id = "sup_1",
            name = "Dhaka Rice Mill",
            phone = "01700000001",
            address = "Dhaka",
            createdAt = now,
            updatedAt = now,
        )
        shopRepo.saveSupplier(supplier)

        // Purchase 10 bags @ 1500, paid 10000, due 5000 -> stock increases to 10
        val purRes = shopRepo.completePurchase(
            supplier = supplier,
            lines = listOf(PurchaseLineInput(product, 10.0, 1500.0)),
            discount = 0.0,
            additionalExpenses = 0.0,
            paidAmount = 10_000.0,
            paymentMethod = "CASH",
            accountId = cashAcc.id,
            note = "Initial stock purchase",
        )
        assertTrue(purRes.isSuccess)
        val stockedProduct = shopRepo.productsFlow.first().first()
        assertEquals(10.0, stockedProduct.quantity, 0.001)
        assertEquals(5000.0, shopRepo.suppliersFlow.first().first().remainingDue, 0.001)

        // Create Customer with 500 previous balance
        val customer = CustomerEntity(
            id = "cust_1",
            name = "Karim Store",
            phone = "01722222222",
            address = "Mirpur",
            previousBalance = 500.0,
            createdAt = now,
            updatedAt = now,
        )
        shopRepo.saveCustomer(customer, isNew = true)

        // Complete POS credit/partial sale: 2 bags @ 1800 = 3600, discount 100, tax 0, paid 1500, due 2000
        val saleRes = shopRepo.completeSale(
            cart = listOf(PosCartItem(stockedProduct, 2.0, 1800.0)),
            customer = shopRepo.customersFlow.first().first(),
            discount = 100.0,
            taxRate = 0.0,
            paidAmount = 1500.0,
            paymentMethod = "PARTIAL",
            accountId = cashAcc.id,
            note = "Partial credit sale",
        )
        assertTrue(saleRes.isSuccess)
        val sale = saleRes.getOrThrow()
        assertEquals(3500.0, sale.totalAmount, 0.001)
        assertEquals(2000.0, sale.dueAmount, 0.001)
        assertEquals(3000.0, sale.totalCostOfGoods, 0.001)

        // Stock reduced to 8 & Warranty auto-created
        assertEquals(8.0, shopRepo.productsFlow.first().first().quantity, 0.001)
        assertEquals(1, shopRepo.warrantiesFlow.first().size)

        // Customer remaining balance = 500 + 2000 = 2500
        assertEquals(2500.0, shopRepo.customersFlow.first().first().remainingBalance, 0.001)

        // Collect 1000 due -> remaining 1500, NEVER deleting old transactions!
        val collectRes = shopRepo.collectCustomerDue("cust_1", 1000.0, "CASH", cashAcc.id, "Installment 1")
        assertTrue(collectRes.isSuccess)
        assertEquals(1500.0, shopRepo.customersFlow.first().first().remainingBalance, 0.001)
        val ledger = shopRepo.observeCustomerLedger("cust_1").first()
        assertEquals(3, ledger.size) // OPENING_BALANCE, SALE_CREDIT, PAYMENT

        // Add Expense 200
        shopRepo.addExpense("Electricity", "Shop bill", 200.0, "CASH", cashAcc.id, null)

        // Profit & Loss verification: Gross rev = 3600, discount = 100, COGS = 3000 -> Gross profit = 500, Exp = 200 -> Net = 300
        val pl = backupRepo.computeProfitLoss(
            sales = shopRepo.salesFlow.first(),
            returns = shopRepo.returnsFlow.first(),
            expenses = shopRepo.expensesFlow.first(),
            startMillis = 0L,
        )
        assertEquals(500.0, pl.grossProfit, 0.001)
        assertEquals(300.0, pl.netProfit, 0.001)

        // Local Backup Export -> Verify Checksum -> Wipe & Restore
        val exportRes = backupRepo.exportLocalBackup(context, isAuto = false)
        assertTrue(exportRes.isSuccess)
        val (_, json) = exportRes.getOrThrow()
        assertTrue(backupRepo.verifyBackupJson(json).isSuccess)
        assertTrue(backupRepo.verifyBackupJson(json.replace("Miniket Rice 25kg", "Tampered")).isFailure)

        db.clearAllTables()
        assertTrue(shopRepo.productsFlow.first().isEmpty())
        val restoreRes = backupRepo.restoreFromBackupJson(json)
        assertTrue(restoreRes.isSuccess)
        assertEquals("Miniket Rice 25kg", shopRepo.productsFlow.first().first().name)
        assertEquals(1500.0, shopRepo.customersFlow.first().first().remainingBalance, 0.001)
    }

    @Test
    fun `voice accounting parses Bengali and English entries accurately`() {
        val saleBn = VoiceAccountingParser.parse("আজ ৫০০ টাকা বিক্রি হয়েছে")
        assertEquals(VoiceTransactionType.SALE, saleBn.type)
        assertEquals(500.0, saleBn.amount, 0.001)

        val collectBn = VoiceAccountingParser.parse("করিম ৫০০ টাকা পরিশোধ করেছে")
        assertEquals(VoiceTransactionType.COLLECTION, collectBn.type)
        assertEquals(500.0, collectBn.amount, 0.001)
        assertTrue(collectBn.partyOrItemName.contains("করিম"))

        val expenseEn = VoiceAccountingParser.parse("Shop rent expense 4500 taka")
        assertEquals(VoiceTransactionType.EXPENSE, expenseEn.type)
        assertEquals(4500.0, expenseEn.amount, 0.001)
    }

    @Test
    fun `ean13 check digit and barcode bitmap generation work offline`() {
        val ean = BarcodeUtils.generateUniqueEan13()
        assertEquals(13, ean.length)
        assertTrue(ean.all { it.isDigit() })
        val bmp = BarcodeUtils.generateBarcodeBitmap(ean)
        assertNotNull(bmp)
        assertFalse(SecurityUtils.sha256(ean).isBlank())
    }

    @Test
    fun `auto local backup prevents duplicates and cloud snapshot restores full data`() = runBlocking {
        // Empty database should skip auto backup
        assertFalse(backupRepo.maybeRunAutoLocalBackup(context, minIntervalMillis = 0L))
        assertEquals(0, db.operationsDao().getBackupsOnce().size)

        val now = System.currentTimeMillis()
        shopRepo.saveProduct(
            ProductEntity(
                id = "prod_cloud_1",
                name = "Soybean Oil 5L",
                code = "SO5",
                barcode = "8901234567890",
                categoryName = "Oil",
                brand = "Hakim",
                purchasePrice = 800.0,
                sellingPrice = 920.0,
                wholesalePrice = 890.0,
                quantity = 20.0,
                minStock = 5.0,
                unit = "btl",
                createdAt = now,
                updatedAt = now,
            ),
            isNew = true,
        )
        shopRepo.saveCustomer(
            CustomerEntity(
                id = "cust_cloud_1",
                name = "Rahim Traders",
                phone = "01733333333",
                address = "Uttara",
                previousBalance = 1200.0,
                createdAt = now,
                updatedAt = now,
            ),
            isNew = true,
        )

        // First auto backup runs
        assertTrue(backupRepo.maybeRunAutoLocalBackup(context, minIntervalMillis = 0L))
        assertEquals(1, db.operationsDao().getBackupsOnce().size)

        // Identical data skips duplicate auto backup
        assertFalse(backupRepo.maybeRunAutoLocalBackup(context, minIntervalMillis = 0L))
        assertEquals(1, db.operationsDao().getBackupsOnce().size)

        // Cloud payload contains full tables & restores cleanly after wipe
        val (count, checksum, pair) = backupRepo.buildCloudBackupPayload()
        assertTrue(count >= 2)
        assertTrue(checksum.isNotBlank())
        val snapshot = pair.second
        assertTrue(snapshot.containsKey("products"))
        assertTrue(snapshot.containsKey("customers"))
        assertTrue(snapshot.containsKey("categories"))
        assertTrue(snapshot.containsKey("warranties"))

        db.clearAllTables()
        assertTrue(shopRepo.productsFlow.first().isEmpty())

        val cloudRestore = backupRepo.restoreFromCloudSnapshot(snapshot)
        assertTrue(cloudRestore.isSuccess)
        assertEquals("Soybean Oil 5L", shopRepo.productsFlow.first().first().name)
        assertEquals(1200.0, shopRepo.customersFlow.first().first().remainingBalance, 0.001)
    }
}
