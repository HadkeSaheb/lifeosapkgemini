package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DailyLogEntry
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.theme.CaveatFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val MOOD_OPTIONS = listOf(
    Triple("great", "😄", "GREAT"),
    Triple("good", "🙂", "GOOD"),
    Triple("neutral", "😐", "NEUTRAL"),
    Triple("bad", "☹️", "BAD"),
    Triple("terrible", "😫", "TERRIBLE")
)

private val AVAILABLE_TAGS = listOf("#DeepWork", "#Coding", "#Workout", "#Stoic", "#Reading", "#Sprint", "#Recovery", "#Reflect")

@Composable
fun DailyLogScreen(
    initialDate: String?,
    dailyLogs: Map<String, DailyLogEntry>,
    kaizenRefreshTick: Int,
    isKaizenCompounded: (String) -> Boolean,
    onToggleKaizen: (String) -> Unit,
    onSaveEntry: (String, DailyLogEntry) -> Unit,
    onClearEntry: (String) -> Unit,
    exportDayJson: (String) -> String,
    exportMonthJson: (Int, Int) -> String
) {
    val colors = LocalLifeOsColors.current
    var currentDate by remember(initialDate) {
        mutableStateOf(
            initialDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        )
    }
    val dateString = currentDate.toString()
    val storedEntry = dailyLogs[dateString] ?: DailyLogEntry()

    var mood by remember(dateString, storedEntry) { mutableStateOf(storedEntry.mood) }
    var sleep by remember(dateString, storedEntry) { mutableStateOf(storedEntry.sleep) }
    var focusedTime by remember(dateString, storedEntry) { mutableStateOf(storedEntry.focusedTime) }
    var summary by remember(dateString, storedEntry) { mutableStateOf(storedEntry.summary) }
    var tags by remember(dateString, storedEntry) { mutableStateOf(storedEntry.tags) }
    var victory by remember(dateString, storedEntry) { mutableStateOf(storedEntry.highlights.getOrElse(0) { "" }) }
    var insight by remember(dateString, storedEntry) { mutableStateOf(storedEntry.highlights.getOrElse(1) { "" }) }
    var anchor by remember(dateString, storedEntry) { mutableStateOf(storedEntry.highlights.getOrElse(2) { "" }) }

    var showZen by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }
    var showJson by remember { mutableStateOf(false) }
    var chartTab by remember { mutableStateOf("both") }

    fun persistNow(
        m: String = mood,
        s: String = sleep,
        f: String = focusedTime,
        sum: String = summary,
        t: List<String> = tags,
        v: String = victory,
        i: String = insight,
        a: String = anchor
    ) {
        onSaveEntry(dateString, DailyLogEntry(m, s, f, sum, t, listOf(v, i, a)))
    }

    val coverBg = if (colors.isDark) LifeOsPalette.CoverSiennaDark else LifeOsPalette.CoverSiennaLight

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("daily_log_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Date Cover Header + 7-Day Strip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = coverBg,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            SectionKicker("DAILY LOG", Icons.AutoMirrored.Filled.MenuBook)
                            Text(
                                currentDate.format(DateTimeFormatter.ofPattern("EEEE")).uppercase(),
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.ink
                            )
                            Text(
                                currentDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.sub
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.panel,
                            border = BorderStroke(1.dp, colors.edge)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    currentDate.format(DateTimeFormatter.ofPattern("MMM")).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.goldInk
                                )
                                Text(
                                    "%02d".format(currentDate.dayOfMonth),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = colors.ink
                                )
                            }
                        }
                    }

                    // 7-Day Horizon Strip
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        for (offset in -3..3) {
                            val wd = currentDate.plusDays(offset.toLong())
                            val wdKey = wd.toString()
                            val hasEntry = dailyLogs[wdKey]?.let {
                                it.summary.isNotBlank() || it.mood.isNotBlank() || it.sleep.isNotBlank()
                            } ?: false
                            val isSelected = offset == 0
                            Surface(
                                onClick = { currentDate = wd },
                                modifier = Modifier.weight(1f).testTag("week_day_$wdKey"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) colors.gold else colors.panel,
                                border = BorderStroke(1.dp, if (isSelected) colors.gold else colors.edge)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        wd.format(DateTimeFormatter.ofPattern("EEE")).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) LifeOsPalette.FeatureInk else colors.sub
                                    )
                                    Text(
                                        "${wd.dayOfMonth}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) LifeOsPalette.FeatureInk else colors.ink
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    hasEntry && isSelected -> LifeOsPalette.FeatureInk
                                                    hasEntry -> LifeOsPalette.Emerald
                                                    else -> Color.Transparent
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Date Controls & Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(onClick = { currentDate = currentDate.minusDays(1) }, modifier = Modifier.testTag("prev_day_button")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                            }
                            FilledTonalIconButton(onClick = { currentDate = currentDate.plusDays(1) }, modifier = Modifier.testTag("next_day_button")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                            }
                            if (currentDate != LocalDate.now()) {
                                OutlinedButton(onClick = { currentDate = LocalDate.now() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Today")
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showArchive = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("open_archive_button")
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Archive")
                            }
                            IconButton(onClick = { showJson = true }, modifier = Modifier.testTag("daily_log_json_button")) {
                                Icon(Icons.Default.Code, contentDescription = "Export Daily Log JSON", tint = colors.ink)
                            }
                        }
                    }
                }
            }
        }

        // 2. Mood & Sleep / Focus Check-in
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("HOW DID YOU FEEL?", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MOOD_OPTIONS.forEach { (id, emoji, label) ->
                            val selected = mood == id
                            Surface(
                                onClick = {
                                    val next = if (selected) "" else id
                                    mood = next
                                    persistNow(m = next)
                                },
                                modifier = Modifier.weight(1f).testTag("mood_$id"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.gold.copy(alpha = 0.2f) else colors.paper,
                                border = BorderStroke(1.dp, if (selected) colors.gold else colors.edge)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(emoji, fontSize = 20.sp)
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.goldInk else colors.sub)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.edge)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricStepperCard(
                            title = "SLEEP",
                            value = sleep,
                            unit = "hrs",
                            accent = LifeOsPalette.Indigo,
                            icon = Icons.Default.Bedtime,
                            onValueChange = {
                                sleep = it
                                persistNow(s = it)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricStepperCard(
                            title = "FOCUS",
                            value = focusedTime,
                            unit = "hrs",
                            accent = LifeOsPalette.Emerald,
                            icon = Icons.Default.Timer,
                            onValueChange = {
                                focusedTime = it
                                persistNow(f = it)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Journal Editor + Tags + Highlights
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        SectionKicker("JOURNAL & HIGHLIGHTS", Icons.Default.Edit, LifeOsPalette.Amber)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = { showZen = true },
                                modifier = Modifier.testTag("open_zen_button")
                            ) {
                                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Zen Mode")
                            }
                            if (summary.isNotBlank() || mood.isNotBlank()) {
                                IconButton(onClick = {
                                    mood = ""; sleep = ""; focusedTime = ""; summary = ""; tags = emptyList()
                                    victory = ""; insight = ""; anchor = ""
                                    onClearEntry(dateString)
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Clear day", tint = LifeOsPalette.Rose)
                                }
                            }
                        }
                    }

                    // Tag chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AVAILABLE_TAGS.take(4).forEach { tag ->
                            val active = tags.contains(tag)
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = if (active) tags - tag else tags + tag
                                    tags = next
                                    persistNow(t = next)
                                },
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = summary,
                        onValueChange = {
                            summary = it
                            persistNow(sum = it)
                        },
                        label = { Text("What do you want to remember about this day?") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp).testTag("daily_journal_input")
                    )

                    OutlinedTextField(
                        value = victory,
                        onValueChange = { victory = it; persistNow(v = it) },
                        label = { Text("Top Victory") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = insight,
                        onValueChange = { insight = it; persistNow(i = it) },
                        label = { Text("Key Insight") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = anchor,
                        onValueChange = { anchor = it; persistNow(a = it) },
                        label = { Text("Tomorrow's Anchor Priority") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4. Kaizen Mountain Card (1% Better Everyday)
        item {
            val compounded = remember(kaizenRefreshTick, dateString) { isKaizenCompounded(dateString) }
            Surface(
                onClick = { onToggleKaizen(dateString) },
                modifier = Modifier.fillMaxWidth().height(172.dp).testTag("kaizen_mountain_card"),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, if (compounded) LifeOsPalette.Emerald else colors.edge)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(R.drawable.img_mountain_kaizen),
                        contentDescription = "Dark Mountain Kaizen Backdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(Color(0xB8000000), Color(0x40000000))))
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                        shape = RoundedCornerShape(100.dp),
                        color = if (compounded) LifeOsPalette.Emerald.copy(alpha = 0.25f) else Color(0x88000000),
                        border = BorderStroke(1.dp, if (compounded) LifeOsPalette.Emerald else Color(0x33FFFFFF))
                    ) {
                        Text(
                            text = if (compounded) "✓ 1% SECURED TODAY" else "KAIZEN EDGE · TAP TO COMMIT",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = if (compounded) Color(0xFF6EE7B7) else Color.White
                        )
                    }
                    Column(
                        modifier = Modifier.align(Alignment.CenterEnd).padding(22.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("1% Better", fontFamily = CaveatFamily, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Everyday", fontFamily = CaveatFamily, fontSize = 32.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, color = LifeOsPalette.Sky)
                        Text("1.01^365 = 37.8x", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = Color(0xFFD4D4D8))
                    }
                }
            }
        }

        // 5. Monthly Mood Breakdown & Sleep / Focus Trends Canvas Charts
        item {
            val ym = YearMonth.from(currentDate)
            val prefix = "%04d-%02d-".format(ym.year, ym.monthValue)
            val monthEntries = remember(dailyLogs, prefix) {
                (1..ym.lengthOfMonth()).map { day ->
                    val k = "$prefix%02d".format(day)
                    val e = dailyLogs[k]
                    Triple(
                        day,
                        e?.sleep?.toFloatOrNull() ?: 0f,
                        e?.focusedTime?.toFloatOrNull() ?: 0f
                    )
                }
            }
            val avgSleep = remember(monthEntries) {
                val vals = monthEntries.map { it.second }.filter { it > 0f }
                if (vals.isEmpty()) "0.0" else "%.1f".format(vals.average())
            }
            val avgFocus = remember(monthEntries) {
                val vals = monthEntries.map { it.third }.filter { it > 0f }
                if (vals.isEmpty()) "0.0" else "%.1f".format(vals.average())
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        SectionKicker("MONTHLY TRENDS · ${ym.month.name}", Icons.Default.TrendingUp, LifeOsPalette.Emerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("both", "focus", "sleep").forEach { tab ->
                                FilterChip(
                                    selected = chartTab == tab,
                                    onClick = { chartTab = tab },
                                    label = { Text(tab.replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                    }

                    if (chartTab == "both" || chartTab == "focus") {
                        Text("Focused Hours (Avg ${avgFocus}h/day)", style = MaterialTheme.typography.titleMedium, color = LifeOsPalette.Emerald)
                        TrendAreaCanvas(
                            values = monthEntries.map { it.third },
                            strokeColor = LifeOsPalette.Emerald
                        )
                    }
                    if (chartTab == "both" || chartTab == "sleep") {
                        Text("Sleep Hours (Avg ${avgSleep}h/night)", style = MaterialTheme.typography.titleMedium, color = LifeOsPalette.Indigo)
                        TrendAreaCanvas(
                            values = monthEntries.map { it.second },
                            strokeColor = LifeOsPalette.Indigo
                        )
                    }
                }
            }
        }
    }

    if (showZen) {
        DailyLogZenModal(
            dateString = dateString,
            summary = summary,
            onChangeSummary = {
                summary = it
                persistNow(sum = it)
            },
            onDismiss = { showZen = false }
        )
    }

    if (showArchive) {
        DailyLogArchiveModal(
            dailyLogs = dailyLogs,
            onSelectDate = { currentDate = it },
            onDismiss = { showArchive = false }
        )
    }

    if (showJson) {
        JsonSyncDialog(
            title = "Daily Log Export",
            targetFileLabel = "$dateString & ${currentDate.month.name} ${currentDate.year}",
            jsonContent = exportMonthJson(currentDate.year, currentDate.monthValue),
            accentColor = LifeOsPalette.Amber,
            onDismiss = { showJson = false },
            onImportJson = { false }
        )
    }
}

@Composable
private fun MetricStepperCard(
    title: String,
    value: String,
    unit: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLifeOsColors.current
    val num = value.toFloatOrNull() ?: 0f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.paper,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = colors.sub)
            }
            Text(
                text = if (value.isBlank()) "0 $unit" else "$value $unit",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val next = (num - 0.5f).coerceAtLeast(0f)
                        onValueChange(if (next % 1f == 0f) "${next.toInt()}" else "$next")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    contentPadding = PaddingValues(0.dp)
                ) { Text("-0.5") }
                OutlinedButton(
                    onClick = {
                        val next = (num + 0.5f).coerceAtMost(24f)
                        onValueChange(if (next % 1f == 0f) "${next.toInt()}" else "$next")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    contentPadding = PaddingValues(0.dp)
                ) { Text("+0.5") }
            }
        }
    }
}

@Composable
private fun TrendAreaCanvas(
    values: List<Float>,
    strokeColor: Color
) {
    val colors = LocalLifeOsColors.current
    val maxVal = (values.maxOrNull() ?: 10f).coerceAtLeast(8f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.paper)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width
        val path = Path()
        val fillPath = Path()

        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - ((v / maxVal) * size.height)
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == values.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.32f), Color.Transparent))
        )
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        values.forEachIndexed { idx, v ->
            if (v > 0f) {
                val x = idx * stepX
                val y = size.height - ((v / maxVal) * size.height)
                drawCircle(color = strokeColor, radius = 3.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}
