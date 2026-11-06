package com.hackidim.mobilajanda.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {
    @Test fun materialDefaultIsBasedOnAgreementScope() {
        assertEquals(Calculations.DEDUCT_FROM_SUBCONTRACT, Calculations.materialTreatmentDefault("LABOR_AND_MATERIAL"))
        assertEquals(Calculations.SEPARATE_JOB_EXPENSE, Calculations.materialTreatmentDefault("LABOR_ONLY"))
    }

    @Test fun deductFromSubcontractDoesNotAddMaterialAsSecondCost() {
        val balance = Calculations.subcontractorBalance(1_000_000, listOf(200_000), listOf(500_000))
        val cost = Calculations.projectCost(
            subcontractAgreements = listOf(1_000_000),
            materials = listOf(500_000L to Calculations.DEDUCT_FROM_SUBCONTRACT),
            workerWagesExcludingMe = emptyList(), otherExpenses = emptyList()
        )
        assertEquals(300_000L, balance)
        assertEquals(1_000_000L, cost)
    }

    @Test fun separateJobExpenseDoesNotReduceSubcontractBalance() {
        val balance = Calculations.subcontractorBalance(1_000_000, listOf(200_000), emptyList())
        val cost = Calculations.projectCost(
            subcontractAgreements = listOf(1_000_000),
            materials = listOf(500_000L to Calculations.SEPARATE_JOB_EXPENSE),
            workerWagesExcludingMe = emptyList(), otherExpenses = emptyList()
        )
        assertEquals(800_000L, balance)
        assertEquals(1_500_000L, cost)
    }

    @Test fun materialTreatmentCanBeChangedPerLineWithoutDoubleCounting() {
        val agreement = 2_000_000L
        val material = 650_000L
        val paid = 500_000L
        val deductionBalance = Calculations.subcontractorBalance(agreement, listOf(paid), listOf(material))
        val separateBalance = Calculations.subcontractorBalance(agreement, listOf(paid), emptyList())
        val deductionCost = Calculations.projectCost(listOf(agreement), listOf(material to Calculations.DEDUCT_FROM_SUBCONTRACT), emptyList(), emptyList())
        val separateCost = Calculations.projectCost(listOf(agreement), listOf(material to Calculations.SEPARATE_JOB_EXPENSE), emptyList(), emptyList())
        assertEquals(850_000L, deductionBalance)
        assertEquals(1_500_000L, separateBalance)
        assertEquals(2_000_000L, deductionCost)
        assertEquals(2_650_000L, separateCost)
    }

    @Test fun incomingBulkPaymentKeepsUnpaidEmployerAmountSeparateFromDistributionDebt() {
        val earned = listOf(100_000L, 80_000L, 60_000L)
        val received = listOf(100_000L, 50_000L)
        val bulkForOthers = listOf(50_000L)
        val distributed = listOf(20_000L)
        assertEquals(40_000L, Calculations.employerOutstanding(earned, received))
        assertEquals(30_000L, Calculations.distributionDebt(bulkForOthers, distributed))
    }

    @Test fun ownLaborIsNotProjectCostButOtherPeopleAre() {
        assertEquals(90_000L, Calculations.projectLaborCost(listOf(
            Triple(120_000L, true, true), Triple(50_000L, true, false), Triple(40_000L, false, false)
        )))
    }

    @Test fun fractionalDayAndMyShareUseIsMeFlag() {
        assertEquals(75_000L, Calculations.wageEarned(100_000, 7_500))
        assertEquals(150_000L, Calculations.myShare(listOf(Triple(100_000L, true, 15_000), Triple(100_000L, false, 10_000))))
    }
}