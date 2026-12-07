package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.WealthData
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

@Composable
fun WealthScreen(
    wealth: WealthData,
    paidBills: Map<String, Boolean>,
    json: Json,
    onUpdateMetric: (String, Double) -> Unit,
    onAddTransaction: (title: String, amount: Double, isIncome: Boolean, category: String, dateStr: String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddBill: (title: String, amount: Double, day: String, month: String, daysLeft: String) -> Unit,
    onDeleteBill: (String) -> Unit,
    onToggleBillPaid: (String) -> Unit,
    onAddSubscription: (name: String, cost: Double) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onAdvanceMonth: () -> String,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var showNetWorth by remember { mutableStateOf(true) }
    var txFilter by remember { mutableStateOf("all") }
    var txSearch by remember { mutableStateOf("") }
    var subYearly by remember { mutableStateOf(false) }

    var editingMetric by remember { mutableStateOf<Pair<String, Double>?>(null) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var rollingBanner by remember { mutableStateOf<String?>(null) }

    val filteredTx = remember(wealth.recentTransactions, txFilter, txSearch) {
        val q = txSearch.trim().lowercase()
        wealth.recentTransactions.filter { tx ->
            val isIncome = tx.type == "income" || tx.amount > 0
            val typeOk = when (txFilter) {
                "income" -> isIncome
                "expense" -> !isIncome
                else -> true
            }
            val searchOk = q.isEmpty() || tx.title.lowercase().contains(q) || tx.category.lowercase().contains(q)
            typeOk && searchOk
        }
    }

    val netWorth = wealth.overview.netWorth
    val monthlyInc = wealth.overview.monthlyIncome
    val monthlyExp = wealth.overview.monthlyExpenses
    val savings = wealth.overview.savings
    val savingsRate = wealth.overview.savingsRate.toInt()
    val runwayMonths = if (monthlyExp > 0) "%.1f".format(netWorth / monthlyExp) else "0.0"
    val dailyBurn = (monthlyExp / 30.0).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wealth_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Wealth",
                subtitle = "Balances, spending, runway & 6-month rolling ledger.",
                actionLabel = "Add transaction",
                onAdd = { showAddTxDialog = true },
                coverColorDark = LifeOsPalette.CoverBrassDark,
                coverColorLight = LifeOsPalette.CoverBrassLight,
                accentColor = LifeOsPalette.Gold,
                onCopyJson = {
                    copyTextToClipboard(context, json.encodeToString(wealth), "Wealth JSON")
                    rollingBanner = "6-Month rolling JSON (${wealth.activeWindow.startMonth}–${wealth.activeWindow.endMonth}) copied."
                },
                onOpenJsonSync = { showJsonDialog = true },
                extraActionLabel = "Advance Month 7",
                onExtraAction = {
                    val nextM = onAdvanceMonth()
                    rollingBanner = "Month 7 ($nextM) started. Oldest month pruned to maintain strict 6-month window."
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.panel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("INCOME", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                            Text(formatInr(monthlyInc), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = LifeOsPalette.Emerald)
                        }
                        Column {
                            Text("EXPENSES", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                            Text(formatInr(monthlyExp), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = LifeOsPalette.Rose)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CASH FLOW", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                            Text(formatInr(savings), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        }
                    }
                }
            }
        }

        if (rollingBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LifeOsPalette.Emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LifeOsPalette.Emerald.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(rollingBanner!!, style = MaterialTheme.typography.bodySmall, color = LifeOsPalette.Emerald, modifier = Modifier.weight(1f))
                        IconButton(onClick = { rollingBanner = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss banner", tint = colors.sub, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Top 4 Editable KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("NET WORTH", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                    IconButton(onClick = { showNetWorth = !showNetWorth }, modifier = Modifier.size(28.dp)) {
                                        Icon(
                                            if (showNetWorth) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle net worth visibility",
                                            tint = colors.sub,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { editingMetric = "netWorth" to netWorth }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit net worth", tint = colors.sub, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                if (showNetWorth) formatInr(netWorth) else "••••••",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = LifeOsPalette.Emerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Runway: $runwayMonths mo", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                        }
                    }

                    WealthKpiCard(
                        label = "MONTHLY INCOME",
                        value = formatInr(monthlyInc),
                        sub = "+${wealth.overview.monthlyIncomeChange.toInt()}% vs last mo",
                        accent = LifeOsPalette.Emerald,
                        onEdit = { editingMetric = "monthlyIncome" to monthlyInc },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WealthKpiCard(
                        label = "MONTHLY EXPENSES",
                        value = formatInr(monthlyExp),
                        sub = "Burn: ${formatInr(dailyBurn.toDouble())}/day",
                        accent = LifeOsPalette.Rose,
                        onEdit = { editingMetric = "monthlyExpenses" to monthlyExp },
                        modifier = Modifier.weight(1f)
                    )
                    WealthKpiCard(
                        label = "CASHFLOW",
                        value = formatInr(savings),
                        sub = "$savingsRate% savings rate",
                        accent = LifeOsPalette.Cyan,
                        onEdit = { editingMetric = "savings" to savings },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Expense Breakdown Donut Chart
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            SectionKicker("SPENDING SPLIT", Icons.Default.PieChart, LifeOsPalette.Amber)
                            Text("EXPENSE BREAKDOWN", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                        }
                        Text(formatInr(wealth.expenseBreakdown.total), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    }

                    val cats = wealth.expenseBreakdown.categories
                    if (cats.isEmpty()) {
                        Text("No expense categories recorded yet.", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val totalCat = cats.sumOf { it.amount }.coerceAtLeast(1.0)
                            Canvas(modifier = Modifier.size(120.dp)) {
                                val stroke = 20.dp.toPx()
                                var start = -90f
                                cats.forEachIndexed { idx, cat ->
                                    val sweep = ((cat.amount / totalCat) * 360.0).toFloat()
                                    drawArc(
                                        color = parseHexColorOrDefault(cat.color, idx),
                                        startAngle = start,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = Offset(stroke / 2, stroke / 2),
                                        size = Size(size.width - stroke, size.height - stroke),
                                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                    )
                                    start += sweep
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                cats.take(5).forEachIndexed { idx, cat ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(parseHexColorOrDefault(cat.color, idx)))
                                            Text(cat.name, style = MaterialTheme.typography.bodySmall, color = colors.ink, maxLines = 1)
                                        }
                                        Text("${cat.percentage.toInt()}%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6-Month Rolling Income vs Expenses Grouped Bar Chart
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            SectionKicker("${wealth.activeWindow.startMonth} – ${wealth.activeWindow.endMonth} WINDOW", Icons.Default.BarChart, LifeOsPalette.Emerald)
                            Text("INCOME VS EXPENSES", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                        }
                        TextButton(onClick = {
                            val nextM = onAdvanceMonth()
                            rollingBanner = "Started Month 7 ($nextM). Oldest month pruned cleanly."
                        }) {
                            Text("+1 Month")
                        }
                    }

                    val series = wealth.incomeVsExpenses.takeLast(6)
                    if (series.isEmpty()) {
                        Text("No monthly cashflow history.", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                    } else {
                        val maxVal = series.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(1.0) ?: 1.0
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val slotW = size.width / series.size
                            val barW = (slotW * 0.28f).coerceAtMost(18.dp.toPx())
                            series.forEachIndexed { idx, pt ->
                                val center = idx * slotW + slotW / 2f
                                val incH = ((pt.income / maxVal).toFloat().coerceIn(0.03f, 1f)) * size.height * 0.9f
                                val expH = ((pt.expenses / maxVal).toFloat().coerceIn(0.03f, 1f)) * size.height * 0.9f
                                drawRoundRect(
                                    color = LifeOsPalette.Emerald,
                                    topLeft = Offset(center - barW - 2.dp.toPx(), size.height - incH),
                                    size = Size(barW, incH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = LifeOsPalette.Rose,
                                    topLeft = Offset(center + 2.dp.toPx(), size.height - expH),
                                    size = Size(barW, expH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            series.forEach { pt ->
                                Text(pt.month, modifier = Modifier.weight(1f), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions Ledger Header + Filter
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            SectionKicker("PRIMARY LEDGER", Icons.Default.ReceiptLong, LifeOsPalette.Gold)
                            Text("RECENT TRANSACTIONS (${wealth.recentTransactions.size})", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                        }
                        Button(
                            onClick = { showAddTxDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_add_tx_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = LifeOsPalette.Emerald, contentColor = Color(0xFF042218))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all", "income", "expense").forEach { f ->
                            FilterChip(
                                selected = txFilter == f,
                                onClick = { txFilter = f },
                                label = { Text(f.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = txSearch,
                        onValueChange = { txSearch = it },
                        placeholder = { Text("Search ledger entries...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        items(filteredTx, key = { it.id }) { tx ->
            val isInc = tx.type == "income" || tx.amount > 0
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (isInc) LifeOsPalette.Emerald else LifeOsPalette.Rose).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isInc) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = if (isInc) LifeOsPalette.Emerald else LifeOsPalette.Rose
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.title, style = MaterialTheme.typography.titleMedium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${tx.category} · ${tx.date}", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                    }
                    Text(
                        "${if (isInc) "+" else "-"}${formatInr(abs(tx.amount))}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isInc) LifeOsPalette.Emerald else LifeOsPalette.Rose
                    )
                    IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete transaction", tint = colors.sub, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Upcoming Bills & Recurring Subscriptions
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            SectionKicker("SCHEDULED OBLIGATIONS", Icons.Default.EventRepeat, LifeOsPalette.Cyan)
                            Text("BILLS & SUBSCRIPTIONS", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                        }
                        OutlinedButton(onClick = { showAddBillDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Bill")
                        }
                    }

                    wealth.upcomingPayments.forEach { bill ->
                        val paid = paidBills[bill.id] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.paper)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(checked = paid, onCheckedChange = { onToggleBillPaid(bill.id) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    bill.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (paid) colors.sub else colors.ink,
                                    textDecoration = if (paid) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text("${bill.day} ${bill.month} · ${bill.daysLeft}", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                            }
                            Text(formatInr(bill.amount), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            IconButton(onClick = { onDeleteBill(bill.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Delete bill", tint = colors.sub, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = colors.edge)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Subscriptions (${wealth.subscriptions.size})", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        FilterChip(
                            selected = subYearly,
                            onClick = { subYearly = !subYearly },
                            label = { Text(if (subYearly) "Yearly View" else "Monthly View") }
                        )
                    }

                    wealth.subscriptions.forEach { sub ->
                        val shownCost = if (subYearly) sub.cost * 12 else sub.cost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.paper)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sub.name, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                            Text("${formatInr(shownCost)}/${if (subYearly) "yr" else "mo"}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelLarge, color = LifeOsPalette.Cyan)
                            IconButton(onClick = { onDeleteSubscription(sub.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete subscription", tint = LifeOsPalette.Rose, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Metric Dialog
    editingMetric?.let { (type, curVal) ->
        var input by remember(type, curVal) { mutableStateOf(curVal.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { editingMetric = null },
            title = { Text("Update ${type.replaceFirstChar { it.uppercase() }}") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Amount (${wealth.currencySymbol})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    input.toDoubleOrNull()?.let { onUpdateMetric(type, it) }
                    editingMetric = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingMetric = null }) { Text("Cancel") } }
        )
    }

    if (showAddTxDialog) {
        var txTitle by remember { mutableStateOf("") }
        var txAmount by remember { mutableStateOf("") }
        var txIsIncome by remember { mutableStateOf(false) }
        var txCategory by remember { mutableStateOf("Food") }
        val todayDate = remember { LocalDate.now().toString() }

        Dialog(onDismissRequest = { showAddTxDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 500.dp),
                shape = RoundedCornerShape(24.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Add Transaction", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !txIsIncome, onClick = { txIsIncome = false }, label = { Text("Expense") })
                        FilterChip(selected = txIsIncome, onClick = { txIsIncome = true }, label = { Text("Income") })
                    }
                    OutlinedTextField(value = txTitle, onValueChange = { txTitle = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = txAmount, onValueChange = { txAmount = it }, label = { Text("Amount (₹) *") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Food", "Transport", "Housing", "Tools", "Health", "Salary", "Freelance", "Other").forEach { cat ->
                            FilterChip(selected = txCategory == cat, onClick = { txCategory = cat }, label = { Text(cat) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddTxDialog = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val amt = txAmount.toDoubleOrNull() ?: 0.0
                                if (txTitle.isNotBlank() && amt > 0.0) {
                                    onAddTransaction(txTitle, amt, txIsIncome, txCategory, todayDate)
                                    showAddTxDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_tx_button")
                        ) { Text("Save Entry") }
                    }
                }
            }
        }
    }

    if (showAddBillDialog) {
        var bTitle by remember { mutableStateOf("") }
        var bAmount by remember { mutableStateOf("") }
        var bDay by remember { mutableStateOf("15") }
        var isSub by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddBillDialog = false },
            title = { Text("Add Scheduled Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isSub, onClick = { isSub = false }, label = { Text("Upcoming Bill") })
                        FilterChip(selected = isSub, onClick = { isSub = true }, label = { Text("Subscription") })
                    }
                    OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Name *") }, singleLine = true)
                    OutlinedTextField(value = bAmount, onValueChange = { bAmount = it }, label = { Text("Amount (₹) *") }, singleLine = true)
                    if (!isSub) {
                        OutlinedTextField(value = bDay, onValueChange = { bDay = it }, label = { Text("Day of Month") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = bAmount.toDoubleOrNull() ?: 0.0
                    if (bTitle.isNotBlank() && amt > 0) {
                        if (isSub) onAddSubscription(bTitle, amt)
                        else onAddBill(bTitle, amt, bDay, wealth.activeWindow.endMonth, "7")
                        showAddBillDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddBillDialog = false }) { Text("Cancel") } }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Wealth 6-Month Ledger JSON",
            targetFileLabel = "data/wealth.json (${wealth.activeWindow.startMonth} – ${wealth.activeWindow.endMonth})",
            jsonContent = json.encodeToString(wealth),
            accentColor = LifeOsPalette.Gold,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun WealthKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLifeOsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit $label", tint = colors.sub, modifier = Modifier.size(14.dp))
                }
            }
            Text(value, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatInr(amount: Double): String {
    val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    val absStr = nf.format(abs(amount).toLong())
    return "${if (amount < 0) "- " else ""}₹$absStr"
}

private fun parseHexColorOrDefault(hex: String, index: Int): Color {
    val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
    return parsed ?: listOf(LifeOsPalette.Rose, LifeOsPalette.Orange, LifeOsPalette.Amber, LifeOsPalette.Cyan, LifeOsPalette.Sky, LifeOsPalette.Indigo)[index % 6]
}
