package com.example.smartbudget.ui.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.smartbudget.data.local.UserMode
import com.example.smartbudget.domain.engine.RentRecommendation
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    onPreviewRentAdvice: (totalFunds: Double, durationMonths: Int, housingTotal: Double) -> RentRecommendation,
    onSaveBudget: (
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
            ) -> Unit
){
    var selectedMode by remember{mutableStateOf(UserMode.STUDENT)}
    var budgetTitle by remember {mutableStateOf("")}
    var totalFundsText by remember {mutableStateOf("")}
    var semesterMonthsText by remember {mutableStateOf("4")}

    //Housing sub-bills
    var baseRentText by remember { mutableStateOf("") }
    var electricityText by remember { mutableStateOf("") }
    var waterText by remember { mutableStateOf("") }

    //Daily & discretion bills
    var foodText by remember { mutableStateOf("") }
    var transportText by remember { mutableStateOf("") }
    var airtimeText by remember { mutableStateOf("") }
    var pocketMoneyText by remember { mutableStateOf("") }
    var savingsText by remember { mutableStateOf("") }

    val totalFunds = totalFundsText.toDoubleOrNull() ?: 0.0
    val durationMonths = if (selectedMode == UserMode.STUDENT) {
        (semesterMonthsText.toIntOrNull() ?: 4).coerceAtLeast(1)
    } else{
        1
    }
    val monthlyBase = if (totalFunds > 0) totalFunds / durationMonths else 0.0




    val baseRent = baseRentText.toDoubleOrNull() ?: 0.0
    val electricity = electricityText.toDoubleOrNull() ?: 0.0
    val water = waterText.toDoubleOrNull() ?: 0.0
    val housingTotal = baseRent + electricity + water

    val food = foodText.toDoubleOrNull() ?: 0.0
    val transport = transportText.toDoubleOrNull() ?: 0.0
    val airtime = airtimeText.toDoubleOrNull() ?: 0.0
    val pocketMoney = pocketMoneyText.toDoubleOrNull() ?: 0.0
    val savings = savingsText.toDoubleOrNull() ?: 0.0

    val totalMonthlyPlanned = housingTotal + food + transport + airtime + pocketMoney + savings
    val monthlyBalance = monthlyBase - totalMonthlyPlanned

    val rentAdvice = remember(totalFunds, durationMonths, housingTotal){
        onPreviewRentAdvice(totalFunds, durationMonths,housingTotal)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Smart Budget & Rent Advisor",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profile Mode Selector
            Text(
                text = "1. Choose Your Budget Profile",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilterChip(
                    selected = selectedMode == UserMode.STUDENT,
                    onClick = { selectedMode = UserMode.STUDENT },
                    label = { Text("Student (Semester)") },
                    leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedMode == UserMode.GENERAL,
                    onClick = { selectedMode = UserMode.GENERAL },
                    label = { Text("General (Monthly)") },
                    leadingIcon = { Icon(Icons.Default.Work, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
            }
                //2. Income or Semester Lump Sum
                OutlinedTextField(
                    value = budgetTitle,
                    onValueChange = { budgetTitle = it },
                    label = {
                        Text(
                            if (selectedMode == UserMode.STUDENT) "Plan Name (e.g., Sem 2 Upkeep)"
                            else "Plan Name (e.g., Monthly Salary Plan)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = totalFundsText,
                        onValueChange = { totalFundsText = it },
                        label = {
                            Text(
                                if (selectedMode == UserMode.STUDENT) "Total Semester Cash"
                                else "Net Monthly Income"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(if (selectedMode == UserMode.STUDENT) 1.5f else 1f)
                    )
                    if (selectedMode == UserMode.STUDENT) {
                        OutlinedTextField(
                            value = semesterMonthsText,
                            onValueChange = { semesterMonthsText = it },
                            label = { Text("Months") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
                if (monthlyBase > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth ()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Spending Ceiling:",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${formatMoney(monthlyBase)} / mo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                //3. Smart Rent & Utility Advisor Card
                if (monthlyBase > 0) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (rentAdvice.isOverburdened) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (rentAdvice.isOverburdened) Icons.Default.Warning else Icons.Default.AutoAwesome,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Smart Rent & Utilities Advisor",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Recommended Total Housing (25%-30%):" +
                                        "${formatMoney(rentAdvice.idealTotalHousingMin)} - ${formatMoney(rentAdvice.idealTotalHousingMax)}/mo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = ". Ideal Base Rent: ~${formatMoney(rentAdvice.suggestedBaseRent)}\n" +
                                        ". Electricity & Water Reserve: ~${formatMoney(rentAdvice.suggestedUtilitiesBudget)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (rentAdvice.isOverburdened) {
                                Text(
                                    text = "Warning: Your entered housing (${formatMoney(housingTotal)}) 35% of your monthly limit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    baseRentText = rentAdvice.suggestedBaseRent.roundToInt().toString()
                                    val halfUtil = (rentAdvice.suggestedUtilitiesBudget / 2.0).roundToInt()
                                    electricityText = halfUtil.toString()
                                    waterText = halfUtil.toString()
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Apply Suggested Rent & Utilities")
                            }
                        }
                    }
                }
                //4. Housing Bills Section (Parent-Child)
                Text(
                    text = "2. Housing & Utility Bills (Monthly)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Total Housing", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = formatMoney(housingTotal),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        MoneyInputField("Base Rent", baseRentText) { baseRentText = it}
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MoneyInputField("Electricity", electricityText, Modifier.weight(1f)) { electricityText = it }
                                MoneyInputField("Water", waterText, Modifier.weight(1f)) { waterText = it }
                            }
                        }
                    }
                    //5. Daily Essentials & Discretionary Bills
                    Text(
                        text = "3. Daily Expenses, Pocket Money & Savings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MoneyInputField("Food & Groceries", foodText, Modifier.weight(1f)) { foodText = it }
                        MoneyInputField("Transport / Fuel", transportText, Modifier.weight(1f)) { transportText = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MoneyInputField("Airtime & Data", airtimeText, Modifier.weight(1f)) { airtimeText = it }
                        MoneyInputField("Pocket Money", pocketMoneyText, Modifier.weight(1f)) { pocketMoneyText = it }
                    }
                    MoneyInputField(
                        label = if (selectedMode == UserMode.STUDENT) "savings / Exam Buffer (Monthly)" else "Monthly Savings",
                        value = savingsText
                    ) { savingsText = it }
                    // 6. Live Allocation Check & Save Button
                    if (monthlyBase > 0) {
                        val isDeficit = monthlyBalance < 0
                        Surface(
                            color = if (isDeficit) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isDeficit) "Monthly Deficit:" else "Unallocated Buffer:",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isDeficit) "-${formatMoney(abs(monthlyBalance))}" else "+${formatMoney(monthlyBalance)}",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            onSaveBudget(
                                budgetTitle,
                                selectedMode,
                                totalFunds,
                                durationMonths,
                                baseRent,
                                electricity,
                                water,
                                food,
                                transport,
                                airtime,
                                pocketMoney,
                                savings
                            )
                        },
                        enabled = totalFunds > 0 && totalMonthlyPlanned > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "Launch Expenditure Dashboard ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
            @Composable
            private fun MoneyInputField(
                label: String,
                value: String,
                modifier: Modifier = Modifier,
                onValueChange: (String) -> Unit
            ){
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = {Text(label)},
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = modifier.fillMaxWidth()
                )
            }
            fun formatMoney(amount: Double): String{
                return String.format(Locale.US, "%, .0f", amount)
            }
















