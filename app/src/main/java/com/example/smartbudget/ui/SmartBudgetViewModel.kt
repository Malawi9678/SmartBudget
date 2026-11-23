package com.example.smartbudget.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartbudget.data.local.AppDatabase
import com.example.smartbudget.data.local.BillAllocationEntity
import com.example.smartbudget.data.local.BillGroup
import com.example.smartbudget.data.local.BudgetCycleEntity
import com.example.smartbudget.data.local.TransactionEntity
import com.example.smartbudget.data.local.UserMode
import com.example.smartbudget.domain.engine.BudgetAdviceReport
import com.example.smartbudget.domain.engine.BudgetAdvisorEngine
import com.example.smartbudget.domain.engine.RentRecommendation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface SmartBudgetUiState {
    data object Loading : SmartBudgetUiState
    data object NeedsSetup : SmartBudgetUiState
    data class ActiveDashboard(
        val cycle: BudgetCycleEntity,
        val bills: List<BillAllocationEntity>,
        val transactions: List<TransactionEntity>,
        val report: BudgetAdviceReport,
        val daysRemainingInMonth: Int
    ): SmartBudgetUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SmartBudgetViewModel(application: Application) : AndroidViewModel(application){

    private val dao = AppDatabase.getInstance(application).budgetDao()
    private val advisorEngine = BudgetAdvisorEngine()

    val uiState: StateFlow<SmartBudgetUiState> = dao.observeActiveCycle()
        .flatMapLatest { cycle ->
            if (cycle == null) {
                flowOf(SmartBudgetUiState.NeedsSetup)
            } else{
                combine(
                    dao.observeBillsForCycle(cycle.id),
                    dao.observeTransactionsForCycle(cycle.id)
                ){bills, transactions ->
                    val daysLeft = calculateDaysRemainingInMonth()
                    val report = advisorEngine.analyzeBudget(
                        mode = cycle.userMode,
                        totalFunds = cycle.totalFundsEntered,
                        durationMonths = cycle.durationMonths,
                        bills = bills,
                        monthTransactions = transactions,
                        daysRemainingInMonth = daysLeft
                    )
                    SmartBudgetUiState.ActiveDashboard(
                        cycle = cycle,
                        bills = bills,
                        transactions = transactions,
                        report = report,
                        daysRemainingInMonth = daysLeft
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SmartBudgetUiState.Loading
        )
    fun previewRentAdvice(
        totalFunds: Double,
        durationMonths: Int,
        enteredHousingTotal: Double
    ): RentRecommendation{
        return advisorEngine.suggestHousingFromIncome(
            totalFunds = totalFunds,
            durationMonths = durationMonths,
            enteredHousingTotal = enteredHousingTotal
        )
    }
    fun saveNewBudgetPlan(
        title: String,
        userMode: UserMode,
        totalFunds: Double,
        durationMonths: Int,
        baseRent: Double,
        electricity: Double,
        water: Double,
        food: Double,
        transport: Double,
        airtimeData: Double,
        pocketMoney: Double,
        savings: Double
    ){
        viewModelScope.launch {
            dao.deactivateAllCycles()
            val safeDuration = if (userMode == UserMode.STUDENT) durationMonths.coerceAtLeast(1) else 1
            val defaultTitle = if (title.isBlank()){
                if (userMode == UserMode.STUDENT) "Semester Budget ($safeDuration Mos)" else "Monthly Budget"
            } else{
                title.trim()
            }
            val cycleId = dao.insertCycle(
                BudgetCycleEntity(
                    title = defaultTitle,
                    userMode = userMode,
                    totalFundsEntered = totalFunds,
                    durationMonths = safeDuration,
                    startDateMillis = System.currentTimeMillis(),
                    isActive = true
                )
            )
            val initialBills = listOf(
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Base Rent",
                    group = BillGroup.HOUSING,
                    monthlyPlannedAmount = baseRent,
                    isFixedBill = true
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Electricity",
                    group = BillGroup.HOUSING,
                    monthlyPlannedAmount = electricity,
                    isFixedBill = true
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Water",
                    group = BillGroup.HOUSING,
                    monthlyPlannedAmount = water,
                    isFixedBill = true
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Food & Groceries",
                    group = BillGroup.DAILY_ESSENTIAL,
                    monthlyPlannedAmount = food,
                    isFixedBill = false
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Transport / Fuel",
                    group = BillGroup.DAILY_ESSENTIAL,
                    monthlyPlannedAmount = transport,
                    isFixedBill = false
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Airtime & Data",
                    group = BillGroup.DAILY_ESSENTIAL,
                    monthlyPlannedAmount = airtimeData,
                    isFixedBill = false
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = "Pocket Money",
                    group = BillGroup.DISCRETIONARY,
                    monthlyPlannedAmount = pocketMoney,
                    isFixedBill = true
                ),
                BillAllocationEntity(
                    cycleId = cycleId,
                    name = if (userMode == UserMode.STUDENT) "Exam & Emergency Buffer" else "Monthly Savings",
                    group = BillGroup.SAVINGS,
                    monthlyPlannedAmount = savings,
                    isFixedBill = true
                )
            )
            dao.insertBills(initialBills)
        }
    }
    fun toggleFixedBillPaid(bill: BillAllocationEntity){
        viewModelScope.launch{
            dao.updateBill(bill.copy(isPaidThisMonth = !bill.isPaidThisMonth))
        }
    }
    fun logExpense(cycleId: Long, bill: BillAllocationEntity, amount: Double, note: String){
        if (amount <= 0.0) return
        viewModelScope.launch{
            dao.insertTransaction(
                TransactionEntity(
                    cycleId = cycleId,
                    billId = bill.id,
                    categoryName = bill.name,
                    amount = amount,
                    note = note.trim(),
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }
    fun startNewPlan(){
        viewModelScope.launch{
            dao.deactivateAllCycles()
        }
    }
    private fun calculateDaysRemainingInMonth(): Int{
        val cal = Calendar.getInstance()
        val currentDay = cal.get(Calendar.DAY_OF_MONTH)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (maxDays - currentDay + 1).coerceAtLeast(1)
    }
}
















