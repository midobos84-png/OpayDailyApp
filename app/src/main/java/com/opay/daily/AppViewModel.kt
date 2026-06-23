package com.opay.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.opay.daily.data.AppRepository
import com.opay.daily.data.AppSettingsEntity
import com.opay.daily.data.BalanceMovementEntity
import com.opay.daily.data.CreditCollectionEntity
import com.opay.daily.data.CustomerEntity
import com.opay.daily.data.DailyCloseEntity
import com.opay.daily.data.SaleEntity
import com.opay.daily.domain.AppUiState
import com.opay.daily.domain.buildUiState
import com.opay.daily.domain.isoFormatter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(private val repository: AppRepository) : ViewModel() {
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    val state: StateFlow<AppUiState> = combine(
        repository.snapshot,
        selectedDate,
    ) { snapshot, date -> buildUiState(snapshot, date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    fun previousDay() { selectedDate.value = selectedDate.value.minusDays(1) }
    fun nextDay() { selectedDate.value = selectedDate.value.plusDays(1) }
    fun selectDate(date: LocalDate) { selectedDate.value = date }

    fun addSale(
        customerOrService: String,
        paymentType: String,
        cost: Double,
        salePrice: Double,
        customerPayment: Double,
        notes: String,
    ) = runAction("تم حفظ عملية البيع") {
        require(customerOrService.isNotBlank()) { "اكتب اسم العميل أو الخدمة" }
        require(cost >= 0 && salePrice >= 0) { "القيم يجب أن تكون موجبة" }
        require(salePrice >= cost) { "سعر البيع أقل من التكلفة" }
        if (paymentType != "نقدي") {
            require(state.value.customers.any { it.name.trim() == customerOrService.trim() }) {
                "في البيع الآجل أو الجزئي اختر العميل من قائمة العملاء"
            }
        }
        if (paymentType == "جزئي") {
            require(customerPayment in 0.0..salePrice) { "دفعة العميل غير صحيحة" }
        }
        repository.addSale(
            SaleEntity(
                date = selectedDate.value.format(isoFormatter),
                customerOrService = customerOrService.trim(),
                paymentType = paymentType,
                cost = cost,
                salePrice = salePrice,
                customerPayment = customerPayment,
                notes = notes.trim(),
            )
        )
    }

    fun deleteSale(sale: SaleEntity) = runAction("تم حذف عملية البيع") {
        repository.deleteSale(sale)
    }

    fun addCustomer(code: Int?, name: String, openingBalance: Double, notes: String) =
        runAction("تمت إضافة العميل") {
            require(name.isNotBlank()) { "اكتب اسم العميل" }
            repository.addCustomer(
                CustomerEntity(
                    code = code,
                    name = name.trim(),
                    openingBalance = openingBalance,
                    notes = notes.trim(),
                )
            )
        }

    fun deleteCustomer(customer: CustomerEntity) = runAction("تم حذف العميل") {
        require(customer.openingBalance == 0.0 &&
            state.value.sales.none { it.customerOrService.trim() == customer.name.trim() } &&
            state.value.collections.none { it.customerId == customer.id }) {
            "لا يمكن حذف عميل لديه رصيد افتتاحي أو عمليات محفوظة"
        }
        repository.deleteCustomer(customer)
    }

    fun addCollection(customerId: Long, amount: Double, notes: String) =
        runAction("تم تسجيل التحصيل") {
            require(customerId > 0) { "اختر العميل" }
            require(amount > 0) { "أدخل مبلغًا صحيحًا" }
            val currentBalance = state.value.customerBalances
                .firstOrNull { it.customer.id == customerId }?.currentBalance ?: 0.0
            require(amount <= currentBalance + 0.001) { "الدفعة أكبر من رصيد العميل الحالي" }
            repository.addCollection(
                CreditCollectionEntity(
                    date = selectedDate.value.format(isoFormatter),
                    customerId = customerId,
                    amount = amount,
                    notes = notes.trim(),
                )
            )
        }

    fun deleteCollection(collection: CreditCollectionEntity) = runAction("تم حذف التحصيل") {
        repository.deleteCollection(collection)
    }

    fun addMovement(type: String, amount: Double, notes: String) =
        runAction("تم تسجيل حركة الرصيد") {
            require(type.isNotBlank()) { "اختر نوع الحركة" }
            require(amount > 0) { "أدخل مبلغًا صحيحًا" }
            repository.addMovement(
                BalanceMovementEntity(
                    date = selectedDate.value.format(isoFormatter),
                    type = type,
                    amount = amount,
                    notes = notes.trim(),
                )
            )
        }

    fun deleteMovement(movement: BalanceMovementEntity) = runAction("تم حذف حركة الرصيد") {
        repository.deleteMovement(movement)
    }

    fun closeDay(actualCash: Double, actualMachine: Double, notes: String) =
        runAction("تم إقفال اليوم") {
            require(actualCash >= 0 && actualMachine >= 0) { "أدخل أرصدة فعلية صحيحة" }
            val existing = state.value.closes.firstOrNull {
                it.date == selectedDate.value.format(isoFormatter)
            }
            repository.saveClose(
                DailyCloseEntity(
                    id = existing?.id ?: 0,
                    date = selectedDate.value.format(isoFormatter),
                    actualCash = actualCash,
                    actualMachine = actualMachine,
                    notes = notes.trim(),
                )
            )
        }

    fun deleteClose(close: DailyCloseEntity) = runAction("تم إلغاء إقفال اليوم") {
        repository.deleteClose(close)
    }

    fun saveSettings(
        openingDate: LocalDate,
        openingCash: Double,
        openingMachine: Double,
        openingCredit: Double,
    ) = runAction("تم حفظ الأرصدة الافتتاحية") {
        repository.saveSettings(
            AppSettingsEntity(
                openingDate = openingDate.format(isoFormatter),
                openingCash = openingCash,
                openingMachine = openingMachine,
                openingCredit = openingCredit,
            )
        )
    }

    private fun runAction(success: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _messages.emit(success) }
                .onFailure { _messages.emit(it.message ?: "حدث خطأ غير متوقع") }
        }
    }

    class Factory(private val repository: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repository) as T
        }
    }
}
