package com.opay.daily.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opay.daily.AppViewModel
import com.opay.daily.data.AppSettingsEntity
import com.opay.daily.data.BalanceMovementEntity
import com.opay.daily.data.CreditCollectionEntity
import com.opay.daily.data.CustomerEntity
import com.opay.daily.data.DailyCloseEntity
import com.opay.daily.data.SaleEntity
import com.opay.daily.domain.AppUiState
import com.opay.daily.domain.CustomerBalance
import com.opay.daily.domain.MovementType
import com.opay.daily.domain.PaymentType
import com.opay.daily.domain.cashEffect
import com.opay.daily.domain.creditNew
import com.opay.daily.domain.displayFormatter
import com.opay.daily.domain.machineEffect
import com.opay.daily.domain.profit
import java.time.LocalDate

private enum class AppTab(val title: String, val marker: String) {
    DASHBOARD("اليوم", "●"),
    SALES("المبيعات", "▣"),
    CUSTOMERS("الآجل", "◆"),
    MOVEMENTS("الحركات", "↕"),
    REPORTS("التقارير", "≡"),
}

@Composable
fun OpayApp(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableStateOf(AppTab.DASHBOARD) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            Surface(modifier = Modifier.statusBarsPadding(), color = MaterialTheme.colorScheme.primary, shadowElevation = 5.dp) {
                Text(
                    text = "أوباي اليومي",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == tab,
                        onClick = { tab = item },
                        icon = { Text(item.marker, fontWeight = FontWeight.Bold) },
                        label = { Text(item.title) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            when (tab) {
                AppTab.DASHBOARD -> DashboardScreen(state, viewModel, padding)
                AppTab.SALES -> SalesScreen(state, viewModel, padding)
                AppTab.CUSTOMERS -> CustomersScreen(state, viewModel, padding)
                AppTab.MOVEMENTS -> MovementsScreen(state, viewModel, padding)
                AppTab.REPORTS -> ReportsScreen(state, viewModel, padding)
            }
        }
    }
}

@Composable
private fun DashboardScreen(state: AppUiState, vm: AppViewModel, padding: PaddingValues) {
    var saleDialog by remember { mutableStateOf(false) }
    var collectionDialog by remember { mutableStateOf(false) }
    var movementDialog by remember { mutableStateOf(false) }
    var closeDialog by remember { mutableStateOf(false) }
    var settingsDialog by remember { mutableStateOf(false) }
    val s = state.daySummary
    val close = state.closes.firstOrNull { it.date == state.selectedDate.toString() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            DateSelector(
                displayDate = state.selectedDate.format(displayFormatter),
                onPrevious = vm::previousDay,
                onNext = vm::nextDay,
            )
        }
        item { SectionTitle("أرصدة بداية اليوم") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("النقدية", money(s.openingCash), Modifier.weight(1f))
                SummaryTile("الماكينة", money(s.openingMachine), Modifier.weight(1f))
                SummaryTile("الآجل", money(s.openingCredit), Modifier.weight(1f))
            }
        }
        item { SectionTitle("حركة اليوم") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("إجمالي البيع", money(s.totalSales), Modifier.weight(1f))
                    SummaryTile("ربح اليوم", money(s.profit), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("نقد داخل", money(s.cashFromSales + s.creditCollections), Modifier.weight(1f))
                    SummaryTile("آجل جديد", money(s.newCredit), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("حركة نقدية", money(s.cashMovement), Modifier.weight(1f), s.cashMovement < 0)
                    SummaryTile("حركة ماكينة", money(s.machineMovement), Modifier.weight(1f), s.machineMovement < 0)
                }
            }
        }
        item { SectionTitle("أرصدة نهاية اليوم") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("النقدية", money(s.closingCash), Modifier.weight(1f))
                SummaryTile("الماكينة", money(s.closingMachine), Modifier.weight(1f))
                SummaryTile("الآجل", money(s.closingCredit), Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2F8))) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("إجراءات سريعة", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { saleDialog = true }, modifier = Modifier.weight(1f)) { Text("عملية بيع") }
                        Button(onClick = { collectionDialog = true }, modifier = Modifier.weight(1f)) { Text("تحصيل آجل") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { movementDialog = true }, modifier = Modifier.weight(1f)) { Text("حركة رصيد") }
                        OutlinedButton(onClick = { closeDialog = true }, modifier = Modifier.weight(1f)) { Text(if (close == null) "إقفال اليوم" else "تعديل الإقفال") }
                    }
                }
            }
        }
        item {
            SectionTitle("الجرد الفعلي")
        }
        item {
            if (close == null) {
                DataCard("اليوم غير مقفل", listOf("أدخل النقدية والماكينة الفعلية في نهاية اليوم."))
            } else {
                DataCard(
                    title = "تم إقفال اليوم",
                    lines = listOf(
                        "النقدية الفعلية: ${money(close.actualCash)} — الفرق: ${money(s.cashDifference ?: 0.0)}",
                        "الماكينة الفعلية: ${money(close.actualMachine)} — الفرق: ${money(s.machineDifference ?: 0.0)}",
                        close.notes,
                    ),
                    amount = if (kotlin.math.abs((s.cashDifference ?: 0.0)) < 0.01 && kotlin.math.abs((s.machineDifference ?: 0.0)) < 0.01) "مطابق" else "يوجد فرق",
                    amountIsNegative = kotlin.math.abs((s.cashDifference ?: 0.0)) >= 0.01 || kotlin.math.abs((s.machineDifference ?: 0.0)) >= 0.01,
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("آخر عمليات اليوم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { settingsDialog = true }) { Text("الأرصدة الافتتاحية") }
            }
        }
        if (state.todaySales.isEmpty()) {
            item { DataCard("لا توجد مبيعات", listOf("ابدأ بإضافة أول عملية بيع لهذا اليوم.")) }
        } else {
            items(state.todaySales.take(5), key = { it.id }) { sale ->
                SaleCard(sale, null)
            }
        }
    }

    if (saleDialog) SaleDialog(state, onDismiss = { saleDialog = false }, onSave = { name, type, cost, price, paid, notes ->
        vm.addSale(name, type, cost, price, paid, notes)
        saleDialog = false
    })
    if (collectionDialog) CollectionDialog(state, onDismiss = { collectionDialog = false }, onSave = { customer, amount, notes ->
        vm.addCollection(customer.id, amount, notes)
        collectionDialog = false
    })
    if (movementDialog) MovementDialog(onDismiss = { movementDialog = false }, onSave = { type, amount, notes ->
        vm.addMovement(type, amount, notes)
        movementDialog = false
    })
    if (closeDialog) CloseDayDialog(state, close, onDismiss = { closeDialog = false }, onSave = { cash, machine, notes ->
        vm.closeDay(cash, machine, notes)
        closeDialog = false
    })
    if (settingsDialog && state.settings != null) SettingsDialog(state.settings, onDismiss = { settingsDialog = false }, onSave = { date, cash, machine, credit ->
        vm.saveSettings(date, cash, machine, credit)
        settingsDialog = false
    })
}

@Composable
private fun SalesScreen(state: AppUiState, vm: AppViewModel, padding: PaddingValues) {
    var addDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<SaleEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { DateSelector(state.selectedDate.format(displayFormatter), vm::previousDay, vm::nextDay) }
        item { SectionTitle("مبيعات اليوم", "إضافة عملية") { addDialog = true } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("إجمالي البيع", money(state.daySummary.totalSales), Modifier.weight(1f))
                SummaryTile("الربح", money(state.daySummary.profit), Modifier.weight(1f))
                SummaryTile("آجل جديد", money(state.daySummary.newCredit), Modifier.weight(1f))
            }
        }
        if (state.todaySales.isEmpty()) {
            item { DataCard("لا توجد مبيعات", listOf("لم تسجل عمليات في هذا التاريخ.")) }
        } else {
            items(state.todaySales, key = { it.id }) { sale ->
                SaleCard(sale) { deleteTarget = sale }
            }
        }
    }

    if (addDialog) SaleDialog(state, onDismiss = { addDialog = false }, onSave = { name, type, cost, price, paid, notes ->
        vm.addSale(name, type, cost, price, paid, notes)
        addDialog = false
    })
    ConfirmDeleteDialog(
        visible = deleteTarget != null,
        title = "حذف عملية البيع؟",
        onConfirm = {
            deleteTarget?.let(vm::deleteSale)
            deleteTarget = null
        },
        onDismiss = { deleteTarget = null },
    )
}

@Composable
private fun CustomersScreen(state: AppUiState, vm: AppViewModel, padding: PaddingValues) {
    var addCustomer by remember { mutableStateOf(false) }
    var collectionFor by remember { mutableStateOf<CustomerEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { DateSelector(state.selectedDate.format(displayFormatter), vm::previousDay, vm::nextDay) }
        item { SectionTitle("العملاء الآجل", "إضافة عميل") { addCustomer = true } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("إجمالي الآجل", money(state.customerBalances.sumOf { it.currentBalance }), Modifier.weight(1f))
                SummaryTile("عملاء عليهم رصيد", state.customerBalances.count { it.currentBalance > 0.009 }.toString(), Modifier.weight(1f))
            }
        }
        items(state.customerBalances, key = { it.customer.id }) { item ->
            CustomerCard(
                balance = item,
                onCollection = { collectionFor = item.customer },
                onDelete = { deleteTarget = item.customer },
            )
        }
    }

    if (addCustomer) CustomerDialog(onDismiss = { addCustomer = false }, onSave = { code, name, opening, notes ->
        vm.addCustomer(code, name, opening, notes)
        addCustomer = false
    })
    collectionFor?.let { customer ->
        CollectionDialog(state, preselected = customer, onDismiss = { collectionFor = null }, onSave = { selected, amount, notes ->
            vm.addCollection(selected.id, amount, notes)
            collectionFor = null
        })
    }
    ConfirmDeleteDialog(
        visible = deleteTarget != null,
        title = "حذف العميل؟",
        onConfirm = {
            deleteTarget?.let(vm::deleteCustomer)
            deleteTarget = null
        },
        onDismiss = { deleteTarget = null },
    )
}

@Composable
private fun MovementsScreen(state: AppUiState, vm: AppViewModel, padding: PaddingValues) {
    var addCollection by remember { mutableStateOf(false) }
    var addMovement by remember { mutableStateOf(false) }
    var deleteCollection by remember { mutableStateOf<CreditCollectionEntity?>(null) }
    var deleteMovement by remember { mutableStateOf<BalanceMovementEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { DateSelector(state.selectedDate.format(displayFormatter), vm::previousDay, vm::nextDay) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { addCollection = true }, modifier = Modifier.weight(1f)) { Text("تحصيل آجل") }
                Button(onClick = { addMovement = true }, modifier = Modifier.weight(1f)) { Text("حركة رصيد") }
            }
        }
        item { SectionTitle("تحصيلات الآجل") }
        if (state.todayCollections.isEmpty()) {
            item { DataCard("لا توجد تحصيلات", listOf("لا توجد دفعات آجل في هذا التاريخ.")) }
        } else {
            items(state.todayCollections, key = { it.id }) { collection ->
                val name = state.customers.firstOrNull { it.id == collection.customerId }?.name ?: "عميل محذوف"
                DataCard(
                    title = name,
                    lines = listOf(collection.notes),
                    amount = money(collection.amount),
                    onDelete = { deleteCollection = collection },
                )
            }
        }
        item { SectionTitle("حركات الرصيد والمصاريف") }
        if (state.todayMovements.isEmpty()) {
            item { DataCard("لا توجد حركات", listOf("لا توجد مصروفات أو عمولات أو شحن رصيد.")) }
        } else {
            items(state.todayMovements, key = { it.id }) { movement ->
                val effect = movement.machineEffect() + movement.cashEffect()
                DataCard(
                    title = movement.type,
                    lines = listOf(movement.notes),
                    amount = money(effect),
                    amountIsNegative = effect < 0,
                    onDelete = { deleteMovement = movement },
                )
            }
        }
    }

    if (addCollection) CollectionDialog(state, onDismiss = { addCollection = false }, onSave = { customer, amount, notes ->
        vm.addCollection(customer.id, amount, notes)
        addCollection = false
    })
    if (addMovement) MovementDialog(onDismiss = { addMovement = false }, onSave = { type, amount, notes ->
        vm.addMovement(type, amount, notes)
        addMovement = false
    })
    ConfirmDeleteDialog(
        visible = deleteCollection != null,
        title = "حذف التحصيل؟",
        onConfirm = {
            deleteCollection?.let(vm::deleteCollection)
            deleteCollection = null
        },
        onDismiss = { deleteCollection = null },
    )
    ConfirmDeleteDialog(
        visible = deleteMovement != null,
        title = "حذف حركة الرصيد؟",
        onConfirm = {
            deleteMovement?.let(vm::deleteMovement)
            deleteMovement = null
        },
        onDismiss = { deleteMovement = null },
    )
}

@Composable
private fun ReportsScreen(state: AppUiState, vm: AppViewModel, padding: PaddingValues) {
    var settingsDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SectionTitle("ملخص الأيام", "الإعدادات") { settingsDialog = true } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("إجمالي الربح", money(state.sales.sumOf { it.profit() }), Modifier.weight(1f))
                SummaryTile("إجمالي المبيعات", money(state.sales.sumOf { it.salePrice }), Modifier.weight(1f))
            }
        }
        items(state.reportDays, key = { it.date.toString() }) { day ->
            val hasDifference = kotlin.math.abs(day.cashDifference ?: 0.0) >= 0.01 || kotlin.math.abs(day.machineDifference ?: 0.0) >= 0.01
            DataCard(
                title = day.date.format(displayFormatter),
                lines = listOf(
                    "المبيعات: ${money(day.totalSales)} — الربح: ${money(day.profit)}",
                    "آخر اليوم: نقدية ${money(day.closingCash)} — ماكينة ${money(day.closingMachine)} — آجل ${money(day.closingCredit)}",
                    if (day.actualCash == null) "لم يتم إقفال اليوم" else "فرق النقدية: ${money(day.cashDifference ?: 0.0)} — فرق الماكينة: ${money(day.machineDifference ?: 0.0)}",
                    day.closeNotes,
                ),
                amount = if (hasDifference) "يوجد فرق" else if (day.actualCash != null) "مطابق" else null,
                amountIsNegative = hasDifference,
                trailingAction = {
                    TextButton(onClick = { vm.selectDate(day.date) }) { Text("فتح اليوم") }
                },
            )
        }
    }
    if (settingsDialog && state.settings != null) SettingsDialog(state.settings, onDismiss = { settingsDialog = false }, onSave = { date, cash, machine, credit ->
        vm.saveSettings(date, cash, machine, credit)
        settingsDialog = false
    })
}

@Composable
private fun SaleCard(sale: SaleEntity, onDelete: (() -> Unit)?) {
    DataCard(
        title = sale.customerOrService,
        lines = listOf(
            "السداد: ${sale.paymentType}",
            "التكلفة: ${money(sale.cost)} — سعر البيع: ${money(sale.salePrice)}",
            "النقد الداخل: ${money(sale.salePrice - sale.creditNew())} — الآجل: ${money(sale.creditNew())}",
            sale.notes,
        ),
        amount = "ربح ${money(sale.profit())}",
        onDelete = onDelete,
    )
}

@Composable
private fun CustomerCard(balance: CustomerBalance, onCollection: () -> Unit, onDelete: () -> Unit) {
    DataCard(
        title = balance.customer.name,
        lines = listOf(
            "رصيد افتتاحي: ${money(balance.customer.openingBalance)}",
            "آجل جديد: ${money(balance.newCredit)} — تحصيلات: ${money(balance.collections)}",
            balance.customer.notes,
        ),
        amount = money(balance.currentBalance),
        amountIsNegative = balance.currentBalance < 0,
        onDelete = onDelete,
        trailingAction = {
            TextButton(onClick = onCollection) { Text("تسجيل دفعة") }
        },
    )
}

@Composable
private fun SaleDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, Double, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf(PaymentType.CASH.label) }
    var cost by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val customerNames = state.customers.map { it.name }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("عملية بيع جديدة") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("العميل أو الخدمة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (customerNames.isNotEmpty()) {
                    ChoiceField("اختيار سريع من العملاء", name, customerNames, { name = it })
                }
                ChoiceField("نوع السداد", payment, PaymentType.entries.map { it.label }, { payment = it })
                NumberField("القيمة قبل المكسب", cost, { cost = it }, Modifier.fillMaxWidth())
                NumberField("سعر البيع", price, { price = it }, Modifier.fillMaxWidth())
                if (payment == PaymentType.PARTIAL.label) {
                    NumberField("دفعة العميل", paid, { paid = it }, Modifier.fillMaxWidth())
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val c = cost.toDoubleOrNull() ?: -1.0
                val p = price.toDoubleOrNull() ?: -1.0
                val customerPaid = if (payment == PaymentType.PARTIAL.label) paid.toDoubleOrNull() ?: 0.0 else 0.0
                onSave(name, payment, c, p, customerPaid, notes)
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun CustomerDialog(
    onDismiss: () -> Unit,
    onSave: (Int?, String, Double, String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عميل آجل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("كود العميل", code, { code = it }, Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text("اسم العميل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                NumberField("الرصيد الافتتاحي", opening, { opening = it }, Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(code.toIntOrNull(), name, opening.toDoubleOrNull() ?: 0.0, notes) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun CollectionDialog(
    state: AppUiState,
    preselected: CustomerEntity? = null,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity, Double, String) -> Unit,
) {
    var selectedName by remember(preselected) { mutableStateOf(preselected?.name.orEmpty()) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحصيل آجل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceField("العميل", selectedName, state.customers.map { it.name }, { selectedName = it })
                NumberField("دفعة اليوم", amount, { amount = it }, Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                state.customers.firstOrNull { it.name == selectedName }?.let {
                    onSave(it, amount.toDoubleOrNull() ?: -1.0, notes)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun MovementDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, String) -> Unit,
) {
    var type by remember { mutableStateOf(MovementType.COMMISSION.label) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حركة رصيد أو مصروف") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceField("نوع الحركة", type, MovementType.entries.map { it.label }, { type = it })
                NumberField("القيمة", amount, { amount = it }, Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("البيان أو الملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(type, amount.toDoubleOrNull() ?: -1.0, notes) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun CloseDayDialog(
    state: AppUiState,
    close: DailyCloseEntity?,
    onDismiss: () -> Unit,
    onSave: (Double, Double, String) -> Unit,
) {
    var cash by remember(close) { mutableStateOf(close?.actualCash?.toString() ?: state.daySummary.closingCash.toString()) }
    var machine by remember(close) { mutableStateOf(close?.actualMachine?.toString() ?: state.daySummary.closingMachine.toString()) }
    var notes by remember(close) { mutableStateOf(close?.notes.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إقفال اليوم") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الرصيد المتوقع: نقدية ${money(state.daySummary.closingCash)} — ماكينة ${money(state.daySummary.closingMachine)}")
                NumberField("النقدية الفعلية", cash, { cash = it }, Modifier.fillMaxWidth())
                NumberField("رصيد الماكينة الفعلي", machine, { machine = it }, Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات الإقفال") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(cash.toDoubleOrNull() ?: -1.0, machine.toDoubleOrNull() ?: -1.0, notes) }) { Text("إقفال") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
private fun SettingsDialog(
    settings: AppSettingsEntity,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Double, Double, Double) -> Unit,
) {
    var date by remember { mutableStateOf(settings.openingDate) }
    var cash by remember { mutableStateOf(settings.openingCash.toString()) }
    var machine by remember { mutableStateOf(settings.openingMachine.toString()) }
    var credit by remember { mutableStateOf(settings.openingCredit.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الأرصدة الافتتاحية") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تعديل هذه القيم يعيد حساب كل الأيام.", color = MaterialTheme.colorScheme.error)
                OutlinedTextField(date, { date = it }, label = { Text("تاريخ البداية YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                NumberField("النقدية الافتتاحية", cash, { cash = it }, Modifier.fillMaxWidth())
                NumberField("رصيد الماكينة الافتتاحي", machine, { machine = it }, Modifier.fillMaxWidth())
                NumberField("إجمالي الآجل الافتتاحي", credit, { credit = it }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                runCatching { LocalDate.parse(date) }.getOrNull()?.let {
                    onSave(it, cash.toDoubleOrNull() ?: 0.0, machine.toDoubleOrNull() ?: 0.0, credit.toDoubleOrNull() ?: 0.0)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
