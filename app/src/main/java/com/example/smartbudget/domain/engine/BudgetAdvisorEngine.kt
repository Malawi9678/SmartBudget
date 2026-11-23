package com.example.smartbudget.domain.engine

import com.example.smartbudget.data.local.BillAllocationEntity
import com.example.smartbudget.data.local.BillGroup
import com.example.smartbudget.data.local.TransactionEntity
import com.example.smartbudget.data.local.UserMode
import kotlin.math.abs
import kotlin.math.roundToInt

data class RentRecommendation(
    val idealTotalHousingMin: Double, // 25% of monthly base
    val idealTotalHousingMax: Double, //30% of monthly base
    val suggestedBaseRent: Double, //~85% of ideal max housing
    val suggestedUtilitiesBudget: Double, //~15% for Electricity & Water
    val enteredTotalHousing: Double,
    val isOverburdened: Boolean // True if housing exceeds 35% of monthly base
)
data class BudgetAdviceReport(
    val monthlyBudgetBase: Double,
    val rentRecommendation: RentRecommendation,
    val needsTargetCap: Double,
    val wantsTargetCap: Double,
    val savingsTargetCap: Double,
    val totalPlannedMonthlyBills: Double,
    val monthlySurplusOrDeficit: Double,
    val totalSpentThisMonth: Double,
    val remainingVariablePool: Double,
    val dailySafeToSpend: Double,
    val advisoryTips: List<String>
)

class BudgetAdvisorEngine {
    /**
     * Quick helper for the setup screen before bills are saved:
     * Suggests how much rent + utilities the user can safely afford.
     */

    fun suggestHousingFromIncome(
        totalFunds: Double,
        durationMonths: Int,
        enteredHousingTotal: Double = 0.0
    ): RentRecommendation {
        val safeMonths = durationMonths.coerceAtLeast(1)
        val monthlyBase = totalFunds / safeMonths

        val minHousing = monthlyBase * 0.25
        val maxHousing = monthlyBase * 0.30
        val suggestedRent = maxHousing * 0.85
        val suggestedUtilities = maxHousing * 0.15

        return RentRecommendation(
            idealTotalHousingMin = minHousing,
            idealTotalHousingMax = maxHousing,
            suggestedBaseRent = suggestedRent,
            suggestedUtilitiesBudget = suggestedUtilities,
            enteredTotalHousing = enteredHousingTotal,
            isOverburdened = enteredHousingTotal > (monthlyBase * 0.35)
        )
    }

    /**
     * Full monthly & semster financial evaluation with actionable cutback advice.
     */
    fun analyzeBudget(
        mode: UserMode,
        totalFunds: Double,
        durationMonths: Int,
        bills: List<BillAllocationEntity>,
        monthTransactions: List<TransactionEntity>,
        daysRemainingInMonth: Int
    ):
            BudgetAdviceReport {
        val safeMonths = durationMonths.coerceAtLeast(1)
        val monthlyBase = totalFunds / safeMonths
        //1. Apply 60/25/15 for students vs 50/30/20 for General Earners
        val (needsRatio, wantsRatio, savingsRatio) = when (mode) {
            UserMode.STUDENT -> Triple(0.60, 0.25, 0.15)
            UserMode.GENERAL -> Triple(0.50, 0.30, 0.20)
        }
        val needsCap = monthlyBase * needsRatio
        val wantsCap = monthlyBase * wantsRatio
        val savingsCap = monthlyBase * savingsRatio

        //2. Group bills
        val housingTotal =
            bills.filter { it.group == BillGroup.HOUSING }.sumOf { it.monthlyPlannedAmount }
        val dailyEssentialsPlanned =
            bills.filter { it.group == BillGroup.DAILY_ESSENTIAL }.sumOf { it.monthlyPlannedAmount }
        val discretionaryPlanned =
            bills.filter { it.group == BillGroup.DISCRETIONARY }.sumOf { it.monthlyPlannedAmount }
        val savingsPlanned =
            bills.filter { it.group == BillGroup.SAVINGS }.sumOf { it.monthlyPlannedAmount }

        val totalPlannedBills =
            housingTotal + dailyEssentialsPlanned + discretionaryPlanned + savingsPlanned
        val surplusOrDeficit = monthlyBase - totalPlannedBills

        //3. Rent affordability evaluation
        val rentAdvice = suggestHousingFromIncome(totalFunds, safeMonths, housingTotal)

        //4. Calculate Daily Safe-to-Spend from variable pools(Daily Essentials + Pocket Money)
        val variablePoolPlanned = dailyEssentialsPlanned + discretionaryPlanned
        val variableBillIds = bills
            .filter { it.group == BillGroup.DAILY_ESSENTIAL || it.group == BillGroup.DISCRETIONARY }
            .map { it.id }
            .toSet()
        val variableSpent = monthTransactions
            .filter { it.billId in variableBillIds }
            .sumOf { it.amount }
        val remainingVariablePool = (variablePoolPlanned - variableSpent).coerceAtLeast(0.0)
        val safeDaysLeft = daysRemainingInMonth.coerceAtLeast(1)
        val dailySafeToSpend = remainingVariablePool / safeDaysLeft

        // 5. Generate tailored financial advice
        val tips = mutableListOf<String>()

        if (mode == UserMode.STUDENT) {
            tips.add(
                "Semester pacing: Your ${totalFunds.roundToInt()} lump sum equals" +
                        "${monthlyBase.roundToInt()}/month across $safeMonths months. Avoid spending above this monthly cap."
            )
        }
        if (rentAdvice.isOverburdened) {
            val excessHousing = (housingTotal - rentAdvice.idealTotalHousingMax).roundToInt()
            tips.add(
                "High Housing Burden: Rent, electricity, and water take ${(housingTotal / monthlyBase * 100).roundToInt()}" +
                        "of your monthly budget. Aim for ${rentAdvice.idealTotalHousingMin.roundToInt()}-" +
                        "${rentAdvice.idealTotalHousingMax.roundToInt()} total, or cut $excessHousing/month from pocket money."
            )
        } else if (housingTotal > 0){
            tips.add(
                "Healthy Housing Ratio: Your combined rent and utilities sit safely within the recommended 25%-30% ceiling."
            )
        }
        if(surplusOrDeficit < 0){
            val deficit = abs(surplusOrDeficit).roundToInt()
            val dailyCutNeeded = (deficit.toDouble() / 30.0).roundToInt()
            tips.add(
                "Budget Deficit Alert: Your planned bills exceed your monthly limit by $deficit." +
                "Trim discretionary pocket money or reduce daily food/transport spend by ~$dailyCutNeeded/day."
            )
        }
            if (savingsPlanned < savingsCap) {
                val gap = (savingsCap - savingsPlanned).roundToInt()
                val label = if (mode == UserMode.STUDENT) "Exam/Emergency Buffer" else "Monthly Savings"
                tips.add(
                    "Boost $label: You are $gap below the recommended ${(savingsRatio * 100).roundToInt()}% target" +
                            "(${savingsCap.roundToInt()}/month)."
                )
            }
            tips.add(
                "Daily Limit: Keep combined spending on food, commute, airtime and pocket money under" +
                        "${dailySafeToSpend.roundToInt()}/day for the next $safeDaysLeft days."
            )
            return BudgetAdviceReport(
                monthlyBudgetBase = monthlyBase,
                rentRecommendation = rentAdvice,
                needsTargetCap = needsCap,
                wantsTargetCap = wantsCap,
                savingsTargetCap = savingsCap,
                totalPlannedMonthlyBills = totalPlannedBills,
                monthlySurplusOrDeficit = surplusOrDeficit,
                totalSpentThisMonth = monthTransactions.sumOf { it.amount },
                remainingVariablePool = remainingVariablePool,
                dailySafeToSpend = dailySafeToSpend,
                advisoryTips = tips

            )
        }
    }










