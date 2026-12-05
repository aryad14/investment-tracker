package dev.arya.investmenttracker

import dev.arya.investmenttracker.domain.calculator.DatedCashFlow
import dev.arya.investmenttracker.domain.calculator.XirrCalculator
import dev.arya.investmenttracker.domain.model.MetricValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class XirrCalculatorTest {

    @Test
    fun calculatePercent_computesAnnualReturnForOneYearLumpSum() {
        val start = LocalDate.of(2025, 1, 1)
        val end = start.plusDays(365)
        val result = XirrCalculator.calculatePercent(
            listOf(
                DatedCashFlow(start, -100_000_00L),
                DatedCashFlow(end, 112_000_00L)
            )
        )
        assertTrue(result is MetricValue.Available)
        val pct = (result as MetricValue.Available).value.toDouble()
        assertEquals(12.0, pct, 0.1)
    }

    @Test
    fun calculatePercent_handlesIrregularMultipleCashFlowsAndNegativeReturn() {
        val d0 = LocalDate.of(2025, 1, 1)
        val result = XirrCalculator.calculatePercent(
            listOf(
                DatedCashFlow(d0, -50_000_00L),
                DatedCashFlow(d0.plusDays(90), -50_000_00L),
                DatedCashFlow(d0.plusDays(180), 90_000_00L)
            )
        )
        assertTrue(result is MetricValue.Available)
        val pct = (result as MetricValue.Available).value.toDouble()
        assertTrue(pct < 0.0)
    }

    @Test
    fun calculatePercent_returnsInsufficientDataOnInvalidInputs() {
        val d0 = LocalDate.of(2026, 1, 1)
        val singleFlow = XirrCalculator.calculatePercent(listOf(DatedCashFlow(d0, -10_000_00L)))
        assertTrue(singleFlow is MetricValue.InsufficientData)

        val sameDay = XirrCalculator.calculatePercent(
            listOf(DatedCashFlow(d0, -10_000_00L), DatedCashFlow(d0, 12_000_00L))
        )
        assertTrue(sameDay is MetricValue.InsufficientData)

        val allNegative = XirrCalculator.calculatePercent(
            listOf(DatedCashFlow(d0, -10_000_00L), DatedCashFlow(d0.plusDays(30), -5_000_00L))
        )
        assertTrue(allNegative is MetricValue.InsufficientData)
    }
}
