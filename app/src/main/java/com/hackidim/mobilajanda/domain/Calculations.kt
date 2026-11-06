package com.hackidim.mobilajanda.domain

/** Saf hesaplama katmanı: veritabanı ve Android bağımlılığı içermez. */
object Calculations {
    const val DEDUCT_FROM_SUBCONTRACT = "DEDUCT_FROM_SUBCONTRACT"
    const val SEPARATE_JOB_EXPENSE = "SEPARATE_JOB_EXPENSE"

    fun remainingCustomerReceivable(agreed: Long, validCollections: Iterable<Long>): Long =
        agreed - validCollections.sum()

    fun subcontractorBalance(agreed: Long, payments: Iterable<Long>, materialDeductions: Iterable<Long>): Long =
        agreed - payments.sum() - materialDeductions.sum()

    fun materialTreatmentDefault(scopeType: String): String =
        if (scopeType == "LABOR_AND_MATERIAL") DEDUCT_FROM_SUBCONTRACT else SEPARATE_JOB_EXPENSE

    fun projectCost(
        subcontractAgreements: Iterable<Long>,
        materials: Iterable<Pair<Long, String>>,
        workerWagesExcludingMe: Iterable<Long>,
        otherExpenses: Iterable<Long>
    ): Long {
        val separateMaterials = materials.filter { it.second == SEPARATE_JOB_EXPENSE }.sumOf { it.first }
        return subcontractAgreements.sum() + separateMaterials + workerWagesExcludingMe.sum() + otherExpenses.sum()
    }

    fun projectProfit(
        agreedRevenue: Long,
        subcontractAgreements: Iterable<Long>,
        materials: Iterable<Pair<Long, String>>,
        workerWagesExcludingMe: Iterable<Long>,
        otherExpenses: Iterable<Long>
    ): Long = agreedRevenue - projectCost(subcontractAgreements, materials, workerWagesExcludingMe, otherExpenses)

    fun wageEarned(dailyRateKurus: Long, dayFactorBasisPoints: Int): Long =
        ((dailyRateKurus * dayFactorBasisPoints + 5_000L) / 10_000L)

    fun myShare(lines: Iterable<Triple<Long, Boolean, Int>>): Long =
        lines.filter { it.second }.sumOf { wageEarned(it.first, it.third) }

    fun distributionDebt(collectedForOthers: Iterable<Long>, distributionsPaid: Iterable<Long>): Long =
        (collectedForOthers.sum() - distributionsPaid.sum()).coerceAtLeast(0)

    fun employerOutstanding(earnedByLines: Iterable<Long>, allocationsReceived: Iterable<Long>): Long =
        (earnedByLines.sum() - allocationsReceived.sum()).coerceAtLeast(0)

    fun workerPayable(earnedKurus: Long, paymentsKurus: Iterable<Long>): Long =
        (earnedKurus - paymentsKurus.sum()).coerceAtLeast(0)

    fun projectLaborCost(lines: Iterable<Triple<Long, Boolean, Boolean>>): Long =
        lines.filter { it.second && !it.third }.sumOf { it.first }

    fun monthKey(isoDate: String): String = isoDate.take(7)
}