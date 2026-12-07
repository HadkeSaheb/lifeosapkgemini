package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChallengeItem
import com.example.data.model.ChallengesStore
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
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private data class ChallengeCategoryStyle(
    val key: String,
    val label: String,
    val accent: Color
)

private val CHALLENGE_CATEGORIES = listOf(
    ChallengeCategoryStyle("fitness", "Fitness", LifeOsPalette.Emerald),
    ChallengeCategoryStyle("focus", "Focus", LifeOsPalette.Indigo),
    ChallengeCategoryStyle("detox", "Detox", LifeOsPalette.Rose),
    ChallengeCategoryStyle("learning", "Learning", LifeOsPalette.Cyan),
    ChallengeCategoryStyle("wealth", "Wealth", LifeOsPalette.Amber),
    ChallengeCategoryStyle("life", "Life", LifeOsPalette.Gold)
)

private data class EnrichedChallenge(
    val item: ChallengeItem,
    val allDates: List<String>,
    val completedCount: Int,
    val totalDays: Int,
    val progressPct: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val status: String // "active" | "upcoming" | "completed"
)

@Composable
fun ChallengesScreen(
    store: ChallengesStore,
    json: Json,
    onSaveChallenge: (ChallengeItem) -> Unit,
    onDeleteChallenge: (String) -> Unit,
    onToggleCheckIn: (String, String) -> Unit,
    onClaimReward: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current
    val todayStr = remember { LocalDate.now().toString() }

    var statusFilter by remember { mutableStateOf("all") }
    var categoryFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingChallenge by remember { mutableStateOf<ChallengeItem?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val enriched = remember(store.challenges, todayStr) {
        store.challenges.map { item ->
            val dates = buildChallengeDateRange(item.startDate, item.endDate)
            val total = dates.size.coerceAtLeast(1)
            val validCompleted = item.completedDates.filter { dates.contains(it) }
            val pct = ((validCompleted.size.toFloat() / total) * 100).toInt().coerceIn(0, 100)
            val (curStreak, bestStreak) = calculateChallengeStreaks(dates, validCompleted, todayStr)
            val status = when {
                pct >= 100 || (item.endDate.isNotBlank() && item.endDate < todayStr) -> "completed"
                item.startDate.isNotBlank() && item.startDate > todayStr -> "upcoming"
                else -> "active"
            }
            EnrichedChallenge(
                item = item,
                allDates = dates,
                completedCount = validCompleted.size,
                totalDays = total,
                progressPct = pct,
                currentStreak = curStreak,
                bestStreak = bestStreak,
                status = status
            )
        }
    }

    val filtered = remember(enriched, statusFilter, categoryFilter, searchQuery) {
        enriched.filter { ec ->
            val statusOk = statusFilter == "all" || ec.status == statusFilter
            val catOk = categoryFilter == "all" || ec.item.category.equals(categoryFilter, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val searchOk = q.isEmpty() ||
                ec.item.title.lowercase().contains(q) ||
                ec.item.description.lowercase().contains(q) ||
                ec.item.reward.lowercase().contains(q)
            statusOk && catOk && searchOk
        }
    }

    val activeCount = enriched.count { it.status == "active" }
    val totalCheckIns = enriched.sumOf { it.completedCount }
    val topStreak = enriched.maxOfOrNull { it.bestStreak } ?: 0
    val claimedRewards = enriched.count { it.item.rewardClaimed }
    val totalRewards = enriched.count { it.item.reward.isNotBlank() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("challenges_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Challenges",
                subtitle = "Time-boxed discipline sprints, streaks & milestone rewards.",
                actionLabel = "New challenge",
                onAdd = {
                    editingChallenge = null
                    showCreateDialog = true
                },
                coverColorDark = LifeOsPalette.CoverOchreDark,
                coverColorLight = LifeOsPalette.CoverOchreLight,
                accentColor = LifeOsPalette.Gold,
                onCopyJson = {
                    copyTextToClipboard(context, json.encodeToString(store), "Challenges JSON")
                    statusBanner = "Challenges JSON copied to clipboard"
                },
                onOpenJsonSync = { showJsonDialog = true }
            )
        }

        if (statusBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LifeOsPalette.Emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LifeOsPalette.Emerald.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(statusBanner!!, style = MaterialTheme.typography.bodySmall, color = LifeOsPalette.Emerald)
                        IconButton(onClick = { statusBanner = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss message", tint = colors.sub, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // KPI Telemetry Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChallengeMetricTile("ACTIVE SPRINTS", "$activeCount", Icons.Default.TrackChanges, LifeOsPalette.Gold, Modifier.weight(1f))
                    ChallengeMetricTile("TOTAL CHECK-INS", "$totalCheckIns", Icons.Default.DoneAll, LifeOsPalette.Emerald, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChallengeMetricTile("BEST STREAK", "${topStreak}d", Icons.Default.LocalFireDepartment, LifeOsPalette.Orange, Modifier.weight(1f))
                    ChallengeMetricTile("REWARDS CLAIMED", "$claimedRewards / $totalRewards", Icons.Default.CardGiftcard, LifeOsPalette.Cyan, Modifier.weight(1f))
                }
            }
        }

        // Search, Status Tabs & Category Filter Chips
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search challenges, rules or rewards...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challenge_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("all" to "All", "active" to "Active", "upcoming" to "Upcoming", "completed" to "Finished").forEach { (key, label) ->
                            val count = if (key == "all") enriched.size else enriched.count { it.status == key }
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text("$label ($count)") },
                                modifier = Modifier.testTag("challenge_status_chip_$key")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = categoryFilter == "all",
                            onClick = { categoryFilter = "all" },
                            label = { Text("All Categories") }
                        )
                        CHALLENGE_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat.key,
                                onClick = { categoryFilter = cat.key },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }
        }

        // Challenge Cards
        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = colors.gold, modifier = Modifier.size(40.dp))
                        Text(
                            if (store.challenges.isEmpty()) "No active challenges yet" else "No matching challenges",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Button(
                            onClick = {
                                if (store.challenges.isEmpty()) {
                                    editingChallenge = null
                                    showCreateDialog = true
                                } else {
                                    searchQuery = ""
                                    statusFilter = "all"
                                    categoryFilter = "all"
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (store.challenges.isEmpty()) "Launch First Challenge" else "Clear Filters")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.item.id }) { ec ->
                ChallengeTicketCard(
                    ec = ec,
                    todayStr = todayStr,
                    onEdit = {
                        editingChallenge = ec.item
                        showCreateDialog = true
                    },
                    onDelete = { onDeleteChallenge(ec.item.id) },
                    onToggleCheckIn = { d -> onToggleCheckIn(ec.item.id, d) },
                    onClaimReward = {
                        onClaimReward(ec.item.id)
                        statusBanner = "Reward claimed for ${ec.item.title}!"
                    }
                )
            }
        }
    }

    if (showCreateDialog) {
        ChallengeEditorDialog(
            existing = editingChallenge,
            todayStr = todayStr,
            onDismiss = { showCreateDialog = false },
            onSave = { item ->
                onSaveChallenge(item)
                showCreateDialog = false
            }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Challenges Data Sync",
            targetFileLabel = "data/challenges.json",
            jsonContent = json.encodeToString(store),
            accentColor = LifeOsPalette.Gold,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun ChallengeMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalLifeOsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(value, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleLarge, color = colors.ink, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.sub)
            }
        }
    }
}

@Composable
private fun ChallengeTicketCard(
    ec: EnrichedChallenge,
    todayStr: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleCheckIn: (String) -> Unit,
    onClaimReward: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    val catStyle = CHALLENGE_CATEGORIES.find { it.key.equals(ec.item.category, ignoreCase = true) } ?: CHALLENGE_CATEGORIES.last()
    var showAllDates by remember { mutableStateOf(false) }
    val checkedToday = ec.item.completedDates.contains(todayStr)
    val todayInRange = ec.allDates.contains(todayStr)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_card_${ec.item.id}"),
        shape = RoundedCornerShape(22.dp),
        color = colors.panel,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = catStyle.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, catStyle.accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = catStyle.label.uppercase(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = catStyle.accent
                        )
                    }
                    Text(
                        text = when {
                            ec.progressPct >= 100 -> "COMPLETE"
                            ec.status == "completed" -> "ENDED"
                            else -> ec.status.uppercase()
                        },
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ec.progressPct >= 100) LifeOsPalette.Emerald else colors.sub
                    )
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_challenge_${ec.item.id}")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit challenge", tint = colors.sub, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_challenge_${ec.item.id}")) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete challenge", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ec.item.title, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                if (ec.item.description.isNotBlank()) {
                    Text(ec.item.description, style = MaterialTheme.typography.bodySmall, color = colors.sub)
                }
            }

            // Dates & Streak
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.sub, modifier = Modifier.size(14.dp))
                    Text(
                        "${formatChallengeShortDate(ec.item.startDate)} – ${formatChallengeShortDate(ec.item.endDate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.sub
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = LifeOsPalette.Orange, modifier = Modifier.size(16.dp))
                    Text(
                        "${ec.currentStreak}d streak",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = LifeOsPalette.Orange
                    )
                }
            }

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${ec.completedCount} / ${ec.totalDays} days", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Text("${ec.progressPct}%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = catStyle.accent, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { ec.progressPct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(100.dp)),
                    color = catStyle.accent,
                    trackColor = colors.paper
                )
            }

            // Quick Today Check-In Button
            if (todayInRange) {
                Button(
                    onClick = { onToggleCheckIn(todayStr) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("checkin_today_${ec.item.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (checkedToday) LifeOsPalette.Emerald else colors.paper,
                        contentColor = if (checkedToday) Color(0xFF042218) else colors.ink
                    ),
                    border = if (checkedToday) null else BorderStroke(1.dp, colors.edge),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(if (checkedToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (checkedToday) "Checked In Today" else "Check In Today", fontWeight = FontWeight.Bold)
                }
            }

            // Expandable Daily Check-Ins Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showAllDates = !showAllDates }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daily check-ins (${ec.allDates.size} days)", style = MaterialTheme.typography.labelMedium, color = colors.sub)
                Icon(if (showAllDates) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = "Toggle check-in dates", tint = colors.sub)
            }

            if (showAllDates && ec.allDates.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ec.allDates.forEach { d ->
                        val isDone = ec.item.completedDates.contains(d)
                        val isToday = d == todayStr
                        Surface(
                            onClick = { onToggleCheckIn(d) },
                            modifier = Modifier.size(width = 48.dp, height = 52.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDone) catStyle.accent.copy(alpha = 0.25f) else colors.paper,
                            border = BorderStroke(
                                if (isToday) 1.5.dp else 1.dp,
                                if (isDone) catStyle.accent else if (isToday) colors.gold else colors.edge
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(formatChallengeShortDate(d).take(3), style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                Text(
                                    d.takeLast(2),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isDone) catStyle.accent else colors.ink
                                )
                            }
                        }
                    }
                }
            }

            // Reward Footer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.paper,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = LifeOsPalette.Gold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("REWARD", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                        Text(
                            ec.item.reward.ifBlank { "Personal mastery achievement" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (ec.item.rewardClaimed) {
                        Surface(shape = RoundedCornerShape(100.dp), color = LifeOsPalette.Emerald.copy(alpha = 0.16f)) {
                            Text(
                                "CLAIMED",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = LifeOsPalette.Emerald
                            )
                        }
                    } else if (ec.progressPct >= 100 && ec.item.reward.isNotBlank()) {
                        Button(
                            onClick = onClaimReward,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("claim_reward_${ec.item.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = LifeOsPalette.Gold, contentColor = LifeOsPalette.FeatureInk)
                        ) {
                            Text("Claim", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeEditorDialog(
    existing: ChallengeItem?,
    todayStr: String,
    onDismiss: () -> Unit,
    onSave: (ChallengeItem) -> Unit
) {
    val colors = LocalLifeOsColors.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "focus") }
    var presetDays by remember { mutableIntStateOf(7) }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { todayStr } ?: todayStr) }
    var endDate by remember { mutableStateOf(existing?.endDate?.ifBlank { addDaysToStr(todayStr, 6) } ?: addDaysToStr(todayStr, 6)) }
    var reward by remember { mutableStateOf(existing?.reward ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (existing != null) "Edit Challenge" else "New Challenge Sprint",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub)
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelMedium, color = LifeOsPalette.Rose)
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Challenge Title *") },
                    placeholder = { Text("e.g. 30 Days Zero Sugar & 10k Steps") },
                    modifier = Modifier.fillMaxWidth().testTag("challenge_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Daily Non-Negotiables") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionKicker("CATEGORY")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CHALLENGE_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat.key,
                            onClick = { category = cat.key },
                            label = { Text(cat.label) }
                        )
                    }
                }

                SectionKicker("DURATION PRESETS")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7 to "7d", 14 to "14d", 21 to "21d", 30 to "30d", 90 to "90d").forEach { (days, label) ->
                        FilterChip(
                            selected = presetDays == days,
                            onClick = {
                                presetDays = days
                                endDate = addDaysToStr(startDate, days - 1)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = {
                            startDate = it
                            if (runCatching { LocalDate.parse(it) }.isSuccess) {
                                endDate = addDaysToStr(it, presetDays - 1)
                            }
                        },
                        label = { Text("Start (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it },
                    label = { Text("Reward Upon Completion") },
                    placeholder = { Text("e.g. Weekend trip, Headphones...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val sParsed = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()
                            val eParsed = runCatching { LocalDate.parse(endDate.trim()) }.getOrNull()
                            if (title.isBlank()) {
                                errorMsg = "Title is required."
                            } else if (sParsed == null || eParsed == null || eParsed.isBefore(sParsed)) {
                                errorMsg = "Enter valid dates (YYYY-MM-DD) where end >= start."
                            } else {
                                onSave(
                                    ChallengeItem(
                                        id = existing?.id ?: "chal_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        description = description.trim(),
                                        category = category,
                                        startDate = startDate.trim(),
                                        endDate = endDate.trim(),
                                        reward = reward.trim(),
                                        rewardClaimed = existing?.rewardClaimed ?: false,
                                        completedDates = existing?.completedDates ?: emptyList(),
                                        createdAt = existing?.createdAt?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_challenge_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = LifeOsPalette.Gold, contentColor = LifeOsPalette.FeatureInk)
                    ) {
                        Text(if (existing != null) "Save Changes" else "Launch Sprint", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun addDaysToStr(dateStr: String, days: Int): String {
    val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: LocalDate.now()
    return parsed.plusDays(days.toLong()).toString()
}

private fun buildChallengeDateRange(start: String, end: String): List<String> {
    val s = runCatching { LocalDate.parse(start) }.getOrNull() ?: return emptyList()
    val e = runCatching { LocalDate.parse(end) }.getOrNull() ?: return emptyList()
    if (e.isBefore(s)) return emptyList()
    val count = ChronoUnit.DAYS.between(s, e).toInt().coerceAtMost(365)
    return (0..count).map { s.plusDays(it.toLong()).toString() }
}

private fun formatChallengeShortDate(dateStr: String): String {
    val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return dateStr
    return parsed.format(DateTimeFormatter.ofPattern("MMM d"))
}

private fun calculateChallengeStreaks(allDates: List<String>, completedDates: List<String>, todayStr: String): Pair<Int, Int> {
    val set = completedDates.toSet()
    var best = 0
    var running = 0
    for (d in allDates) {
        if (set.contains(d)) {
            running++
            if (running > best) best = running
        } else {
            running = 0
        }
    }
    var current = 0
    val pastOrToday = allDates.filter { it <= todayStr }
    for (i in pastOrToday.indices.reversed()) {
        val d = pastOrToday[i]
        if (set.contains(d)) {
            current++
        } else if (i == pastOrToday.lastIndex && d == todayStr) {
            continue
        } else {
            break
        }
    }
    return current to best
}
