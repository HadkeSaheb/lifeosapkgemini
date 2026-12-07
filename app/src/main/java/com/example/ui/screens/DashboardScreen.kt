package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.*
import com.example.ui.components.SectionKicker
import com.example.ui.navigation.LifeSection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun DashboardScreen(
    dailyLogs: Map<String, DailyLogEntry>,
    keyEvents: Map<String, KeyEventItem>,
    habitStore: HabitStore,
    rulebook: RulebookStore,
    todos: List<DashboardTodo>,
    primaryIntent: String,
    heightCm: String,
    weightKg: String,
    waterGlasses: Int,
    onUpdateIntent: (String) -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onUpdateVitals: (String, String) -> Unit,
    onSetWaterGlasses: (Int) -> Unit,
    onToggleHabitToday: (String, String) -> Unit,
    onOpenDailyLog: (String) -> Unit,
    onNavigateSection: (LifeSection) -> Unit
) {
    val colors = LocalLifeOsColors.current
    val today = remember { LocalDate.now() }
    val todayStr = remember { today.toString() }
    val dayOfYear = today.dayOfYear
    val totalDaysInYear = if (today.isLeapYear) 366 else 365
    val yearProgressPct = ((dayOfYear.toFloat() / totalDaysInYear) * 100).toInt()
    val loggedThisYear = remember(dailyLogs, today.year) {
        val prefix = "${today.year}-"
        dailyLogs.count { (k, v) ->
            k.startsWith(prefix) && (v.summary.isNotBlank() || v.mood.isNotBlank() || v.sleep.isNotBlank() || v.focusedTime.isNotBlank())
        }
    }

    var newTodoText by remember { mutableStateOf("") }
    var editingIntent by remember { mutableStateOf(false) }
    var intentDraft by remember(primaryIntent) { mutableStateOf(primaryIntent) }
    var editingVitals by remember { mutableStateOf(false) }
    var heightDraft by remember(heightCm) { mutableStateOf(heightCm) }
    var weightDraft by remember(weightKg) { mutableStateOf(weightKg) }
    var ruleIndex by remember { mutableIntStateOf(0) }
    var selectedCalendarMonth by remember { mutableIntStateOf(today.monthValue) }
    var selectedEventDetail by remember { mutableStateOf<Pair<String, KeyEventItem>?>(null) }

    val birthDate = remember { LocalDate.of(2008, 4, 11) }
    val agePeriod = remember(today) { Period.between(birthDate, today) }
    val totalDaysAlive = remember(today) { ChronoUnit.DAYS.between(birthDate, today) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Greeting Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionKicker(
                    text = today.format(DateTimeFormatter.ofPattern("EEEE · dd MMM yyyy")),
                    icon = Icons.Default.AutoAwesome
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HEY,", style = MaterialTheme.typography.displayLarge, color = colors.ink)
                    Text("ATHARVA.", style = MaterialTheme.typography.displayLarge, color = colors.goldInk)
                }
            }
        }

        // 2. Hero Feature Cards (Today's Log + Year in View)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Today's Daily Log Gold Feature Card
                Surface(
                    onClick = { onOpenDailyLog(todayStr) },
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_today_log_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = LifeOsPalette.Gold,
                    border = BorderStroke(1.dp, Color(0x33000000))
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(0.72f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionKicker("DAILY CHRONICLE", Icons.AutoMirrored.Filled.MenuBook, LifeOsPalette.FeatureInk)
                            Text("TODAY'S\nDAILY LOG", style = MaterialTheme.typography.displayMedium, color = LifeOsPalette.FeatureInk)
                            val todayEntry = dailyLogs[todayStr]
                            Text(
                                text = if (todayEntry != null && todayEntry.summary.isNotBlank()) {
                                    "Entry logged · ${todayEntry.summary.take(54)}..."
                                } else "Capture your mood, sleep, focus & highlights.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF3E3824)
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xFF22221C)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Open Entry", color = Color(0xFFFFF8DF), style = MaterialTheme.typography.labelLarge)
                                    Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color(0xFFFFF8DF), modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        // Decorative tilted book art on right
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(width = 86.dp, height = 116.dp)
                                .rotate(11f)
                                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, bottomStart = 4.dp))
                                .background(Color(0xFF272922))
                                .border(2.dp, Color(0xFF22231E), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("LOG\n${today.dayOfMonth}", color = LifeOsPalette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 16.sp)
                                Text("${today.year}", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = LifeOsPalette.Gold)
                            }
                        }
                    }
                }

                // Year-in-View Lilac Card
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_year_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = LifeOsPalette.LilacCard,
                    border = BorderStroke(1.dp, Color(0x33000000))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                SectionKicker("YEAR IN VIEW", Icons.Default.CalendarMonth, LifeOsPalette.LilacCardInk)
                                Text(
                                    "Day $dayOfYear of $totalDaysInYear · $loggedThisYear entries logged",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LifeOsPalette.LilacCardInk.copy(alpha = 0.8f)
                                )
                            }
                            Text(
                                "$yearProgressPct%",
                                style = MaterialTheme.typography.displayMedium,
                                color = LifeOsPalette.LilacCardInk
                            )
                        }

                        // 24 skewed progress segments
                        Row(
                            modifier = Modifier.fillMaxWidth().height(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val filledCount = ((yearProgressPct / 100f) * 24).toInt().coerceIn(1, 24)
                            repeat(24) { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (idx < filledCount) LifeOsPalette.LilacBarFilled else LifeOsPalette.LilacBarEmpty)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Workspace Quick Navigation Tiles (6 tiles in 3x2 grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("WORKSPACE", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.edge)
                }

                val tiles = listOf(
                    Triple(LifeSection.HABIT_TRACKER, "Habits", Pair(LifeOsPalette.ApricotBg, LifeOsPalette.ApricotFg)),
                    Triple(LifeSection.LIFE_CHECKLIST, "Checklist", Pair(LifeOsPalette.MintBg, LifeOsPalette.MintFg)),
                    Triple(LifeSection.PLANNING, "Planning", Pair(LifeOsPalette.LilacBg, LifeOsPalette.LilacFg)),
                    Triple(LifeSection.WEALTH, "Wealth", Pair(LifeOsPalette.SandBg, LifeOsPalette.SandFg)),
                    Triple(LifeSection.RULEBOOK, "Rulebook", Pair(LifeOsPalette.SkyBg, LifeOsPalette.SkyFg)),
                    Triple(LifeSection.NOTEPAD, "Notepad", Pair(LifeOsPalette.RoseBg, LifeOsPalette.RoseFg))
                )
                val icons = listOf(
                    Icons.Default.CheckCircle,
                    Icons.Default.Checklist,
                    Icons.Default.CompassCalibration,
                    Icons.Default.AccountBalanceWallet,
                    Icons.AutoMirrored.Filled.MenuBook,
                    Icons.Default.EditNote
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rowIdx in 0..1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (colIdx in 0..2) {
                                val index = rowIdx * 3 + colIdx
                                val (section, label, palette) = tiles[index]
                                val bg = if (colors.isDark) palette.first else palette.second
                                val fg = if (colors.isDark) palette.second else palette.first
                                Surface(
                                    onClick = { onNavigateSection(section) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 96.dp)
                                        .testTag("workspace_tile_${section.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = bg
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(icons[index], contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(10.dp))
                                        Text(label.uppercase(), style = MaterialTheme.typography.headlineSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Today's Tasks & Primary Intent
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dashboard_tasks_card"),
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
                            SectionKicker("DAILY EXECUTION", Icons.Default.TaskAlt, LifeOsPalette.Emerald)
                            Text("TODAY'S TASKS", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                        }
                        val doneCount = todos.count { it.completed }
                        Text(
                            "$doneCount / ${todos.size}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = LifeOsPalette.Emerald
                        )
                    }

                    // Primary Intent Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.paper,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionKicker("PRIMARY INTENT", Icons.Default.Flag, colors.goldInk)
                                IconButton(
                                    onClick = {
                                        if (editingIntent) onUpdateIntent(intentDraft)
                                        editingIntent = !editingIntent
                                    },
                                    modifier = Modifier.size(36.dp).testTag("edit_primary_intent_button")
                                ) {
                                    Icon(
                                        if (editingIntent) Icons.Default.Check else Icons.Default.Edit,
                                        contentDescription = "Edit primary intent",
                                        tint = colors.goldInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (editingIntent) {
                                OutlinedTextField(
                                    value = intentDraft,
                                    onValueChange = { intentDraft = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(primaryIntent, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                        }
                    }

                    // Quick add task
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTodoText,
                            onValueChange = { newTodoText = it },
                            placeholder = { Text("Add task for today...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("new_todo_input")
                        )
                        FilledIconButton(
                            onClick = {
                                if (newTodoText.isNotBlank()) {
                                    onAddTodo(newTodoText)
                                    newTodoText = ""
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("add_todo_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.gold, contentColor = LifeOsPalette.FeatureInk)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add task")
                        }
                    }

                    todos.forEach { todo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.paper)
                                .clickable { onToggleTodo(todo.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = todo.completed,
                                onCheckedChange = { onToggleTodo(todo.id) }
                            )
                            Text(
                                text = todo.text,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (todo.completed) colors.sub else colors.ink,
                                textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            IconButton(onClick = { onDeleteTodo(todo.id) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Delete task", tint = colors.sub, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Profile, Age Telemetry & Daily Hydration
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dashboard_vitals_card"),
                shape = RoundedCornerShape(22.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.img_profile_thumb),
                                contentDescription = "Atharva avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(CircleShape).border(1.5.dp, colors.gold, CircleShape)
                            )
                            Column {
                                Text("ATHARVA HADKE", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                                Text(
                                    "${agePeriod.years}Y ${agePeriod.months}M ${agePeriod.days}D · ${totalDaysAlive} days",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.goldInk
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (editingVitals) onUpdateVitals(heightDraft, weightDraft)
                                editingVitals = !editingVitals
                            },
                            modifier = Modifier.testTag("edit_vitals_button")
                        ) {
                            Icon(
                                if (editingVitals) Icons.Default.Check else Icons.Default.Edit,
                                contentDescription = "Edit height and weight",
                                tint = colors.sub
                            )
                        }
                    }

                    if (editingVitals) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = heightDraft,
                                onValueChange = { heightDraft = it },
                                label = { Text("Height (cm)") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weightDraft,
                                onValueChange = { weightDraft = it },
                                label = { Text("Weight (kg)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VitalChip("HEIGHT", "$heightCm cm", Modifier.weight(1f))
                            VitalChip("WEIGHT", "$weightKg kg", Modifier.weight(1f))
                            val hMeters = (heightCm.toFloatOrNull() ?: 178f) / 100f
                            val wKg = weightKg.toFloatOrNull() ?: 68f
                            val bmi = if (hMeters > 0f) "%.1f".format(wKg / (hMeters * hMeters)) else "--"
                            VitalChip("BMI", bmi, Modifier.weight(1f))
                        }
                    }

                    // 8-cup (4.0L) Hydration Tracker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionKicker("HYDRATION (${waterGlasses * 500}ml / 4.0L)", Icons.Default.WaterDrop, LifeOsPalette.Sky)
                            Text("$waterGlasses / 8 cups", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = LifeOsPalette.Sky)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (cup in 1..8) {
                                val filled = cup <= waterGlasses
                                Surface(
                                    onClick = { onSetWaterGlasses(if (filled && cup == waterGlasses) cup - 1 else cup) },
                                    modifier = Modifier.weight(1f).height(42.dp).testTag("water_cup_$cup"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (filled) LifeOsPalette.Sky.copy(alpha = 0.25f) else colors.paper,
                                    border = BorderStroke(1.dp, if (filled) LifeOsPalette.Sky else colors.edge)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.LocalDrink,
                                            contentDescription = "Cup $cup",
                                            tint = if (filled) LifeOsPalette.Sky else colors.sub,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Core Habit Log + Daily Directive from Rulebook
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Core Habit Log Card
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_habits_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                SectionKicker("CORE HABITS", Icons.Default.Bolt, LifeOsPalette.Emerald)
                                Text("TODAY'S HABIT LOG", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                            }
                            TextButton(onClick = { onNavigateSection(LifeSection.HABIT_TRACKER) }) {
                                Text("Open All")
                            }
                        }
                        if (habitStore.habits.isEmpty()) {
                            Text(
                                "No core habits created yet. Open Habit Tracker to add your daily rituals.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.sub
                            )
                        } else {
                            val todayCompleted = habitStore.completions[todayStr].orEmpty()
                            habitStore.habits.forEach { habit ->
                                val done = todayCompleted.contains(habit.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.paper)
                                        .clickable { onToggleHabitToday(todayStr, habit.id) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(checked = done, onCheckedChange = { onToggleHabitToday(todayStr, habit.id) })
                                    Text(habit.name, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Daily Directive Card
                if (rulebook.rules.isNotEmpty()) {
                    val rule = rulebook.rules[ruleIndex % rulebook.rules.size]
                    Surface(
                        modifier = Modifier.fillMaxWidth().testTag("dashboard_directive_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionKicker("DAILY DIRECTIVE · ${rule.categoryId}", Icons.Default.Gavel, colors.goldInk)
                                IconButton(
                                    onClick = { ruleIndex = (ruleIndex + 1) % rulebook.rules.size },
                                    modifier = Modifier.testTag("next_directive_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Next rule", tint = colors.sub)
                                }
                            }
                            Text(rule.title.uppercase(), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                            if (rule.description.isNotBlank()) {
                                Text(rule.description, style = MaterialTheme.typography.bodyMedium, color = colors.sub)
                            }
                        }
                    }
                }
            }
        }

        // 7. Interactive Year Calendar Matrix
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("dashboard_year_matrix"),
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
                            SectionKicker("ARCHIVE MATRIX ${today.year}", Icons.Default.GridView, LifeOsPalette.Purple)
                            Text("YEAR CALENDAR", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                        }
                        Text("Tap any day to open log", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                    }

                    // Month selector pills (4x3 compact grid)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in 0..2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (col in 0..3) {
                                    val m = row * 4 + col + 1
                                    val ym = YearMonth.of(today.year, m)
                                    val selected = selectedCalendarMonth == m
                                    Surface(
                                        onClick = { selectedCalendarMonth = m },
                                        modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) colors.gold else colors.paper,
                                        border = BorderStroke(1.dp, if (selected) colors.gold else colors.edge)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                ym.month.name.take(3),
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) LifeOsPalette.FeatureInk else colors.ink
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Days Grid for Selected Month
                    val ym = YearMonth.of(today.year, selectedCalendarMonth)
                    val daysCount = ym.lengthOfMonth()
                    val cols = 7
                    val rowsCount = (daysCount + cols - 1) / cols
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until rowsCount) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in 0 until cols) {
                                    val d = r * cols + c + 1
                                    if (d <= daysCount) {
                                        val dateKey = "%04d-%02d-%02d".format(today.year, selectedCalendarMonth, d)
                                        val hasLog = dailyLogs[dateKey]?.let {
                                            it.summary.isNotBlank() || it.mood.isNotBlank() || it.sleep.isNotBlank()
                                        } ?: false
                                        val keyEv = keyEvents[dateKey]
                                        val isToday = dateKey == todayStr
                                        Surface(
                                            onClick = {
                                                if (keyEv != null) selectedEventDetail = dateKey to keyEv
                                                else onOpenDailyLog(dateKey)
                                            },
                                            modifier = Modifier.weight(1f).aspectRatio(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                keyEv != null -> LifeOsPalette.Amber.copy(alpha = 0.25f)
                                                hasLog -> LifeOsPalette.Emerald.copy(alpha = 0.24f)
                                                else -> colors.paper
                                            },
                                            border = BorderStroke(
                                                if (isToday) 1.5.dp else 1.dp,
                                                if (isToday) colors.gold else if (keyEv != null) LifeOsPalette.Amber else colors.edge
                                            )
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "$d",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isToday || hasLog) FontWeight.Bold else FontWeight.Normal,
                                                    color = colors.ink
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Key Events Quick List for Month
                    val monthEvents = keyEvents.filterKeys { it.startsWith("%04d-%02d-".format(today.year, selectedCalendarMonth)) }
                    monthEvents.forEach { (dateKey, ev) ->
                        Surface(
                            onClick = { onOpenDailyLog(dateKey) },
                            shape = RoundedCornerShape(12.dp),
                            color = LifeOsPalette.Amber.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LifeOsPalette.Amber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$dateKey · ${ev.title}", style = MaterialTheme.typography.titleMedium, color = LifeOsPalette.Amber)
                                    if (ev.note.isNotBlank()) {
                                        Text(ev.note, style = MaterialTheme.typography.bodySmall, color = colors.sub)
                                    }
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Open day log", tint = LifeOsPalette.Amber)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedEventDetail?.let { (dateKey, ev) ->
        AlertDialog(
            onDismissRequest = { selectedEventDetail = null },
            title = { Text(ev.title) },
            text = { Text("$dateKey\n\n${ev.note}") },
            confirmButton = {
                Button(onClick = {
                    selectedEventDetail = null
                    onOpenDailyLog(dateKey)
                }) { Text("Open Daily Log") }
            },
            dismissButton = {
                TextButton(onClick = { selectedEventDetail = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun VitalChip(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.paper,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.sub)
            Text(value, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        }
    }
}
