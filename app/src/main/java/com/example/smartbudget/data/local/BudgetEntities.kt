package com.example.smartbudget.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey



enum class UserMode{
    STUDENT, //Lump sum divided across semester months (60/25/15 rule)
    GENERAL //Net monthly income (50/30/20)
}
enum class BillGroup {
    HOUSING, // Parent group: Base Rent, Electricity, Water
    DAILY_ESSENTIAL, // Food, Transport/Fuel, Airtime/Data, Personal Care
    DISCRETIONARY, // Pocket Money, Eating Out, Subscriptions
    SAVINGS // Locked Savings / Exam Buffer
}

@Entity(tableName = "budget_cycles")
data class BudgetCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val  title: String, //e.g, "Semester 1 Upkeep" or "November Budget"
    val userMode: UserMode,
    val totalFundsEntered: Double, //Full sememster amount OR monthly salary
    val durationMonths: Int, // e.g., 4 for semester, 1 for monthly
    val startDateMillis: Long,
    val isActive: Boolean = true
)
@Entity(
    tableName = "bill_allocations",
    foreignKeys = [
        ForeignKey(
            entity = BudgetCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId")]
)

data class BillAllocationEntity(
    @PrimaryKey(autoGenerate = true) val  id: Long = 0,
    val cycleId: Long,
    val name: String, //e.g., "Base Rent", "Electricity", "Water", "Food", "Transport"
    val group: BillGroup,
    val monthlyPlannedAmount: Double,
    val isFixedBill: Boolean, // True for Rent, Electricity,Water: False for daily spending pools
    val isPaidThisMonth: Boolean = false
)
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = BudgetCycleEntity::class,
            ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cycleId: Long,
    val billId: Long, //Links to specific bill/category(e.g., Food or Electricity)
    val categoryName: String,
    val amount: Double,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)





