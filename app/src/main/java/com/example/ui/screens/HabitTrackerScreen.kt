package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HabitItem
import com.example.data.model.HabitStore
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val HABIT_COLORS = listOf(
    "#10b981", "#06b6d4", "#8b5cf6", "#f59e0b", "#f43f5e", "#ec4899", "#3b82f6", "#14b8a6", "#ffda55"
)

@Composable
fun HabitTrackerScreen(
    habitStore: HabitStore,
    json: Json,
    onAddHabit: (String, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onToggleCompletion: (String, String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current
    val today = remember { LocalDate.now() }
    var selectedDay by remember { mutableStateOf(today) }
    val selectedDayStr = selectedDay.toString()

    var showManageDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var newHabitName by remember { mutableStateOf("") }
    var newHabitColor by remember { mutableStateOf(HABIT_COLORS.first()) }

    val habits = habitStore.habits
    val completions = habitStore.completions
    val dayCompletions = completions[selectedDayStr].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("habit_tracker_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Cover Header + Ridge Artwork
        item {
            CollectionCoverHeader(
                title = "Habit Tracker",
                subtitle = "Daily rituals, consistency curves & streak telemetry.",
                actionLabel = "Add habit",
                onAdd = { showManageDialog = true },
                coverColorDark = LifeOsPalette.CoverForestDark,
                coverColorLight = LifeOsPalette.CoverForestLight,
                accentColor = LifeOsPalette.MintFg,
                onCopyJson = { copyTextToClipboard(context, json.encodeToString(habitStore), "habit.json") },
                onOpenJsonSync = { showJsonDialog = true }
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.panel.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(R.drawable.img_habit_ridge),
                            contentDescription = "Habit Ridge Landscape",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x70000000)))
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ACTIVE RITUALS", style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.MintFg)
                                Text("${habits.size} Habits Tracked", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            }
                            Text(
                                "${dayCompletions.size}/${habits.size}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.headlineLarge,
                                color = LifeOsPalette.MintFg
                            )
                        }
                    }
                }
            }
        }

        // 2. Selected Day Ritual Checklist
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
                        Column {
                            SectionKicker("RITUAL CHECKLIST", Icons.Default.CheckCircle, LifeOsPalette.Emerald)
                            Text(selectedDay.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                        }
                        if (selectedDay != today) {
                            TextButton(onClick = { selectedDay = today }) { Text("Today") }
                        }
                    }

                    if (habits.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.paper,
                            border = BorderStroke(1.dp, colors.edge)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No habits defined yet.", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Button(onClick = { showManageDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Create First Habit")
                                }
                            }
                        }
                    } else {
                        habits.forEach { habit ->
                            val isDone = dayCompletions.contains(habit.id)
                            val dotColor = parseHexColor(habit.color)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.paper)
                                    .clickable { onToggleCompletion(selectedDayStr, habit.id) }
                                    .padding(12.dp)
                                    .testTag("habit_row_${habit.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(dotColor))
                                Text(habit.name, style = MaterialTheme.typography.titleMedium, color = colors.ink, modifier = Modifier.weight(1f))
                                Checkbox(checked = isDone, onCheckedChange = { onToggleCompletion(selectedDayStr, habit.id) })
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Bar Progress + Monthly Calendar Grid
        item {
            val weekDates = remember(selectedDay) {
                (6 downTo 0).map { selectedDay.minusDays(it.toLong()) }
            }
            val ym = YearMonth.from(selectedDay)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionKicker("WEEKLY MOMENTUM (7D)", Icons.Default.BarChart, LifeOsPalette.Cyan)

                    val maxTotal = habits.size.coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.paper)
                            .padding(12.dp)
                    ) {
                        val slotW = size.width / weekDates.size
                        val barW = slotW * 0.5f
                        weekDates.forEachIndexed { idx, d ->
                            val count = completions[d.toString()].orEmpty().size
                            val ratio = (count.toFloat() / maxTotal).coerceIn(0f, 1f)
                            val h = (size.height * ratio).coerceAtLeast(if (count > 0) 8.dp.toPx() else 2.dp.toPx())
                            val x = idx * slotW + (slotW - barW) / 2f
                            val y = size.height - h
                            drawRoundRect(
                                color = if (d == selectedDay) LifeOsPalette.Gold else LifeOsPalette.Emerald,
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    HorizontalDivider(color = colors.edge)

                    SectionKicker("MONTHLY GRID · ${ym.month.name}", Icons.Default.CalendarMonth, LifeOsPalette.Emerald)
                    val daysCount = ym.lengthOfMonth()
                    val rows = (daysCount + 6) / 7
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in 0 until 7) {
                                    val dNum = r * 7 + c + 1
                                    if (dNum <= daysCount) {
                                        val dObj = ym.atDay(dNum)
                                        val dKey = dObj.toString()
                                        val completedCnt = completions[dKey].orEmpty().size
                                        val isSel = dObj == selectedDay
                                        Surface(
                                            onClick = { selectedDay = dObj },
                                            modifier = Modifier.weight(1f).aspectRatio(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                completedCnt > 0 -> LifeOsPalette.Emerald.copy(alpha = (0.18f + 0.14f * completedCnt).coerceAtMost(0.55f))
                                                else -> colors.paper
                                            },
                                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) colors.gold else colors.edge)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("$dNum", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.ink)
                                            }
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Manage Habits Dialog
    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            title = { Text("Manage Habits") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newHabitName,
                        onValueChange = { newHabitName = it },
                        label = { Text("New Habit Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_habit_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HABIT_COLORS.take(6).forEach { hex ->
                            val c = parseHexColor(hex)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .clickable { newHabitColor = hex }
                                    .let {
                                        if (newHabitColor == hex) it.padding(2.dp) else it
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (newHabitColor == hex) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (newHabitName.isNotBlank()) {
                                onAddHabit(newHabitName, newHabitColor)
                                newHabitName = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_habit_confirm_button")
                    ) { Text("Add Habit") }

                    habits.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(h.name, style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { onDeleteHabit(h.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ${h.name}", tint = LifeOsPalette.Rose)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) { Text("Done") }
            }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Habit Tracker Sync",
            targetFileLabel = "data/habit.json",
            jsonContent = json.encodeToString(habitStore),
            accentColor = LifeOsPalette.MintFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

fun parseHexColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(LifeOsPalette.Emerald)
}
