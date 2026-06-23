package com.opay.daily

import com.opay.daily.data.AppSettingsEntity
import com.opay.daily.data.AppSnapshot
import com.opay.daily.data.BalanceMovementEntity
import com.opay.daily.data.CreditCollectionEntity
import com.opay.daily.data.CustomerEntity
import com.opay.daily.data.SaleEntity
import com.opay.daily.domain.buildUiState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CalculationTest {
    @Test
    fun importedWorkbookBalancesMatchJune22Opening() {
        val snapshot = AppSnapshot(
            settings = AppSettingsEntity(
                openingDate = "2026-06-20",
                openingCash = 314.0,
                openingMachine = 1350.8,
                openingCredit = 280.0,
            ),
            customers = listOf(
                CustomerEntity(1, 1, "زيكا", 0.0),
                CustomerEntity(2, 2, "زكريا", 105.0),
                CustomerEntity(3, 3, "رصيد سابق غير موزع", 175.0),
            ),
            sales = listOf(
                SaleEntity(1, "2026-06-20", "كارت", "نقدي", 100.0, 100.0),
                SaleEntity(2, "2026-06-20", "كارت", "نقدي", 19.0, 20.0),
                SaleEntity(3, "2026-06-20", "كارت", "نقدي", 30.0, 30.0),
                SaleEntity(4, "2026-06-21", "كارت", "نقدي", 22.5, 25.0),
            ),
            collections = listOf(CreditCollectionEntity(1, "2026-06-20", 2, 35.0)),
            movements = listOf(
                BalanceMovementEntity(1, "2026-06-20", "عمولة", 1.66),
                BalanceMovementEntity(2, "2026-06-21", "صيانة", 6.0),
                BalanceMovementEntity(3, "2026-06-21", "عمولة", 0.73),
            ),
            closes = emptyList(),
        )

        val state = buildUiState(snapshot, LocalDate.of(2026, 6, 22))
        assertEquals(524.0, state.daySummary.openingCash, 0.001)
        assertEquals(1175.69, state.daySummary.openingMachine, 0.001)
        assertEquals(245.0, state.daySummary.openingCredit, 0.001)
    }
}
