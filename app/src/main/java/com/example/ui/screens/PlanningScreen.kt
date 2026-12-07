package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PlanChartPoint
import com.example.data.model.PlanItem
import com.example.data.model.PlanNode
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PLAN_CHART_COLORS = listOf(
    LifeOsPalette.Cyan,
    LifeOsPalette.Purple,
    LifeOsPalette.Emerald,
    LifeOsPalette.Amber,
    LifeOsPalette.Rose,
    LifeOsPalette.Sky
)

private fun planTypeMeta(type: String): Pair<String, Color> = when (type) {
    "flow" -> "Roadmap Flow" to LifeOsPalette.Emerald
    "text" -> "Principles" to LifeOsPalette.Indigo
    "radar" -> "Life Wheel" to LifeOsPalette.Purple
    "pie" -> "Distribution" to LifeOsPalette.Amber
    "bar" -> "Metrics Bar" to LifeOsPalette.Cyan
    "histogram" -> "Frequency" to LifeOsPalette.Sky
    "tree" -> "Hierarchy Tree" to LifeOsPalette.Sky
    "mindmap" -> "Mindmap" to LifeOsPalette.Rose
    else -> type.replaceFirstChar { it.uppercase() } to LifeOsPalette.Gold
}

@Composable
fun PlanningScreen(
    plans: List<PlanItem>,
    json: Json,
    onSavePlan: (PlanItem) -> Unit,
    onDeletePlan: (Long) -> Unit,
    onDuplicatePlan: (PlanItem) -> Unit,
    onCycleFlowNodeStatus: (Long, String) -> Unit,
    onQuickAddItem: (Long, String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }
    var isCompactList by remember { mutableStateOf(false) }

    var expandedPlan by remember { mutableStateOf<PlanItem?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<PlanItem?>(null) }
    var presetFormatForNew by remember { mutableStateOf("flow") }
    var showJsonDialog by remember { mutableStateOf(false) }
    var quickAddPlanId by remember { mutableStateOf<Long?>(null) }
    var quickAddDraft by remember { mutableStateOf("") }

    // Keep expandedPlan synchronized with latest edits
    val syncedExpandedPlan = remember(expandedPlan, plans) {
        expandedPlan?.let { exp -> plans.find { it.id == exp.id } ?: exp }
    }

    val availableTypes = remember(plans) {
        listOf("All") + plans.map { it.type }.distinct()
    }

    val filteredPlans = remember(plans, typeFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        plans.filter { p ->
            val typeOk = typeFilter == "All" || p.type == typeFilter
            val searchOk = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.subtitle.lowercase().contains(q) ||
                p.content.lowercase().contains(q) ||
                p.nodes.any { it.label.lowercase().contains(q) } ||
                p.textPoints.any { it.lowercase().contains(q) }
            typeOk && searchOk
        }.sortedByDescending { it.id }
    }

    val latestPlan = remember(plans) { plans.maxByOrNull { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("planning_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Planning Studio",
                subtitle = "Sketch roadmaps, visual trees, life wheels & principles.",
                actionLabel = "New plan",
                onAdd = {
                    editingPlan = null
                    presetFormatForNew = "flow"
                    showEditorDialog = true
                },
                coverColorDark = LifeOsPalette.CoverPlumDark,
                coverColorLight = LifeOsPalette.CoverPlumLight,
                accentColor = LifeOsPalette.LilacFg,
                onCopyJson = { copyTextToClipboard(context, json.encodeToString(plans), "Planning JSON") },
                onOpenJsonSync = { showJsonDialog = true }
            ) {
                if (latestPlan != null) {
                    Surface(
                        onClick = { expandedPlan = latestPlan },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.panel.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("LATEST PLAN", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                Text(latestPlan.title, style = MaterialTheme.typography.titleMedium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(planTypeMeta(latestPlan.type).first, style = MaterialTheme.typography.labelSmall, color = planTypeMeta(latestPlan.type).second)
                                Icon(Icons.Default.OpenInFull, contentDescription = "Open latest plan canvas", tint = colors.ink, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick Format Starter Chips + Search + Layout Toggle
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionKicker("START FROM FORMAT (8)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !isCompactList,
                                onClick = { isCompactList = false },
                                label = { Text("Gallery") }
                            )
                            FilterChip(
                                selected = isCompactList,
                                onClick = { isCompactList = true },
                                label = { Text("Compact") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("flow", "tree", "radar", "text", "pie", "bar", "histogram", "mindmap").forEach { fmt ->
                            val (label, accent) = planTypeMeta(fmt)
                            AssistChip(
                                onClick = {
                                    editingPlan = null
                                    presetFormatForNew = fmt
                                    showEditorDialog = true
                                },
                                label = { Text(label) },
                                leadingIcon = {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search roadmaps, nodes, principles...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("planning_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTypes.forEach { t ->
                            FilterChip(
                                selected = typeFilter == t,
                                onClick = { typeFilter = t },
                                label = { Text(if (t == "All") "All (${plans.size})" else planTypeMeta(t).first) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredPlans.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = colors.goldInk, modifier = Modifier.size(38.dp))
                        Text("No matching plans", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Button(onClick = { searchQuery = ""; typeFilter = "All" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredPlans, key = { it.id }) { plan ->
                val (typeLabel, accent) = planTypeMeta(plan.type)
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.id}"),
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
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = typeLabel.uppercase(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Text(plan.subtitle.uppercase(), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                            if (plan.content.isNotBlank()) {
                                Text(plan.content, style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                        }

                        if (!isCompactList) {
                            PlanCardVisualPreview(
                                plan = plan,
                                isQuickAdding = quickAddPlanId == plan.id,
                                quickAddDraft = quickAddDraft,
                                onQuickAddDraftChange = { quickAddDraft = it },
                                onStartQuickAdd = {
                                    quickAddPlanId = plan.id
                                    quickAddDraft = ""
                                },
                                onSubmitQuickAdd = {
                                    onQuickAddItem(plan.id, quickAddDraft)
                                    quickAddDraft = ""
                                    quickAddPlanId = null
                                },
                                onCancelQuickAdd = { quickAddPlanId = null },
                                onCycleNode = { nodeId -> onCycleFlowNodeStatus(plan.id, nodeId) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { expandedPlan = plan },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("open_plan_canvas_${plan.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Canvas")
                            }
                            Row {
                                IconButton(onClick = { editingPlan = plan; showEditorDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit plan", tint = colors.sub)
                                }
                                IconButton(onClick = { onDuplicatePlan(plan) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate plan", tint = colors.sub)
                                }
                                IconButton(onClick = { onDeletePlan(plan.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete plan", tint = LifeOsPalette.Rose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (syncedExpandedPlan != null) {
        ExpandedPlanModal(
            plan = syncedExpandedPlan,
            onDismiss = { expandedPlan = null },
            onCycleFlowNode = { nodeId -> onCycleFlowNodeStatus(syncedExpandedPlan.id, nodeId) },
            onEdit = {
                editingPlan = syncedExpandedPlan
                expandedPlan = null
                showEditorDialog = true
            }
        )
    }

    if (showEditorDialog) {
        PlanEditorDialog(
            existing = editingPlan,
            initialType = editingPlan?.type ?: presetFormatForNew,
            nextId = (plans.maxOfOrNull { it.id } ?: 0L) + 1L,
            onDismiss = { showEditorDialog = false },
            onSave = { plan ->
                onSavePlan(plan)
                showEditorDialog = false
            }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Planning Studio JSON",
            targetFileLabel = "data/planning.json",
            jsonContent = json.encodeToString(plans),
            accentColor = LifeOsPalette.LilacFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun PlanCardVisualPreview(
    plan: PlanItem,
    isQuickAdding: Boolean,
    quickAddDraft: String,
    onQuickAddDraftChange: (String) -> Unit,
    onStartQuickAdd: () -> Unit,
    onSubmitQuickAdd: () -> Unit,
    onCancelQuickAdd: () -> Unit,
    onCycleNode: (String) -> Unit
) {
    val colors = LocalLifeOsColors.current

    when (plan.type) {
        "text" -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                plan.textPoints.take(4).forEach { pt ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(LifeOsPalette.Indigo)
                        )
                        Text(pt, style = MaterialTheme.typography.bodySmall, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (plan.textPoints.size > 4) {
                    Text("+ ${plan.textPoints.size - 4} more principles", style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Indigo)
                }
                QuickAddInlineRow(isQuickAdding, quickAddDraft, "Add principle", onQuickAddDraftChange, onStartQuickAdd, onSubmitQuickAdd, onCancelQuickAdd)
            }
        }

        "flow" -> {
            val doneCount = plan.nodes.count { it.status == "done" }
            val total = plan.nodes.size.coerceAtLeast(1)
            val pct = ((doneCount.toFloat() / total) * 100).toInt()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$doneCount of ${plan.nodes.size} completed", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                    Text("$pct%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Emerald, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(100.dp)),
                    color = LifeOsPalette.Emerald,
                    trackColor = colors.paper
                )
                plan.nodes.take(3).forEach { node ->
                    val statusColor = when (node.status) {
                        "done" -> LifeOsPalette.Emerald
                        "active" -> LifeOsPalette.Cyan
                        else -> colors.sub
                    }
                    Surface(
                        onClick = { onCycleNode(node.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = statusColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    when (node.status) {
                                        "done" -> Icons.Default.CheckCircle
                                        "active" -> Icons.Default.PlayCircle
                                        else -> Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = "Cycle node status",
                                    tint = statusColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(node.label, style = MaterialTheme.typography.bodySmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text((node.status ?: "todo").uppercase(), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = statusColor)
                        }
                    }
                }
                if (plan.nodes.size > 3) {
                    Text("+ ${plan.nodes.size - 3} more steps (Open Canvas)", style = MaterialTheme.typography.labelSmall, color = colors.sub)
                }
                QuickAddInlineRow(isQuickAdding, quickAddDraft, "Add milestone step", onQuickAddDraftChange, onStartQuickAdd, onSubmitQuickAdd, onCancelQuickAdd)
            }
        }

        "radar" -> {
            RadarPlanCanvas(plan.chartData, Modifier.fillMaxWidth().height(190.dp))
        }

        "pie" -> {
            PiePlanCanvas(plan.chartData, Modifier.fillMaxWidth().height(180.dp))
        }

        "bar", "histogram" -> {
            BarPlanCanvas(
                data = plan.chartData,
                barColor = if (plan.type == "bar") LifeOsPalette.Cyan else LifeOsPalette.Amber,
                modifier = Modifier.fillMaxWidth().height(180.dp)
            )
        }

        "tree", "mindmap" -> {
            HierarchyTreeCanvas(
                nodes = plan.nodes,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.paper)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun QuickAddInlineRow(
    isActive: Boolean,
    draft: String,
    buttonLabel: String,
    onDraftChange: (String) -> Unit,
    onStart: () -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    if (isActive) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = { Text(buttonLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSubmit) { Icon(Icons.Default.Check, contentDescription = "Confirm add", tint = LifeOsPalette.Emerald) }
            IconButton(onClick = onCancel) { Icon(Icons.Default.Close, contentDescription = "Cancel add", tint = colors.sub) }
        }
    } else {
        TextButton(onClick = onStart) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(buttonLabel)
        }
    }
}

@Composable
private fun RadarPlanCanvas(data: List<PlanChartPoint>, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    val items = if (data.size >= 3) data else listOf(PlanChartPoint("Health", 80.0), PlanChartPoint("Focus", 85.0), PlanChartPoint("Craft", 75.0))
    val maxVal = (items.maxOfOrNull { it.fullMark ?: it.value } ?: 100.0).coerceAtLeast(10.0)

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.minDimension / 2f) * 0.68f
        val count = items.size

        // Concentric webs
        for (ring in 1..4) {
            val r = radius * (ring / 4f)
            val webPath = Path()
            for (i in 0 until count) {
                val angle = -PI / 2 + (2 * PI * i / count)
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) webPath.moveTo(x, y) else webPath.lineTo(x, y)
            }
            webPath.close()
            drawPath(webPath, color = colors.edge, style = Stroke(width = 1.dp.toPx()))
        }

        // Data polygon
        val polyPath = Path()
        items.forEachIndexed { idx, pt ->
            val angle = -PI / 2 + (2 * PI * idx / count)
            val ratio = (pt.value / maxVal).toFloat().coerceIn(0f, 1f)
            val x = cx + (radius * ratio * cos(angle)).toFloat()
            val y = cy + (radius * ratio * sin(angle)).toFloat()
            if (idx == 0) polyPath.moveTo(x, y) else polyPath.lineTo(x, y)

            // Axis spoke & label
            val ax = cx + ((radius + 14.dp.toPx()) * cos(angle)).toFloat()
            val ay = cy + ((radius + 14.dp.toPx()) * sin(angle)).toFloat()
            drawLine(colors.edge, Offset(cx, cy), Offset(cx + (radius * cos(angle)).toFloat(), cy + (radius * sin(angle)).toFloat()), strokeWidth = 1.dp.toPx())

            drawContext.canvas.nativeCanvas.drawText(
                pt.subject.take(10),
                ax,
                ay + 4.dp.toPx(),
                android.graphics.Paint().apply {
                    color = android.graphics.Color.GRAY
                    textSize = 24f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
            )
        }
        polyPath.close()
        drawPath(polyPath, color = LifeOsPalette.Purple.copy(alpha = 0.28f))
        drawPath(polyPath, color = LifeOsPalette.Purple, style = Stroke(width = 2.5.dp.toPx()))
    }
}

@Composable
private fun PiePlanCanvas(data: List<PlanChartPoint>, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    val total = data.sumOf { it.value }.coerceAtLeast(1.0)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val stroke = 24.dp.toPx()
            var startAngle = -90f
            data.forEachIndexed { idx, pt ->
                val sweep = ((pt.value / total) * 360.0).toFloat()
                drawArc(
                    color = PLAN_CHART_COLORS[idx % PLAN_CHART_COLORS.size],
                    startAngle = startAngle,
                    sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            data.take(5).forEachIndexed { idx, pt ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PLAN_CHART_COLORS[idx % PLAN_CHART_COLORS.size]))
                    Text("${pt.subject} (${pt.value.toInt()})", style = MaterialTheme.typography.bodySmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BarPlanCanvas(data: List<PlanChartPoint>, barColor: Color, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    val maxVal = (data.maxOfOrNull { it.value } ?: 100.0).coerceAtLeast(1.0)

    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (data.isEmpty()) return@Canvas
            val count = data.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceAtMost(42.dp.toPx())
            data.forEachIndexed { idx, pt ->
                val ratio = (pt.value / maxVal).toFloat().coerceIn(0.04f, 1f)
                val barH = size.height * 0.86f * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            data.take(6).forEach { pt ->
                Text(
                    pt.subject.take(7),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.sub,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HierarchyTreeCanvas(nodes: List<PlanNode>, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    val nodeMap = remember(nodes) { nodes.associateBy { it.id } }
    val root = remember(nodes) {
        val childIds = nodes.flatMap { it.children }.toSet()
        nodes.firstOrNull { !childIds.contains(it.id) } ?: nodes.firstOrNull()
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (root == null) {
            Text("Empty tree", style = MaterialTheme.typography.bodySmall, color = colors.sub)
        } else {
            TreeBranchRow(node = root, nodeMap = nodeMap, depth = 0, visited = mutableSetOf())
        }
    }
}

@Composable
private fun TreeBranchRow(
    node: PlanNode,
    nodeMap: Map<String, PlanNode>,
    depth: Int,
    visited: MutableSet<String>
) {
    if (!visited.add(node.id)) return
    val colors = LocalLifeOsColors.current
    val accent = PLAN_CHART_COLORS[depth % PLAN_CHART_COLORS.size]
    Row(
        modifier = Modifier.padding(start = (depth * 18).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (depth > 0) {
            Icon(Icons.Default.SubdirectoryArrowRight, contentDescription = null, tint = colors.sub, modifier = Modifier.size(14.dp))
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Text(
                node.label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink
            )
        }
    }
    node.children.forEach { childId ->
        nodeMap[childId]?.let { child ->
            TreeBranchRow(child, nodeMap, depth + 1, visited)
        }
    }
}

@Composable
private fun ExpandedPlanModal(
    plan: PlanItem,
    onDismiss: () -> Unit,
    onCycleFlowNode: (String) -> Unit,
    onEdit: () -> Unit
) {
    BackHandler { onDismiss() }
    val colors = LocalLifeOsColors.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.paper
        ) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plan.title, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                        Text(
                            "${planTypeMeta(plan.type).first} · Pinch or drag canvas to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.sub
                        )
                    }
                    Row {
                        IconButton(onClick = { scale = 1f; offsetX = 0f; offsetY = 0f }) {
                            Icon(Icons.Default.CenterFocusWeak, contentDescription = "Reset zoom", tint = colors.sub)
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit plan", tint = colors.goldInk)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close canvas", tint = colors.ink)
                        }
                    }
                }
                HorizontalDivider(color = colors.edge)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(plan.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.6f, 2.6f)
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        }
                        .padding(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    ) {
                        when (plan.type) {
                            "flow" -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    plan.nodes.forEachIndexed { idx, node ->
                                        val statusColor = when (node.status) {
                                            "done" -> LifeOsPalette.Emerald
                                            "active" -> LifeOsPalette.Cyan
                                            else -> colors.sub
                                        }
                                        Surface(
                                            onClick = { onCycleFlowNode(node.id) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = statusColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${idx + 1}. ${node.label}", style = MaterialTheme.typography.titleMedium, color = colors.ink, modifier = Modifier.weight(1f))
                                                Text((node.status ?: "todo").uppercase(), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = statusColor)
                                            }
                                        }
                                    }
                                }
                            }
                            "text" -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    plan.textPoints.forEachIndexed { idx, pt ->
                                        Surface(shape = RoundedCornerShape(14.dp), color = colors.panel, border = BorderStroke(1.dp, colors.edge)) {
                                            Text("${idx + 1}. $pt", modifier = Modifier.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                                        }
                                    }
                                }
                            }
                            "radar" -> RadarPlanCanvas(plan.chartData, Modifier.fillMaxSize())
                            "pie" -> PiePlanCanvas(plan.chartData, Modifier.fillMaxSize())
                            "bar", "histogram" -> BarPlanCanvas(plan.chartData, if (plan.type == "bar") LifeOsPalette.Cyan else LifeOsPalette.Amber, Modifier.fillMaxSize())
                            else -> HierarchyTreeCanvas(plan.nodes, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanEditorDialog(
    existing: PlanItem?,
    initialType: String,
    nextId: Long,
    onDismiss: () -> Unit,
    onSave: (PlanItem) -> Unit
) {
    val colors = LocalLifeOsColors.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var subtitle by remember { mutableStateOf(existing?.subtitle ?: "STRATEGY") }
    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var flowLines by remember {
        mutableStateOf(
            existing?.nodes?.takeIf { existing.type == "flow" && it.isNotEmpty() }
                ?.joinToString("\n") { it.label } ?: "Define core goal\nExecute weekly milestones"
        )
    }
    var textLines by remember {
        mutableStateOf(
            existing?.textPoints?.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "Focus on high-leverage work"
        )
    }
    var chartLines by remember {
        mutableStateOf(
            existing?.chartData?.takeIf { it.isNotEmpty() }
                ?.joinToString("\n") { "${it.subject}:${it.value.toInt()}" } ?: "Execution:85\nHealth:90\nLearning:80"
        )
    }
    var treeLines by remember {
        mutableStateOf(
            existing?.nodes?.takeIf { (existing.type == "tree" || existing.type == "mindmap") && it.isNotEmpty() }
                ?.joinToString("\n") { "${it.label}|${it.children.joinToString(",")}" }
                ?: "Core Vision|Primary Track,Support Track\nPrimary Track|\nSupport Track|"
        )
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 580.dp).heightIn(max = 740.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (existing != null) "Edit Plan" else "New Plan", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub) }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Plan Title *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Tag / Subtitle") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Intent Description") }, modifier = Modifier.fillMaxWidth())

                SectionKicker("FORMAT")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("flow", "text", "radar", "pie", "bar", "histogram", "tree", "mindmap").forEach { fmt ->
                        FilterChip(selected = type == fmt, onClick = { type = fmt }, label = { Text(planTypeMeta(fmt).first) })
                    }
                }

                when (type) {
                    "flow" -> OutlinedTextField(
                        value = flowLines,
                        onValueChange = { flowLines = it },
                        label = { Text("Milestone Steps (one per line)") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    "text" -> OutlinedTextField(
                        value = textLines,
                        onValueChange = { textLines = it },
                        label = { Text("Principles (one per line)") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    "radar", "pie", "bar", "histogram" -> OutlinedTextField(
                        value = chartLines,
                        onValueChange = { chartLines = it },
                        label = { Text("Data Points (Subject:Value per line)") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    else -> OutlinedTextField(
                        value = treeLines,
                        onValueChange = { treeLines = it },
                        label = { Text("Nodes (Label|Child1,Child2 per line)") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isBlank()) return@Button
                            val builtNodes: List<PlanNode> = when (type) {
                                "flow" -> flowLines.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { idx, lbl ->
                                    val prevStatus = existing?.nodes?.getOrNull(idx)?.status ?: "todo"
                                    PlanNode(id = "${idx + 1}", label = lbl, status = prevStatus)
                                }
                                "tree", "mindmap" -> {
                                    val parsedLines = treeLines.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                    val labelToId = parsedLines.mapIndexed { idx, line ->
                                        line.substringBefore("|").trim() to if (idx == 0) "root" else "node_$idx"
                                    }.toMap()
                                    parsedLines.mapIndexed { idx, line ->
                                        val lbl = line.substringBefore("|").trim()
                                        val rawChildren = line.substringAfter("|", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                        PlanNode(
                                            id = if (idx == 0) "root" else "node_$idx",
                                            label = lbl,
                                            children = rawChildren.mapNotNull { labelToId[it] }
                                        )
                                    }
                                }
                                else -> emptyList()
                            }
                            val builtPoints = if (type == "text") textLines.lines().map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
                            val builtChart = if (type in listOf("radar", "pie", "bar", "histogram")) {
                                chartLines.lines().mapNotNull { line ->
                                    val parts = line.split(":")
                                    val subj = parts.firstOrNull()?.trim().orEmpty()
                                    val valNum = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: 50.0
                                    if (subj.isNotEmpty()) PlanChartPoint(subj, valNum) else null
                                }
                            } else emptyList()

                            onSave(
                                PlanItem(
                                    id = existing?.id ?: nextId,
                                    title = title.trim(),
                                    subtitle = subtitle.trim().ifBlank { "STRATEGY" },
                                    type = type,
                                    content = content.trim(),
                                    textPoints = builtPoints,
                                    chartData = builtChart,
                                    nodes = builtNodes
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_plan_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = LifeOsPalette.Gold, contentColor = LifeOsPalette.FeatureInk)
                    ) { Text(if (existing != null) "Save Changes" else "Create Plan", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
