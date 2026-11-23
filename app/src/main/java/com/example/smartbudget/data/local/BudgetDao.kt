package com.example.smartbudget.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun  insertCycle(cycle: BudgetCycleEntity): Long

    @Query("UPDATE budget_cycles SET isActive = 0")
    suspend fun deactivateAllCycles()
    @Query("SELECT * FROM budget_cycles WHERE isActive = 1 LIMIT 1")
    fun observeActiveCycle(): Flow<BudgetCycleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<BillAllocationEntity>)

    @Update
    suspend fun updateBill(bill: BillAllocationEntity)

    @Query("SELECT * FROM bill_allocations WHERE cycleId = :cycleId")
    fun observeBillsForCycle(cycleId: Long): Flow<List<BillAllocationEntity>>

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE cycleId = :cycleId ORDER BY timestampMillis DESC")
    fun observeTransactionsForCycle(cycleId: Long): Flow<List<TransactionEntity>>
}