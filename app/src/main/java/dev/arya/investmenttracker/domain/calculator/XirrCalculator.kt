package dev.arya.investmenttracker.domain.calculator

import dev.arya.investmenttracker.domain.model.MetricValue
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow

data class DatedCashFlow(
    val date: LocalDate,
    val amountPaise: Long // Negative = money invested/outflow, Positive = withdrawal/dividend/terminal value
)

object XirrCalculator {

    private const val MAX_NEWTON_ITERATIONS = 60
    private const val MAX_BISECTION_ITERATIONS = 80
    private const val TOLERANCE = 1e-7

    fun calculatePercent(cashFlows: List<DatedCashFlow>): MetricValue<BigDecimal> {
        val nonZero = cashFlows.filter { it.amountPaise != 0L }
        if (nonZero.size < 2) {
            return MetricValue.InsufficientData("At least two dated cash flows are required for XIRR")
        }

        val hasNegative = nonZero.any { it.amountPaise < 0L }
        val hasPositive = nonZero.any { it.amountPaise > 0L }
        if (!hasNegative || !hasPositive) {
            return MetricValue.InsufficientData("XIRR requires both outflow and inflow/terminal valuation")
        }

        val sorted = nonZero.sortedBy { it.date }
        val startDate = sorted.first().date
        val endDate = sorted.last().date
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate)
        if (totalDays < 1L) {
            return MetricValue.InsufficientData("XIRR requires cash flows spanning at least 1 day")
        }

        val yearsAndAmounts = sorted.map { flow ->
            val years = ChronoUnit.DAYS.between(startDate, flow.date).toDouble() / 365.0
            years to (flow.amountPaise.toDouble() / 100.0)
        }

        fun npv(rate: Double): Double {
            if (rate <= -1.0) return Double.POSITIVE_INFINITY
            var sum = 0.0
            for ((t, amt) in yearsAndAmounts) {
                sum += amt / (1.0 + rate).pow(t)
            }
            return sum
        }

        fun npvDerivative(rate: Double): Double {
            if (rate <= -1.0) return Double.NaN
            var deriv = 0.0
            for ((t, amt) in yearsAndAmounts) {
                if (t != 0.0) {
                    deriv -= t * amt / (1.0 + rate).pow(t + 1.0)
                }
            }
            return deriv
        }

        // Try Newton-Raphson first from a few sensible initial guesses
        for (guess in doubleArrayOf(0.12, 0.0, -0.1, 0.5)) {
            var r = guess
            var converged = false
            for (i in 0 until MAX_NEWTON_ITERATIONS) {
                val f = npv(r)
                if (!f.isFinite()) break
                if (abs(f) < TOLERANCE) {
                    converged = true
                    break
                }
                val df = npvDerivative(r)
                if (!df.isFinite() || abs(df) < 1e-12) break
                val next = r - f / df
                if (!next.isFinite() || next <= -0.9999 || next > 500.0) break
                if (abs(next - r) < TOLERANCE) {
                    r = next
                    converged = true
                    break
                }
                r = next
            }
            if (converged && r.isFinite() && r > -1.0 && r <= 100.0) {
                val pct = BigDecimal.valueOf(r * 100.0).setScale(2, RoundingMode.HALF_UP)
                return MetricValue.Available(pct)
            }
        }

        // Fallback: Bisection search across [-0.99, 50.0]
        var low = -0.99
        var high = 50.0
        var fLow = npv(low)
        var fHigh = npv(high)
        if (fLow.isFinite() && fHigh.isFinite() && fLow * fHigh <= 0.0) {
            for (i in 0 until MAX_BISECTION_ITERATIONS) {
                val mid = (low + high) / 2.0
                val fMid = npv(mid)
                if (!fMid.isFinite()) break
                if (abs(fMid) < TOLERANCE || (high - low) < TOLERANCE) {
                    val pct = BigDecimal.valueOf(mid * 100.0).setScale(2, RoundingMode.HALF_UP)
                    return MetricValue.Available(pct)
                }
                if (fLow * fMid <= 0.0) {
                    high = mid
                    fHigh = fMid
                } else {
                    low = mid
                    fLow = fMid
                }
            }
        }

        return MetricValue.InsufficientData("XIRR did not converge for the provided cash flows")
    }
}
