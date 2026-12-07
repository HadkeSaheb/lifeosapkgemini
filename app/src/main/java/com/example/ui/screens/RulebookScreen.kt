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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.RuleItem
import com.example.data.model.RulebookStore
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun RulebookScreen(
    store: RulebookStore,
    json: Json,
    onSaveRule: (RuleItem) -> Unit,
    onDeleteRule: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var activeCategoryId by remember(store.categories) {
        mutableStateOf(store.categories.firstOrNull()?.id ?: "all")
    }
    var searchQuery by remember { mutableStateOf("") }
    var expandedRuleId by remember { mutableStateOf<String?>(null) }

    var showRuleDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RuleItem?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }

    val filteredRules = remember(store.rules, activeCategoryId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        store.rules.filter { rule ->
            val catOk = activeCategoryId == "all" || rule.categoryId.equals(activeCategoryId, ignoreCase = true)
            val searchOk = q.isEmpty() ||
                rule.title.lowercase().contains(q) ||
                rule.description.lowercase().contains(q) ||
                rule.points.any { it.lowercase().contains(q) }
            catOk && searchOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("rulebook_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Rulebook",
                subtitle = "Personal constitution, operating principles & non-negotiables.",
                actionLabel = "Add rule",
                onAdd = {
                    editingRule = null
                    showRuleDialog = true
                },
                coverColorDark = LifeOsPalette.CoverSiennaDark,
                coverColorLight = LifeOsPalette.CoverSiennaLight,
                accentColor = LifeOsPalette.ApricotFg,
                onCopyJson = { copyTextToClipboard(context, json.encodeToString(store), "Rulebook JSON") },
                onOpenJsonSync = { showJsonDialog = true }
            )
        }

        // Chapters & Search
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
                        placeholder = { Text("Search directives, doctrines...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rulebook_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeCategoryId == "all",
                            onClick = { activeCategoryId = "all" },
                            label = { Text("All Chapters (${store.rules.size})") }
                        )
                        store.categories.forEach { cat ->
                            val count = store.rules.count { it.categoryId == cat.id }
                            FilterChip(
                                selected = activeCategoryId == cat.id,
                                onClick = { activeCategoryId = cat.id },
                                label = { Text("${cat.name} ($count)") }
                            )
                        }
                    }
                }
            }
        }

        if (filteredRules.isEmpty()) {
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
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = LifeOsPalette.Gold, modifier = Modifier.size(38.dp))
                        Text("No directives in this chapter", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Button(onClick = { activeCategoryId = "all"; searchQuery = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Show All Rules")
                        }
                    }
                }
            }
        } else {
            items(filteredRules, key = { it.id }) { rule ->
                val isExpanded = expandedRuleId == rule.id
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("rule_card_${rule.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, if (isExpanded) colors.gold else colors.edge)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedRuleId = if (isExpanded) null else rule.id }
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SectionKicker("CHAPTER · ${rule.categoryId}", tint = colors.goldInk)
                                Text(rule.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { editingRule = rule; showRuleDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit rule", tint = colors.sub, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteRule(rule.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                                }
                                Icon(
                                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand rule details",
                                    tint = colors.sub
                                )
                            }
                        }

                        if (rule.description.isNotBlank()) {
                            Text(rule.description, style = MaterialTheme.typography.bodyMedium, color = colors.sub)
                        }

                        if (isExpanded && rule.points.isNotEmpty()) {
                            HorizontalDivider(color = colors.edge)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rule.points.forEachIndexed { idx, pt ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Text("${idx + 1}.", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = colors.goldInk)
                                        Text(pt, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRuleDialog) {
        var title by remember { mutableStateOf(editingRule?.title ?: "") }
        var description by remember { mutableStateOf(editingRule?.description ?: "") }
        var catId by remember { mutableStateOf(editingRule?.categoryId ?: store.categories.firstOrNull()?.id ?: "finance") }
        var pointsText by remember { mutableStateOf(editingRule?.points?.joinToString("\n") ?: "") }

        AlertDialog(
            onDismissRequest = { showRuleDialog = false },
            title = { Text(if (editingRule != null) "Edit Principle" else "New Principle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        store.categories.forEach { c ->
                            FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Principle Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Doctrine Summary *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pointsText, onValueChange = { pointsText = it }, label = { Text("Action Points (one per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && description.isNotBlank()) {
                        onSaveRule(
                            RuleItem(
                                id = editingRule?.id ?: "rule_${System.currentTimeMillis()}",
                                categoryId = catId,
                                title = title.trim(),
                                description = description.trim(),
                                points = pointsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        )
                        showRuleDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRuleDialog = false }) { Text("Cancel") } }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Rulebook Constitution JSON",
            targetFileLabel = "data/rulebook.json",
            jsonContent = json.encodeToString(store),
            accentColor = LifeOsPalette.ApricotFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}
