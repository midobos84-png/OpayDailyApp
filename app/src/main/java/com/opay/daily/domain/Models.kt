package com.opay.daily.domain

import com.opay.daily.data.AppSettingsEntity
import com.opay.daily.data.AppSnapshot
import com.opay.daily.data.BalanceMovementEntity
import com.opay.daily.data.CreditCollectionEntity
import com.opay.daily.data.CustomerEntity
import com.opay.daily.data.DailyCloseEntity
import com.opay.daily.data.SaleEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("ar-EG"))

enum class PaymentType(val label: String) {
    CASH("نقدي"),
    CREDIT("آجل"),
    PARTIAL("جزئي");

    companion object {
        fun fromLabel(value: String): PaymentType = entries.firstOrNull { it.label == value } ?: CASH
    }
}

enum class MovementType(val label: String) {
    TOP_UP("شحن رصيد من المندوب"),
    COLLECTOR_PAYMENT("سداد للمحصل نقدي"),
    COMMISSION("عمولة"),
    MAINTENANCE("صيانة"),
    CASH_EXPENSE("مصروف نقدي"),
    CASH_DEPOSIT("إيداع/زيادة نقدية"),
    MACHINE_PLUS("تسوية ماكينة +"),
    MACHINE_MINUS("تسوية ماكينة -");

    companion object {
        fun fromLabel(value: String): MovementType = entries.firstOrNull { it.label == value } ?: COMMISSION
    }
}

data class CustomerBalance(
    val customer: CustomerEntity,
    val newCredit: Double,
    val collections: Double,
    val currentBalance: Double,
)

data class DaySummary(
    val date: LocalDate,
    val openingCash: Double = 0.0,
    val openingMachine: Double = 0.0,
    val openingCredit: Double = 0.0,
    val machineSalesCost: Double = 0.0,
    val totalSales: Double = 0.0,
    val profit: Double = 0.0,
    val cashFromSales: Double = 0.0,
    val newCredit: Double = 0.0,
    val creditCollections: Double = 0.0,
    val cashMovement: Double = 0.0,
    val machineMovement: Double = 0.0,
    val closingCash: Double = 0.0,
    val closingMachine: Double = 0.0,
    val closingCredit: Double = 0.0,
    val profitToDate: Double = 0.0,
    val actualCash: Double? = null,
    val actualMachine: Double? = null,
    val cashDifference: Double? = null,
    val machineDifference: Double? = null,
    val closeNotes: String = "",
)

data class AppUiState(
    val loading: Boolean = true,
    val selectedDate: LocalDate = LocalDate.now(),
    val settings: AppSettingsEntity? = null,
    val customers: List<CustomerEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val collections: List<CreditCollectionEntity> = emptyList(),
    val movements: List<BalanceMovementEntity> = emptyList(),
    val closes: List<DailyCloseEntity> = emptyList(),
    val todaySales: List<SaleEntity> = emptyList(),
    val todayCollections: List<CreditCollectionEntity> = emptyList(),
    val todayMovements: List<BalanceMovementEntity> = emptyList(),
    val daySummary: DaySummary = DaySummary(LocalDate.now()),
    val customerBalances: List<CustomerBalance> = emptyList(),
    val reportDays: List<DaySummary> = emptyList(),
)

fun SaleEntity.profit(): Double = salePrice - cost

fun SaleEntity.cashIn(): Double = when (PaymentType.fromLabel(paymentType)) {
    PaymentType.CASH -> salePrice
    PaymentType.CREDIT -> 0.0
    PaymentType.PARTIAL -> customerPayment.coerceAtLeast(0.0).coerceAtMost(salePrice)
}

fun SaleEntity.creditNew(): Double = (salePrice - cashIn()).coerceAtLeast(0.0)

fun BalanceMovementEntity.machineEffect(): Double = when (MovementType.fromLabel(type)) {
    MovementType.TOP_UP,
    MovementType.COMMISSION,
    MovementType.MACHINE_PLUS -> amount
    MovementType.MAINTENANCE,
    MovementType.MACHINE_MINUS -> -amount
    else -> 0.0
}

fun BalanceMovementEntity.cashEffect(): Double = when (MovementType.fromLabel(type)) {
    MovementType.COLLECTOR_PAYMENT,
    MovementType.CASH_EXPENSE -> -amount
    MovementType.CASH_DEPOSIT -> amount
    else -> 0.0
}

fun buildUiState(snapshot: AppSnapshot, selectedDate: LocalDate): AppUiState {
    val settings = snapshot.settings ?: return AppUiState(selectedDate = selectedDate)
    val selectedIso = selectedDate.format(isoFormatter)
    val day = calculateDay(snapshot, settings, selectedDate)
    val balances = calculateCustomerBalances(snapshot, selectedIso)
    val maxRecordDate = sequenceOf(
        snapshot.sales.map { it.date },
        snapshot.collections.map { it.date },
        snapshot.movements.map { it.date },
        snapshot.closes.map { it.date },
        listOf(selectedIso),
    ).flatten().maxOrNull()?.let(LocalDate::parse) ?: selectedDate
    val start = LocalDate.parse(settings.openingDate)
    val end = maxOf(maxRecordDate, selectedDate)
    val report = generateSequence(start) { current ->
        if (current.isBefore(end)) current.plusDays(1) else null
    }.take(366).map { calculateDay(snapshot, settings, it) }.toList().asReversed()

    return AppUiState(
        loading = false,
        selectedDate = selectedDate,
        settings = settings,
        customers = snapshot.customers,
        sales = snapshot.sales,
        collections = snapshot.collections,
        movements = snapshot.movements,
        closes = snapshot.closes,
        todaySales = snapshot.sales.filter { it.date == selectedIso },
        todayCollections = snapshot.collections.filter { it.date == selectedIso },
        todayMovements = snapshot.movements.filter { it.date == selectedIso },
        daySummary = day,
        customerBalances = balances,
        reportDays = report,
    )
}

private fun calculateCustomerBalances(snapshot: AppSnapshot, selectedIso: String): List<CustomerBalance> {
    return snapshot.customers.map { customer ->
        val credit = snapshot.sales
            .asSequence()
            .filter { it.date <= selectedIso && it.customerOrService.trim() == customer.name.trim() }
            .sumOf { it.creditNew() }
        val collections = snapshot.collections
            .asSequence()
            .filter { it.date <= selectedIso && it.customerId == customer.id }
            .sumOf { it.amount }
        CustomerBalance(
            customer = customer,
            newCredit = credit,
            collections = collections,
            currentBalance = customer.openingBalance + credit - collections,
        )
    }
}

private fun calculateDay(
    snapshot: AppSnapshot,
    settings: AppSettingsEntity,
    date: LocalDate,
): DaySummary {
    val iso = date.format(isoFormatter)
    val salesBefore = snapshot.sales.filter { it.date < iso }
    val collectionsBefore = snapshot.collections.filter { it.date < iso }
    val movementsBefore = snapshot.movements.filter { it.date < iso }

    val todaySales = snapshot.sales.filter { it.date == iso }
    val todayCollections = snapshot.collections.filter { it.date == iso }
    val todayMovements = snapshot.movements.filter { it.date == iso }

    val openingCash = settings.openingCash +
        salesBefore.sumOf { it.cashIn() } +
        collectionsBefore.sumOf { it.amount } +
        movementsBefore.sumOf { it.cashEffect() }
    val openingMachine = settings.openingMachine -
        salesBefore.sumOf { it.cost } +
        movementsBefore.sumOf { it.machineEffect() }
    val openingCredit = settings.openingCredit +
        salesBefore.sumOf { it.creditNew() } -
        collectionsBefore.sumOf { it.amount }

    val machineSalesCost = todaySales.sumOf { it.cost }
    val totalSales = todaySales.sumOf { it.salePrice }
    val profit = todaySales.sumOf { it.profit() }
    val cashFromSales = todaySales.sumOf { it.cashIn() }
    val newCredit = todaySales.sumOf { it.creditNew() }
    val collectionAmount = todayCollections.sumOf { it.amount }
    val cashMovement = todayMovements.sumOf { it.cashEffect() }
    val machineMovement = todayMovements.sumOf { it.machineEffect() }
    val close = snapshot.closes.firstOrNull { it.date == iso }

    val closingCash = openingCash + cashFromSales + collectionAmount + cashMovement
    val closingMachine = openingMachine - machineSalesCost + machineMovement
    val closingCredit = openingCredit + newCredit - collectionAmount

    return DaySummary(
        date = date,
        openingCash = openingCash,
        openingMachine = openingMachine,
        openingCredit = openingCredit,
        machineSalesCost = machineSalesCost,
        totalSales = totalSales,
        profit = profit,
        cashFromSales = cashFromSales,
        newCredit = newCredit,
        creditCollections = collectionAmount,
        cashMovement = cashMovement,
        machineMovement = machineMovement,
        closingCash = closingCash,
        closingMachine = closingMachine,
        closingCredit = closingCredit,
        profitToDate = snapshot.sales.filter { it.date <= iso }.sumOf { it.profit() },
        actualCash = close?.actualCash,
        actualMachine = close?.actualMachine,
        cashDifference = close?.actualCash?.minus(closingCash),
        machineDifference = close?.actualMachine?.minus(closingMachine),
        closeNotes = close?.notes.orEmpty(),
    )
}
