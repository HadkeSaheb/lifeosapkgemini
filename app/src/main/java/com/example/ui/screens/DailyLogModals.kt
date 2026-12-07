package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DailyLogEntry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import java.time.LocalDate

@Composable
fun DailyLogZenModal(
    dateString: String,
    summary: String,
    onChangeSummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    val words = remember(summary) {
        summary.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ZEN SANCTUARY", style = MaterialTheme.typography.titleSmall, color = colors.goldInk)
                        Text(dateString, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("$words words", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = colors.sub)
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("close_zen_modal_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.gold, contentColor = LifeOsPalette.FeatureInk)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Done")
                        }
                    }
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = onChangeSummary,
                    placeholder = { Text("Write freely without distractions...") },
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("zen_summary_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.gold,
                        unfocusedBorderColor = colors.edge
                    )
                )
            }
        }
    }
}

@Composable
fun DailyLogArchiveModal(
    dailyLogs: Map<String, DailyLogEntry>,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    var search by remember { mutableStateOf("") }
    var moodFilter by remember { mutableStateOf("all") }

    val filtered = remember(dailyLogs, search, moodFilter) {
        dailyLogs.entries
            .filter { (_, entry) ->
                entry.summary.isNotBlank() || entry.mood.isNotBlank() || entry.sleep.isNotBlank() || entry.focusedTime.isNotBlank()
            }
            .filter { (_, entry) -> moodFilter == "all" || entry.mood == moodFilter }
            .filter { (date, entry) ->
                val q = search.trim().lowercase()
                q.isEmpty() || date.contains(q) || entry.summary.lowercase().contains(q) || entry.tags.any { it.lowercase().contains(q) }
            }
            .sortedByDescending { it.key }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f).widthIn(max = 680.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CHRONICLE ARCHIVES", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                        Text("${filtered.size} matching entries", style = MaterialTheme.typography.labelMedium, color = colors.sub)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_archive_modal")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub)
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search journal text, date, or #tags...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "great", "good", "neutral", "bad").forEach { m ->
                        FilterChip(
                            selected = moodFilter == m,
                            onClick = { moodFilter = m },
                            label = { Text(m.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.key }) { (dateStr, entry) ->
                        Surface(
                            onClick = {
                                runCatching { LocalDate.parse(dateStr) }.getOrNull()?.let { d ->
                                    onSelectDate(d)
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.paper,
                            border = BorderStroke(1.dp, colors.edge)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(dateStr, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.goldInk)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (entry.sleep.isNotBlank()) Text("${entry.sleep}h sleep", style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Indigo)
                                        if (entry.focusedTime.isNotBlank()) Text("${entry.focusedTime}h focus", style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Emerald)
                                        if (entry.mood.isNotBlank()) Text(entry.mood.uppercase(), style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Amber)
                                    }
                                }
                                if (entry.summary.isNotBlank()) {
                                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = colors.ink, maxLines = 3)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
