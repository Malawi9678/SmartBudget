package com.example.smartbudget.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartbudget.data.local.BillAllocationEntity
import com.example.smartbudget.data.local.BillGroup
import com.example.smartbudget.data.local.UserMode
import com.example.smartbudget.ui.SmartBudgetUiState
import com.example.smartbudget.ui.setup.formatMoney
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: SmartBudgetUiState.ActiveDashboard,
    onToggleBillPaid: (BillAllocationEntity) -> Unit,
    onLogExpense: (cycleId: Long, bill: BillAllocationEntity, amount: Double, note: String) -> Unit,
    onResetBudget: () -> Unit
){
    var showExpenseSheet by remember { mutableStateOf(false) }
    var housingExpanded by remember {mutableStateOf(true)}

    val housingBills = remember(state.bills){
        state.bills.filter { it.group == BillGroup.HOUSING}
    }
    val variableBills = remember(state.bills){
        state.bills.filter {it.group == BillGroup.DAILY_ESSENTIAL || it.group == BillGroup.DISCRETIONARY }
    }
    val savingsBills = remember(state.bills){
        state.bills.filter { it.group == BillGroup.SAVINGS }
    }

    val totalHousingPlanned = housingBills.sumOf { it.monthlyPlannedAmount }
    val paidHousingCount = housingBills.count { it.isPaidThisMonth }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column{
                        Text(
                            text = state.cycle.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.cycle.userMode == UserMode.STUDENT){
                                "Student Mode • ${state.cycle.durationMonths}-Month Semester"
                            } else{
                                "General Mode • Monthly Cycle"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onResetBudget) {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = "New Budget Plan"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showExpenseSheet = true},
                icon = { Icon(Icons.Default.Add, contentDescription = null)},
                text = { Text("Log Expense")}
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp)
        ) {
            // 1. Daily Safe-to-Spend Hero Card
            item{
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ){
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ){
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ){
                            Text(
                                text = "SAFE TO SPEND TODAY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            AssistChip(
                                onClick = {},
                                label = { Text("${state.daysRemainingInMonth} days left") }
                            )
                        }
                        Text(
                            text = "${formatMoney(state.report.dailySafeToSpend)} / day",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val variablePlanned = variableBills.sumOf { it.monthlyPlannedAmount }
                        val spentRatio = if (variablePlanned > 0) {
                            ((variablePlanned - state.report.remainingVariablePool) / variablePlanned)
                                .toFloat()
                                .coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { spentRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ){
                            Text(
                                text = "Monthly Base: ${formatMoney(state.report.monthlyBudgetBase)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Daily Pool Left: ${formatMoney(state.report.remainingVariablePool)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            // 2. Automated Financial Advice Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                            alpha = 0.55f
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Smart Budget & Limit Advice",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        state.report.advisoryTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            // 3. Expandable Parent-Child Housing Card (Rent, Electricity, Water)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { housingExpanded = !housingExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Housing & Utilities",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$paidHousingCount of ${housingBills.size} bills paid this month",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatMoney(totalHousingPlanned),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (housingExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand Housing"
                                )
                            }
                        }
                        AnimatedVisibility(visible = housingExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider()
                                housingBills.forEach { bill ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(text = bill.name, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = "Planned: ${formatMoney(bill.monthlyPlannedAmount)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilterChip(
                                            selected = bill.isPaidThisMonth,
                                            onClick = { onToggleBillPaid(bill) },
                                            label = {
                                                Text(if (bill.isPaidThisMonth) "Paid" else "Mark Paid")
                                            },
                                            leadingIcon = if (bill.isPaidThisMonth) {
                                                {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null
                                                    )
                                                }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            //4. Daily & Monthly Spending Categories
            item {
                Text(
                    text = "Daily & Monthly Spending Limits",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(variableBills, key = {it.id}) { bill ->
                val spentInCategory = state.transactions
                    .filter {it.billId == bill.id}
                    .sumOf {it.amount}
                val remaining = (bill.monthlyPlannedAmount - spentInCategory).coerceAtLeast(0.0)
                val progress = if (bill.monthlyPlannedAmount > 0) {
                    (spentInCategory / bill.monthlyPlannedAmount).toFloat().coerceIn(0f, 1f)
                } else 0f
                Card(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = bill.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${formatMoney(remaining)} left",
                                fontWeight = FontWeight.Bold,
                                color = if (progress >= 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Spent ${formatMoney(spentInCategory)} of ${formatMoney(bill.monthlyPlannedAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // 5. Locked Savings Vault
            items(savingsBills, key = { it.id }) { savings ->
                val projectedSemesterTotal = savings.monthlyPlannedAmount * state.cycle.durationMonths
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = savings.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (state.cycle.userMode == UserMode.STUDENT){
                                    "Projected Semester Total: ${formatMoney(projectedSemesterTotal)}"
                                } else {
                                    "Projected monthly savings allocation"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "${formatMoney(savings.monthlyPlannedAmount)}/mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            // 6. Recent Expenses Log
            if(state.transactions.isNotEmpty()){
                item{
                    Text(
                        text = "Recent Expenses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.transactions.take(10), key = { it.id }) { tx ->
                    val dateLabel = remember(tx.timestampMillis){
                        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(tx.timestampMillis))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (tx.note.isNotBlank()) "${tx.categoryName} • ${tx.note}" else tx.categoryName,
                                fontWeight = FontWeight.Medium
                            )
                        }
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        if (showExpenseSheet){
            QuickAddExpenseSheet(
                bills = state.bills.filter { it.group != BillGroup.SAVINGS},
                onDismiss = { showExpenseSheet = false },
                onSaveExpense = { selectedBill, amount, note ->
                    onLogExpense(state.cycle.id, selectedBill, amount, note)
                    showExpenseSheet = false
                }
            )
        }
    }













