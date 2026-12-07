package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.ChecklistItem
import com.example.data.model.ChecklistStore
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val CHECKLIST_CATEGORIES = listOf(
    "All", "Travel", "Career", "Health", "Skills", "Experiences", "Milestone", "Lifestyle", "Hobby", "Entertainment"
)

private fun checklistCategoryColor(category: String): Color = when (category) {
    "Travel" -> LifeOsPalette.Sky
    "Career" -> LifeOsPalette.Purple
    "Health" -> LifeOsPalette.Emerald
    "Skills" -> LifeOsPalette.Amber
    "Experiences" -> LifeOsPalette.Rose
    "Milestone" -> LifeOsPalette.Cyan
    "Lifestyle" -> Color(0xFFF472B6)
    "Hobby" -> LifeOsPalette.Gold
    "Entertainment" -> LifeOsPalette.Indigo
    else -> LifeOsPalette.Gold
}

@Composable
fun LifeChecklistScreen(
    store: ChecklistStore,
    json: Json,
    onSaveItem: (ChecklistItem) -> Unit,
    onToggleItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var statusFilter by remember { mutableStateOf("All") }
    var categoryFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ChecklistItem?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }

    val totalCount = store.items.size
    val completedCount = store.items.count { it.completed }
    val completionPct = if (totalCount > 0) ((completedCount.toFloat() / totalCount) * 100).toInt() else 0

    val filteredItems = remember(store.items, statusFilter, categoryFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        store.items.filter { item ->
            val statusOk = when (statusFilter) {
                "Active" -> !item.completed
                "Completed" -> item.completed
                else -> true
            }
            val catOk = categoryFilter == "All" || item.category.equals(categoryFilter, ignoreCase = true)
            val searchOk = q.isEmpty() || item.title.lowercase().contains(q) || item.note.lowercase().contains(q)
            statusOk && catOk && searchOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("life_checklist_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Life Checklist",
                subtitle = "100+ milestones & experiences to achieve in a lifetime.",
                actionLabel = "Add goal",
                onAdd = {
                    editingItem = null
                    showEditorDialog = true
                },
                coverColorDark = LifeOsPalette.CoverForestDark,
                coverColorLight = LifeOsPalette.CoverForestLight,
                accentColor = LifeOsPalette.MintFg,
                onCopyJson = { copyTextToClipboard(context, json.encodeToString(store), "Checklist JSON") },
                onOpenJsonSync = { showJsonDialog = true }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.panel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$completedCount of $totalCount completed", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            Text("$completionPct%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = LifeOsPalette.Emerald, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { completionPct / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(100.dp)),
                            color = LifeOsPalette.Emerald,
                            trackColor = colors.paper
                        )
                    }
                }
            }
        }

        // Search & Filter Controls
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
                        placeholder = { Text("Search milestones, dreams, skills...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("checklist_search_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Active", "Completed").forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CHECKLIST_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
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
                        Icon(Icons.Default.Checklist, contentDescription = null, tint = LifeOsPalette.Emerald, modifier = Modifier.size(38.dp))
                        Text("No goals match current filter", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Button(onClick = { statusFilter = "All"; categoryFilter = "All"; searchQuery = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val accent = checklistCategoryColor(item.category)
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("checklist_item_${item.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, if (item.completed) LifeOsPalette.Emerald.copy(alpha = 0.4f) else colors.edge)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleItem(item.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(checked = item.completed, onCheckedChange = { onToggleItem(item.id) })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    item.category.uppercase(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.completed) colors.sub else colors.ink,
                                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (item.note.isNotBlank()) {
                                Text(item.note, style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                        }
                        IconButton(onClick = { editingItem = item; showEditorDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit goal", tint = colors.sub, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete goal", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        var title by remember { mutableStateOf(editingItem?.title ?: "") }
        var category by remember { mutableStateOf(editingItem?.category ?: "Experiences") }
        var note by remember { mutableStateOf(editingItem?.note ?: "") }
        var targetDate by remember { mutableStateOf(editingItem?.targetDate ?: "") }

        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (editingItem != null) "Edit Goal" else "Add Life Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title *") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CHECKLIST_CATEGORIES.filter { it != "All" }.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes / Context") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Target Date (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveItem(
                            ChecklistItem(
                                id = editingItem?.id ?: "chk_${System.currentTimeMillis()}",
                                title = title.trim(),
                                category = category,
                                completed = editingItem?.completed ?: false,
                                note = note.trim(),
                                targetDate = targetDate.trim()
                            )
                        )
                        showEditorDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") } }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Life Checklist JSON",
            targetFileLabel = "data/life-checklist.json",
            jsonContent = json.encodeToString(store),
            accentColor = LifeOsPalette.MintFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}
