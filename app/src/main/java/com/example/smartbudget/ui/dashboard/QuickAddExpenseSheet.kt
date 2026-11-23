package com.example.smartbudget.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.smartbudget.data.local.BillAllocationEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddExpenseSheet(
    bills: List<BillAllocationEntity>,
    onDismiss: () -> Unit,
    onSaveExpense: (BillAllocationEntity, Double, String) -> Unit
) {
    var selectedBill by remember { mutableStateOf(bills.firstOrNull()) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val quickAmounts = listOf(50, 100, 200, 500, 1000)

    ModalBottomSheet(onDismissRequest = onDismiss){
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ){
            Text(
                text = "Quick-log Daily Expense",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            //Category Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ){
                bills.forEach { bill ->
                    FilterChip(
                        selected = selectedBill?.id == bill.id,
                        onClick = { selectedBill = bill},
                        label = { Text(bill.name)}
                    )
                }
            }
            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {amountText = it },
                label = { Text("Amount Spent") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            //One-Tap Quick Amount Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ){
                quickAmounts.forEach { preset ->
                    AssistChip(
                        onClick = {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            amountText = (current + preset).toInt().toString()
                        },
                        label = {Text("+$preset")}
                    )
                }
            }
            //optional Note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note (e.g,. Lunch, Tokens, Fare)")},
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val parseAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val target = selectedBill
                    if(target != null && parseAmount > 0.0){
                        onSaveExpense(target, parseAmount, noteText)
                    }
                },
                enabled = selectedBill != null && parseAmount > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ){
                Text("Deduct Expense", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

















