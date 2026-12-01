package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExpenseEntryEntity
import com.example.data.ProductEntity
import com.example.ui.GyanviViewModel
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

@Composable
fun AdminPriceAndFinanceScreen(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val priceHistory by viewModel.priceHistory.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenseEntries.collectAsStateWithLifecycle()

    var subTab by remember { mutableStateOf("PRICE") } // PRICE or FINANCE
    var singleEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddExpense by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().testTag("admin_price_finance_root")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == "PRICE",
                onClick = { subTab = "PRICE" },
                label = { Text("Price Control & Audit") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = subTab == "FINANCE",
                onClick = { subTab = "FINANCE" },
                label = { Text("P&L, GST & Expenses") },
                modifier = Modifier.weight(1f)
            )
        }

        if (subTab == "PRICE") {
            var catFilter by remember { mutableStateOf("ALL") }
            var adjMode by remember { mutableStateOf("PERCENT_DOWN") }
            var adjValue by remember { mutableStateOf("10") }
            var adjReason by remember { mutableStateOf("Festive Sale Margin Update") }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bulk Price Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (listOf("ALL") + categories.map { it.name }).forEach { cat ->
                                    FilterChip(selected = catFilter == cat, onClick = { catFilter = cat }, label = { Text(cat) })
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "PERCENT_UP" to "+ % Markup",
                                    "PERCENT_DOWN" to "- % Discount",
                                    "FIXED_UP" to "+ ₹ Fixed",
                                    "FIXED_DOWN" to "- ₹ Fixed"
                                ).forEach { (key, label) ->
                                    FilterChip(selected = adjMode == key, onClick = { adjMode = key }, label = { Text(label) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = adjValue,
                                    onValueChange = { adjValue = it },
                                    label = { Text("Value") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = adjReason,
                                    onValueChange = { adjReason = it },
                                    label = { Text("Audit Reason") },
                                    modifier = Modifier.weight(2f)
                                )
                            }
                            Button(
                                onClick = {
                                    val num = adjValue.toDoubleOrNull() ?: 0.0
                                    if (num > 0.0) {
                                        viewModel.bulkAdjustProductPrices(catFilter, adjMode, num, adjReason)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_bulk_price_apply_btn")
                            ) {
                                Text("Apply Bulk Price Adjustment")
                            }
                        }
                    }
                }

                item {
                    Text("Single Product Price Control (${products.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                items(products, key = { it.id }) { prod ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Sell ₹${prod.price.toInt()} | MRP ₹${prod.strikePrice.toInt()} | Cost ₹${prod.costPrice.toInt()} | GST ${prod.gstPercent.toInt()}%", style = MaterialTheme.typography.bodySmall)
                            }
                            FilledTonalButton(
                                onClick = { singleEditProduct = prod },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("Adjust")
                            }
                        }
                    }
                }

                item {
                    Text("Price Change Audit Log (${priceHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                items(priceHistory.take(20), key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.productName, style = MaterialTheme.typography.titleSmall)
                                Text("₹${log.oldPrice.toInt()} → ₹${log.newPrice.toInt()} • ${log.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("By ${log.changedBy} • ${ShareAndExportUtils.formatShortDateTime(log.createdAt)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else {
            val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
            var period by remember { mutableStateOf("ALL") } // TODAY, WEEKLY, MONTHLY, YEARLY, ALL
            val nowMs = remember { System.currentTimeMillis() }
            val cutoffMs = remember(period, nowMs) {
                when (period) {
                    "TODAY" -> nowMs - 86_400_000L
                    "WEEKLY" -> nowMs - 7L * 86_400_000L
                    "MONTHLY" -> nowMs - 30L * 86_400_000L
                    "YEARLY" -> nowMs - 365L * 86_400_000L
                    else -> 0L
                }
            }
            val periodOrders = remember(allOrders, cutoffMs) {
                if (cutoffMs == 0L) allOrders else allOrders.filter { it.createdAt >= cutoffMs }
            }
            val periodExpenses = remember(expenses, cutoffMs) {
                if (cutoffMs == 0L) expenses else expenses.filter { it.createdAt >= cutoffMs }
            }
            val validOrders = remember(periodOrders) { periodOrders.filter { it.orderStatus != "REJECTED" && it.orderStatus != "REFUNDED" } }
            val revenue = remember(validOrders) { validOrders.sumOf { it.totalPayable } }
            val outputGst = remember(validOrders) {
                validOrders.sumOf { if (it.gstAmount > 0.0) it.gstAmount else it.totalPayable * 5.0 / 105.0 }
            }
            val cogsEst = remember(validOrders, products) {
                val avgMarginCostRatio = if (products.isEmpty()) 0.55 else {
                    val avg = products.mapNotNull { if (it.price > 0 && it.costPrice > 0) (it.costPrice / it.price) else null }
                    if (avg.isEmpty()) 0.55 else avg.average().coerceIn(0.2, 0.9)
                }
                revenue * avgMarginCostRatio
            }
            val totalExpenses = remember(periodExpenses) { periodExpenses.sumOf { it.amount } }
            val inputGstCredit = remember(periodExpenses) { periodExpenses.sumOf { it.gstInputCredit } }
            val netProfit = revenue - cogsEst - totalExpenses

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("TODAY" to "Today", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly", "ALL" to "All Time").forEach { (key, label) ->
                            FilterChip(selected = period == key, onClick = { period = key }, label = { Text(label) })
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FinanceMetricCard("Gross Revenue", "₹${revenue.toInt()}", "${validOrders.size} valid orders", Modifier.weight(1f))
                        FinanceMetricCard("Net Profit (P&L)", "₹${netProfit.toInt()}", "After COGS & Expenses", Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FinanceMetricCard("Output GST", "₹${outputGst.toInt()}", "Net Payable ₹${(outputGst - inputGstCredit).coerceAtLeast(0.0).toInt()}", Modifier.weight(1f))
                        FinanceMetricCard("Total Expenses", "₹${totalExpenses.toInt()}", "Input Credit ₹${inputGstCredit.toInt()}", Modifier.weight(1f))
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showAddExpense = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Expense")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ShareAndExportUtils.exportFinancialCsvAsync(context, periodOrders, periodExpenses)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ShareAndExportUtils.printFinancialReportPdfAsync(context, period, settings, periodOrders, periodExpenses)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }

                item {
                    Text("Business Expense Ledger (${expenses.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                items(expenses, key = { it.id }) { exp ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${exp.title} (${exp.category})", style = MaterialTheme.typography.titleSmall)
                                Text("₹${exp.amount.toInt()} • Input GST Credit ₹${exp.gstInputCredit.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                if (exp.note.isNotBlank()) Text(exp.note, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { viewModel.deleteExpenseEntry(exp) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    singleEditProduct?.let { prod ->
        var newPrice by remember { mutableStateOf(prod.price.toInt().toString()) }
        var newStrike by remember { mutableStateOf(prod.strikePrice.toInt().toString()) }
        var reason by remember { mutableStateOf("Seasonal Repricing") }
        AlertDialog(
            onDismissRequest = { singleEditProduct = null },
            title = { Text("Adjust Price — ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newPrice, onValueChange = { newPrice = it }, label = { Text("New Selling Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newStrike, onValueChange = { newStrike = it }, label = { Text("MRP / Strike Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason for Audit Log") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = newPrice.toDoubleOrNull() ?: prod.price
                    val s = newStrike.toDoubleOrNull() ?: prod.strikePrice
                    viewModel.updateProductPriceSingle(prod, p, s, reason)
                    singleEditProduct = null
                }) { Text("Save Price") }
            },
            dismissButton = { TextButton(onClick = { singleEditProduct = null }) { Text("Cancel") } }
        )
    }

    if (showAddExpense) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("LOGISTICS") }
        var amt by remember { mutableStateOf("") }
        var gstIn by remember { mutableStateOf("0") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddExpense = false },
            title = { Text("Record Business Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title *") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOGISTICS", "PACKAGING", "MARKETING", "SALARIES", "INVENTORY").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount (₹) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gstIn, onValueChange = { gstIn = it }, label = { Text("GST Credit (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && v > 0.0) {
                        viewModel.saveExpenseEntry(
                            ExpenseEntryEntity(
                                title = title.trim(),
                                category = cat,
                                amount = v,
                                gstInputCredit = gstIn.toDoubleOrNull() ?: 0.0,
                                note = note.trim()
                            )
                        )
                        showAddExpense = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddExpense = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FinanceMetricCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
        }
    }
}
