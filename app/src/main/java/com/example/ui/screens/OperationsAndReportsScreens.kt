package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.core.SecurityUtils
import com.example.data.local.EmployeeEntity
import com.example.data.local.WarrantyEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.PdfAndCsvGenerator

private enum class ReportKind(val titleEn: String, val titleBn: String) {
    SALES("Sales Report", "বিক্রয় রিপোর্ট"),
    PURCHASES("Purchase Report", "ক্রয় রিপোর্ট"),
    STOCK("Stock Report", "স্টক রিপোর্ট"),
    LOW_STOCK_EXPIRY("Low Stock & Expiry", "স্বল্প স্টক ও মেয়াদ"),
    CUSTOMER_DUE("Customer Due Report", "ক্রেতা বাকি রিপোর্ট"),
    SUPPLIER_DUE("Supplier Due Report", "সাপ্লায়ার বাকি রিপোর্ট"),
    CASHBOOK("Cashbook Report", "ক্যাশবুক রিপোর্ট"),
    EXPENSES("Expense Report", "খরচ রিপোর্ট"),
    PROFIT_LOSS("Profit & Loss Report", "লাভ-ক্ষতি রিপোর্ট"),
    RETURNS("Return & Exchange", "রিটার্ন ও এক্সচেঞ্জ"),
    SALARY("Salary Report", "বেতন রিপোর্ট"),
    WARRANTY("Warranty Report", "ওয়ারেন্টি রিপোর্ট"),
}

@Composable
fun ReportsScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current

    val sales by shopViewModel.sales.collectAsStateWithLifecycle()
    val purchases by shopViewModel.purchases.collectAsStateWithLifecycle()
    val products by shopViewModel.products.collectAsStateWithLifecycle()
    val customers by shopViewModel.customers.collectAsStateWithLifecycle()
    val suppliers by shopViewModel.suppliers.collectAsStateWithLifecycle()
    val cashbook by shopViewModel.cashbook.collectAsStateWithLifecycle()
    val expenses by shopViewModel.expenses.collectAsStateWithLifecycle()
    val returns by shopViewModel.returns.collectAsStateWithLifecycle()
    val salaries by shopViewModel.salaryPayments.collectAsStateWithLifecycle()
    val warranties by shopViewModel.warranties.collectAsStateWithLifecycle()

    var selectedReport by remember { mutableStateOf(ReportKind.SALES) }
    val now = System.currentTimeMillis()

    val (headers, rows, subtitle) = remember(
        selectedReport, sales, purchases, products, customers, suppliers,
        cashbook, expenses, returns, salaries, warranties
    ) {
        when (selectedReport) {
            ReportKind.SALES -> Triple(
                listOf("Date", "Invoice", "Customer", "Total", "Due"),
                sales.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.invoiceNo,
                        it.customerName,
                        Formatters.currency(it.totalAmount),
                        Formatters.currency(it.dueAmount),
                    )
                },
                "Total Sales: ${Formatters.currency(sales.sumOf { it.totalAmount })}",
            )
            ReportKind.PURCHASES -> Triple(
                listOf("Date", "Invoice", "Supplier", "Total", "Due"),
                purchases.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.invoiceNo,
                        it.supplierName,
                        Formatters.currency(it.totalAmount),
                        Formatters.currency(it.remainingDue),
                    )
                },
                "Total Purchases: ${Formatters.currency(purchases.sumOf { it.totalAmount })}",
            )
            ReportKind.STOCK -> Triple(
                listOf("Product", "Category", "Qty", "Buy", "Sell"),
                products.map {
                    listOf(
                        it.name,
                        it.categoryName,
                        "${Formatters.number(it.quantity)} ${it.unit}",
                        Formatters.currency(it.purchasePrice),
                        Formatters.currency(it.sellingPrice),
                    )
                },
                "Valuation: ${Formatters.currency(products.sumOf { it.quantity * it.purchasePrice })}",
            )
            ReportKind.LOW_STOCK_EXPIRY -> Triple(
                listOf("Product", "Qty", "Min", "Expiry", "Status"),
                products.filter {
                    it.quantity <= it.minStock || (it.expiryDate != null && it.expiryDate <= now + 30L * 86_400_000L)
                }.map { p ->
                    val status = when {
                        p.quantity <= 0.0 -> "OUT OF STOCK"
                        p.quantity <= p.minStock -> "LOW STOCK"
                        else -> "EXPIRING"
                    }
                    listOf(
                        p.name,
                        Formatters.number(p.quantity),
                        Formatters.number(p.minStock),
                        p.expiryDate?.let { Formatters.dateShort(it, "en") } ?: "-",
                        status,
                    )
                },
                "Stock & Expiry Alert Items",
            )
            ReportKind.CUSTOMER_DUE -> Triple(
                listOf("Customer", "Phone", "Purchased", "Paid", "Due"),
                customers.filter { it.remainingBalance > 0.0 }.map {
                    listOf(
                        it.name,
                        it.phone,
                        Formatters.currency(it.totalPurchases),
                        Formatters.currency(it.totalPayments),
                        Formatters.currency(it.remainingBalance),
                    )
                },
                "Total Customer Due: ${Formatters.currency(customers.sumOf { it.remainingBalance })}",
            )
            ReportKind.SUPPLIER_DUE -> Triple(
                listOf("Supplier", "Phone", "Purchased", "Paid", "Due"),
                suppliers.filter { it.remainingDue > 0.0 }.map {
                    listOf(
                        it.name,
                        it.phone,
                        Formatters.currency(it.totalPurchases),
                        Formatters.currency(it.totalPayments),
                        Formatters.currency(it.remainingDue),
                    )
                },
                "Total Supplier Due: ${Formatters.currency(suppliers.sumOf { it.remainingDue })}",
            )
            ReportKind.CASHBOOK -> Triple(
                listOf("Date", "Type", "Category", "Amount", "Note"),
                cashbook.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.type,
                        it.category,
                        Formatters.currency(it.amount),
                        it.description.take(22),
                    )
                },
                "Cash In: ${Formatters.currency(cashbook.filter { it.type == "CASH_IN" }.sumOf { it.amount })}",
            )
            ReportKind.EXPENSES -> Triple(
                listOf("Date", "Category", "Method", "Amount", "Note"),
                expenses.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.category,
                        it.paymentMethod,
                        Formatters.currency(it.amount),
                        it.description.take(22),
                    )
                },
                "Total Expenses: ${Formatters.currency(expenses.sumOf { it.amount })}",
            )
            ReportKind.PROFIT_LOSS -> {
                val pl = shopViewModel.computeProfitLoss(0L)
                Triple(
                    listOf("Metric", "Amount"),
                    listOf(
                        listOf("Sales Revenue", Formatters.currency(pl.salesRevenue)),
                        listOf("Cost of Goods Sold", Formatters.currency(pl.costOfGoodsSold)),
                        listOf("Discounts", Formatters.currency(pl.discounts)),
                        listOf("Returns", Formatters.currency(pl.returns)),
                        listOf("Gross Profit", Formatters.currency(pl.grossProfit)),
                        listOf("Operating Expenses", Formatters.currency(pl.operatingExpenses)),
                        listOf("Net Profit", Formatters.currency(pl.netProfit)),
                    ),
                    "All-Time Profit & Loss Statement",
                )
            }
            ReportKind.RETURNS -> Triple(
                listOf("Date", "Return#", "Product", "Type", "Refund"),
                returns.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.returnNo,
                        it.productName,
                        it.returnType,
                        Formatters.currency(it.refundAmount),
                    )
                },
                "Total Refunds: ${Formatters.currency(returns.sumOf { it.refundAmount })}",
            )
            ReportKind.SALARY -> Triple(
                listOf("Date", "Employee", "Month", "Paid", "Due"),
                salaries.map {
                    listOf(
                        Formatters.dateShort(it.date, "en"),
                        it.employeeName,
                        it.monthYear,
                        Formatters.currency(it.amountPaid),
                        Formatters.currency(it.salaryDueAfter),
                    )
                },
                "Total Salary Paid: ${Formatters.currency(salaries.sumOf { it.amountPaid })}",
            )
            ReportKind.WARRANTY -> Triple(
                listOf("Product", "Customer", "Invoice", "Expires", "Status"),
                warranties.map {
                    listOf(
                        it.productName,
                        it.customerName,
                        it.invoiceNo,
                        Formatters.dateShort(it.expirationDate, "en"),
                        it.status,
                    )
                },
                "Total Warranties: ${warranties.size}",
            )
        }
    }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.reportsTitle, onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportKind.entries) { kind ->
                        FilterChip(
                            selected = selectedReport == kind,
                            onClick = { selectedReport = kind },
                            label = { Text(if (strings.langCode == "bn") kind.titleBn else kind.titleEn) },
                        )
                    }
                }
            }

            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Text(
                        text = if (strings.langCode == "bn") selectedReport.titleBn else selectedReport.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = PdfAndCsvGenerator.generateTabularPdf(
                                    context = context,
                                    fileName = "hakim_${selectedReport.name.lowercase()}.pdf",
                                    title = selectedReport.titleEn,
                                    subtitle = subtitle,
                                    headers = headers,
                                    rows = rows,
                                )
                                PdfAndCsvGenerator.shareFile(context, file, "application/pdf", selectedReport.titleEn)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_report_pdf_btn"),
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = PdfAndCsvGenerator.generateTabularPdf(
                                    context = context,
                                    fileName = "hakim_${selectedReport.name.lowercase()}.pdf",
                                    title = selectedReport.titleEn,
                                    subtitle = subtitle,
                                    headers = headers,
                                    rows = rows,
                                )
                                PdfAndCsvGenerator.printPdfFile(context, file, selectedReport.titleEn)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Print")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = PdfAndCsvGenerator.generateCsvFile(
                                    context = context,
                                    fileName = "hakim_${selectedReport.name.lowercase()}.csv",
                                    headers = headers,
                                    rows = rows,
                                )
                                PdfAndCsvGenerator.shareFile(context, file, "text/csv", selectedReport.titleEn)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_report_csv_btn"),
                        ) {
                            Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                    }
                }
            }

            if (rows.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.Assessment, strings.noDataYet) }
            } else {
                items(rows.take(80)) { row ->
                    HakimCard {
                        Text(
                            text = row.firstOrNull().orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = row.drop(1).joinToString("  •  "),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeesScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val employees by shopViewModel.employees.collectAsStateWithLifecycle()
    val attendances by shopViewModel.attendances.collectAsStateWithLifecycle()
    val salaryPayments by shopViewModel.salaryPayments.collectAsStateWithLifecycle()
    val accounts by shopViewModel.bankAccounts.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var salaryTarget by remember { mutableStateOf<EmployeeEntity?>(null) }
    val todayKey = remember { Formatters.dayKey(System.currentTimeMillis()) }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.employeesTitle, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = hakimColors.royalRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_employee_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Employee")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (employees.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.Badge, strings.noDataYet) }
            } else {
                items(employees, key = { it.id }) { emp ->
                    val todayAtt = attendances.firstOrNull { it.employeeId == emp.id && it.dateStr == todayKey }
                    HakimCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${emp.role} • ${emp.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = Formatters.currency(emp.monthlySalary),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily),
                                color = hakimColors.navyBlue,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf("PRESENT", "ABSENT", "HALF_DAY").forEach { status ->
                                FilterChip(
                                    selected = todayAtt?.status == status,
                                    onClick = { shopViewModel.markAttendance(emp.id, todayKey, status) },
                                    label = { Text(status.take(4)) },
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(onClick = { salaryTarget = emp }) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pay")
                            }
                        }
                    }
                }
            }

            if (salaryPayments.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(strings.paymentHistory, style = MaterialTheme.typography.titleMedium)
                }
                items(salaryPayments.take(20), key = { it.id }) { sp ->
                    HakimCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("${sp.employeeName} (${sp.monthYear})", style = MaterialTheme.typography.titleSmall)
                                Text(Formatters.dateShort(sp.date, strings.langCode), style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.currency(sp.amountPaid), style = MaterialTheme.typography.titleSmall, color = hakimColors.success)
                                if (sp.salaryDueAfter > 0.0) {
                                    Text("Due: ${Formatters.currency(sp.salaryDueAfter)}", style = MaterialTheme.typography.labelSmall, color = hakimColors.royalRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("Salesman") }
        var salary by remember { mutableStateOf("") }
        var active by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.employeesTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role") }, singleLine = true)
                    OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Monthly Salary (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Active", modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            shopViewModel.saveEmployee(
                                EmployeeEntity(
                                    id = SecurityUtils.newId("emp"),
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    role = role.trim(),
                                    monthlySalary = salary.toDoubleOrNull() ?: 0.0,
                                    joinedDate = System.currentTimeMillis(),
                                    isActive = active,
                                )
                            )
                            showAddDialog = false
                        }
                    },
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) } },
        )
    }

    salaryTarget?.let { emp ->
        var monthYear by remember { mutableStateOf(Formatters.monthKey(System.currentTimeMillis())) }
        var amount by remember { mutableStateOf(emp.monthlySalary.toString()) }
        var note by remember { mutableStateOf("") }
        val cashAcc = accounts.firstOrNull { it.accountType == "CASH" } ?: accounts.firstOrNull()

        AlertDialog(
            onDismissRequest = { salaryTarget = null },
            title = { Text("Pay Salary: ${emp.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = monthYear, onValueChange = { monthYear = it }, label = { Text("Month (YYYY-MM)") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && cashAcc != null) {
                            shopViewModel.paySalary(emp, monthYear, amt, cashAcc.accountType, cashAcc.id, note)
                            salaryTarget = null
                        }
                    },
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { salaryTarget = null }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun WarrantyScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val warranties by shopViewModel.warranties.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var claimTarget by remember { mutableStateOf<WarrantyEntity?>(null) }
    val now = System.currentTimeMillis()

    val filtered = remember(warranties, tab, now) {
        when (tab) {
            1 -> warranties.filter { it.status == "ACTIVE" && it.expirationDate > now }
            2 -> warranties.filter { it.status == "CLAIMED" }
            3 -> warranties.filter { it.expirationDate <= now || it.status == "EXPIRED" }
            else -> warranties
        }
    }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.warrantyTitle, onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("All") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Active") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Claimed") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Expired") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item { EmptyListPlaceholder(Icons.Default.VerifiedUser, strings.noDataYet) }
                } else {
                    items(filtered, key = { it.id }) { w ->
                        val expired = w.expirationDate <= now
                        HakimCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.productName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${w.customerName} (${w.invoiceNo}) • ${w.warrantyMonths}m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "Expires: ${Formatters.dateShort(w.expirationDate, strings.langCode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (expired) hakimColors.royalRed else hakimColors.success,
                                    )
                                    if (w.claimNotes.isNotBlank()) {
                                        Text("Claim: ${w.claimNotes}", style = MaterialTheme.typography.bodySmall, color = hakimColors.navyBlue)
                                    }
                                }
                                if (w.status == "ACTIVE" && !expired) {
                                    OutlinedButton(onClick = { claimTarget = w }) {
                                        Text("Claim")
                                    }
                                } else {
                                    Text(
                                        text = if (expired && w.status == "ACTIVE") "EXPIRED" else w.status,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (w.status == "CLAIMED") hakimColors.warning else hakimColors.royalRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    claimTarget?.let { w ->
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { claimTarget = null },
            title = { Text("Warranty Claim: ${w.productName}") },
            text = {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Claim issue / service note") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.claimWarranty(w, notes.ifBlank { "Service claimed" })
                        claimTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                ) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { claimTarget = null }) { Text(strings.cancel) } },
        )
    }
}
