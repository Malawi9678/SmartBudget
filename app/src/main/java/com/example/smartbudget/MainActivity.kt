package com.example.smartbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartbudget.ui.SmartBudgetUiState
import com.example.smartbudget.ui.SmartBudgetViewModel
import com.example.smartbudget.ui.dashboard.DashboardScreen
import com.example.smartbudget.ui.setup.SetupScreen
import com.example.smartbudget.ui.theme.SmartBudgetTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartBudgetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val budgetViewModel: SmartBudgetViewModel = viewModel()
                    val uiState by budgetViewModel.uiState.collectAsState()

                    when(val currentState = uiState){
                       is SmartBudgetUiState.Loading -> {
                           Box(
                               modifier = Modifier.fillMaxSize(),
                               contentAlignment = Alignment.Center
                           ) {
                               CircularProgressIndicator()
                           }
                       }
                        is SmartBudgetUiState.NeedsSetup -> {
                            SetupScreen(
                                onPreviewRentAdvice = { funds, months, housing ->
                                    budgetViewModel.previewRentAdvice(funds, months, housing)
                                },
                                onSaveBudget = { title, mode, funds, months, rent, electricity, water, food, trans, airtime, pocket, savings ->
                                    budgetViewModel.saveNewBudgetPlan(
                                        title = title,
                                        userMode = mode,
                                        totalFunds = funds,
                                        durationMonths = months,
                                        baseRent = rent,
                                        electricity = electricity,
                                        water = water,
                                        food = food,
                                        transport = trans,
                                        airtimeData = airtime,
                                        pocketMoney = pocket,
                                        savings = savings
                                    )
                                }
                            )
                        }
                        is SmartBudgetUiState.ActiveDashboard -> {
                            DashboardScreen(
                                state = currentState,
                                onToggleBillPaid = { bill ->
                                    budgetViewModel.toggleFixedBillPaid(bill)
                                },
                                onLogExpense = { cycleId, bill, amount, note ->
                                    budgetViewModel.logExpense(cycleId, bill, amount, note)
                                },
                                onResetBudget = {
                                    budgetViewModel.startNewPlan()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}