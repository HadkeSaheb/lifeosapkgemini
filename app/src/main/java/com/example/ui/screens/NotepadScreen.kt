package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.NoteChecklistItem
import com.example.data.model.NoteItem
import com.example.data.model.NotepadStore
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

private fun noteToneColor(tone: String): Color = when (tone) {
    "amber" -> LifeOsPalette.Amber
    "emerald" -> LifeOsPalette.Emerald
    "sky" -> LifeOsPalette.Sky
    "rose" -> LifeOsPalette.Rose
    "violet" -> LifeOsPalette.Purple
    else -> Color(0xFF71717A)
}

@Composable
fun NotepadScreen(
    store: NotepadStore,
    json: Json,
    onUpdateScratchpad: (String) -> Unit,
    onSaveNote: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var activeCategory by remember { mutableStateOf("all") }
    var onlyStarred by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var scratchpadMono by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var focusNote by remember { mutableStateOf<NoteItem?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var undoDeletedNote by remember { mutableStateOf<NoteItem?>(null) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    val allTags = remember(store.notes) {
        store.notes.flatMap { it.tags }.distinct().sorted()
    }

    val filteredNotes = remember(store.notes, activeCategory, onlyStarred, showArchived, selectedTag, searchQuery) {
        val q = searchQuery.trim().lowercase()
        store.notes.filter { n ->
            val archOk = if (showArchived) n.archived else !n.archived
            val catOk = activeCategory == "all" || n.category == activeCategory
            val starOk = !onlyStarred || n.starred
            val tagOk = selectedTag == null || n.tags.contains(selectedTag)
            val searchOk = q.isEmpty() ||
                n.title.lowercase().contains(q) ||
                n.content.lowercase().contains(q) ||
                n.tags.any { it.lowercase().contains(q) }
            archOk && catOk && starOk && tagOk && searchOk
        }.sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAt })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("notepad_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Notepad",
                subtitle = "Quick scratchpad, templates, checklists & structured notes.",
                actionLabel = "New note",
                onAdd = {
                    editingNote = null
                    showNoteEditor = true
                },
                coverColorDark = LifeOsPalette.CoverWineDark,
                coverColorLight = LifeOsPalette.CoverWineLight,
                accentColor = LifeOsPalette.RoseFg,
                onCopyJson = {
                    copyTextToClipboard(context, json.encodeToString(store), "Notepad JSON")
                    bannerMsg = "Notepad JSON copied to clipboard"
                },
                onOpenJsonSync = { showJsonDialog = true }
            )
        }

        if (undoDeletedNote != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.panelElevated,
                    border = BorderStroke(1.dp, colors.gold)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Deleted \"${undoDeletedNote!!.title}\"", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                        TextButton(onClick = {
                            onSaveNote(undoDeletedNote!!)
                            undoDeletedNote = null
                        }) { Text("UNDO") }
                    }
                }
            }
        }

        if (bannerMsg != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LifeOsPalette.Emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LifeOsPalette.Emerald.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(bannerMsg!!, style = MaterialTheme.typography.bodySmall, color = LifeOsPalette.Emerald)
                        IconButton(onClick = { bannerMsg = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = colors.sub, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Quick Scratchpad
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
                        SectionKicker("QUICK SCRATCHPAD", Icons.Default.StickyNote2, colors.goldInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = scratchpadMono,
                                onClick = { scratchpadMono = !scratchpadMono },
                                label = { Text(if (scratchpadMono) "Mono" else "Sans") }
                            )
                            IconButton(onClick = {
                                if (store.scratchpad.isNotBlank()) {
                                    val now = Instant.now().toString()
                                    onSaveNote(
                                        NoteItem(
                                            id = "note_${System.currentTimeMillis()}",
                                            title = store.scratchpad.lines().firstOrNull()?.take(40)?.ifBlank { "Scratchpad Note" } ?: "Scratchpad Note",
                                            content = store.scratchpad,
                                            category = "random",
                                            color = "amber",
                                            createdAt = now,
                                            updatedAt = now
                                        )
                                    )
                                    bannerMsg = "Promoted scratchpad to Notes!"
                                }
                            }) {
                                Icon(Icons.Default.NoteAdd, contentDescription = "Save scratchpad as note", tint = LifeOsPalette.Emerald)
                            }
                            IconButton(onClick = { onUpdateScratchpad("") }) {
                                Icon(Icons.Default.ClearAll, contentDescription = "Clear scratchpad", tint = colors.sub)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = store.scratchpad,
                        onValueChange = onUpdateScratchpad,
                        placeholder = { Text("Jot down fleeting thoughts, commands, reminders...") },
                        minLines = 3,
                        textStyle = LocalTextStyle.current.copy(fontFamily = if (scratchpadMono) JetBrainsMonoFamily else DmSansFamily),
                        modifier = Modifier.fillMaxWidth().testTag("scratchpad_input")
                    )
                }
            }
        }

        // Quick Templates Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionKicker("QUICK TEMPLATES")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val templates = listOf(
                        Triple("Idea Spark", "ideas", "## Why it matters\n\n## Next tiny step\n"),
                        Triple("Action Checklist", "important", "Key context or deadline notes:"),
                        Triple("Brain Dump", "random", "- \n- \n- "),
                        Triple("Code Snippet", "snippets", "```\n# command\n```\nWhen to use:")
                    )
                    templates.forEach { (lbl, cat, body) ->
                        AssistChip(
                            onClick = {
                                val now = Instant.now().toString()
                                editingNote = NoteItem(
                                    id = "note_${System.currentTimeMillis()}",
                                    title = lbl,
                                    content = body,
                                    category = cat,
                                    color = if (cat == "important") "amber" else "sky",
                                    checklist = if (lbl == "Action Checklist") listOf(NoteChecklistItem("c1", "First step", false)) else emptyList(),
                                    createdAt = now,
                                    updatedAt = now
                                )
                                showNoteEditor = true
                            },
                            label = { Text(lbl) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        // Search & Category Filters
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
                        placeholder = { Text("Search notes & tags...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("all" to "All", "important" to "Important", "ideas" to "Ideas", "random" to "Random", "snippets" to "Snippets").forEach { (cat, lbl) ->
                            FilterChip(selected = activeCategory == cat, onClick = { activeCategory = cat }, label = { Text(lbl) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = onlyStarred, onClick = { onlyStarred = !onlyStarred }, label = { Text("Starred") })
                        FilterChip(selected = showArchived, onClick = { showArchived = !showArchived }, label = { Text("Archived") })
                    }

                    if (allTags.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allTags.forEach { tag ->
                                FilterChip(
                                    selected = selectedTag == tag,
                                    onClick = { selectedTag = if (selectedTag == tag) null else tag },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notes List
        items(filteredNotes, key = { it.id }) { note ->
            val tone = noteToneColor(note.color)
            Surface(
                onClick = { editingNote = note; showNoteEditor = true },
                modifier = Modifier.fillMaxWidth().testTag("note_card_${note.id}"),
                shape = RoundedCornerShape(20.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, if (note.pinned) tone else colors.edge)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(tone))
                            Text(note.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = tone)
                            if (note.pinned) Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = colors.goldInk, modifier = Modifier.size(14.dp))
                        }
                        Row {
                            IconButton(onClick = { onSaveNote(note.copy(starred = !note.starred)) }, modifier = Modifier.size(34.dp)) {
                                Icon(if (note.starred) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "Star note", tint = if (note.starred) LifeOsPalette.Gold else colors.sub, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { focusNote = note }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.OpenInFull, contentDescription = "Focus writer", tint = colors.sub, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = {
                                undoDeletedNote = note
                                onDeleteNote(note.id)
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Text(note.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                    if (note.content.isNotBlank()) {
                        Text(note.content, style = MaterialTheme.typography.bodySmall, color = colors.sub, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                    if (note.checklist.isNotEmpty()) {
                        val doneC = note.checklist.count { it.done }
                        Text("$doneC / ${note.checklist.size} checklist items completed", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Emerald)
                    }
                }
            }
        }
    }

    if (showNoteEditor) {
        NoteEditorModal(
            existing = editingNote,
            onDismiss = { showNoteEditor = false },
            onSave = { item ->
                onSaveNote(item)
                showNoteEditor = false
            }
        )
    }

    focusNote?.let { note ->
        BackHandler { focusNote = null }
        var draftContent by remember(note.id) { mutableStateOf(note.content) }
        Dialog(onDismissRequest = { focusNote = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), color = colors.paper) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(note.title, style = MaterialTheme.typography.headlineMedium, color = colors.ink, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            onSaveNote(note.copy(content = draftContent, updatedAt = Instant.now().toString()))
                            focusNote = null
                        }) { Text("Save & Exit") }
                    }
                    HorizontalDivider(color = colors.edge)
                    OutlinedTextField(
                        value = draftContent,
                        onValueChange = { draftContent = it },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        label = { Text("Distraction-Free Canvas") }
                    )
                }
            }
        }
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Notepad Vault JSON",
            targetFileLabel = "data/notepad.json",
            jsonContent = json.encodeToString(store),
            accentColor = LifeOsPalette.RoseFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun NoteEditorModal(
    existing: NoteItem?,
    onDismiss: () -> Unit,
    onSave: (NoteItem) -> Unit
) {
    val colors = LocalLifeOsColors.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "important") }
    var colorTone by remember { mutableStateOf(existing?.color ?: "default") }
    var pinned by remember { mutableStateOf(existing?.pinned ?: false) }
    var starred by remember { mutableStateOf(existing?.starred ?: false) }
    var archived by remember { mutableStateOf(existing?.archived ?: false) }
    var tagsInput by remember { mutableStateOf(existing?.tags?.joinToString(", ") ?: "") }
    var checklist by remember { mutableStateOf(existing?.checklist ?: emptyList()) }
    var newCheckText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 580.dp).heightIn(max = 760.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (existing != null) "Edit Note" else "New Note", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub) }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title *") }, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("important", "ideas", "random", "snippets").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.replaceFirstChar { it.uppercase() }) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tone:", style = MaterialTheme.typography.labelMedium, color = colors.sub)
                    listOf("default", "amber", "emerald", "sky", "rose", "violet").forEach { tone ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(noteToneColor(tone))
                                .border(2.dp, if (colorTone == tone) Color.White else Color.Transparent, CircleShape)
                                .clickable { colorTone = tone }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = pinned, onClick = { pinned = !pinned }, label = { Text("Pinned") })
                    FilterChip(selected = starred, onClick = { starred = !starred }, label = { Text("Starred") })
                    FilterChip(selected = archived, onClick = { archived = !archived }, label = { Text("Archived") })
                }

                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Note Body / Markdown") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tagsInput, onValueChange = { tagsInput = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth())

                SectionKicker("CHECKLIST")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCheckText, onValueChange = { newCheckText = it }, label = { Text("Add checklist item") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        if (newCheckText.isNotBlank()) {
                            checklist = checklist + NoteChecklistItem("chk_${System.currentTimeMillis()}", newCheckText.trim(), false)
                            newCheckText = ""
                        }
                    }) { Text("Add") }
                }
                checklist.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Checkbox(checked = item.done, onCheckedChange = { checked ->
                            checklist = checklist.map { if (it.id == item.id) it.copy(done = checked) else it }
                        })
                        Text(item.text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None)
                        IconButton(onClick = { checklist = checklist.filterNot { it.id == item.id } }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove checklist item", tint = colors.sub, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                val now = Instant.now().toString()
                                onSave(
                                    NoteItem(
                                        id = existing?.id ?: "note_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        content = content,
                                        category = category,
                                        pinned = pinned,
                                        starred = starred,
                                        archived = archived,
                                        color = colorTone,
                                        tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                        checklist = checklist,
                                        createdAt = existing?.createdAt?.ifBlank { now } ?: now,
                                        updatedAt = now
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_note_button")
                    ) { Text("Save Note") }
                }
            }
        }
    }
}
