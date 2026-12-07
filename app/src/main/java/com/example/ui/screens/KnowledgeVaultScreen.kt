package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private enum class VaultTab(val label: String) {
    BOOKS("Bookshelf"),
    SKILLS("Skills"),
    MODELS("Mental Models"),
    QUOTES("Quotes")
}

@Composable
fun KnowledgeVaultScreen(
    vault: VaultStore,
    json: Json,
    onUpdateVault: (VaultStore) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var activeTab by remember { mutableStateOf(VaultTab.BOOKS) }
    var searchQuery by remember { mutableStateOf("") }
    var bookStatusFilter by remember { mutableStateOf("all") }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<BookItem?>(null) }
    var editingSkill by remember { mutableStateOf<SkillItem?>(null) }
    var editingModel by remember { mutableStateOf<MentalModelItem?>(null) }
    var editingQuote by remember { mutableStateOf<QuoteItem?>(null) }

    var showJsonDialog by remember { mutableStateOf(false) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    val q = searchQuery.trim().lowercase()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("knowledge_vault_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Knowledge Vault",
                subtitle = "Bookshelf, skill mastery, mental models & timeless quotes.",
                actionLabel = when (activeTab) {
                    VaultTab.BOOKS -> "Add book"
                    VaultTab.SKILLS -> "Add skill"
                    VaultTab.MODELS -> "Add model"
                    VaultTab.QUOTES -> "Add quote"
                },
                onAdd = {
                    editingBook = null
                    editingSkill = null
                    editingModel = null
                    editingQuote = null
                    showAddEditDialog = true
                },
                coverColorDark = LifeOsPalette.CoverPlumDark,
                coverColorLight = LifeOsPalette.CoverPlumLight,
                accentColor = LifeOsPalette.LilacFg,
                onCopyJson = {
                    copyTextToClipboard(context, json.encodeToString(vault), "Vault JSON")
                    bannerMsg = "Knowledge Vault JSON copied to clipboard"
                },
                onOpenJsonSync = { showJsonDialog = true }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultMetricBadge("BOOKS", "${vault.books.size}", Modifier.weight(1f))
                    VaultMetricBadge("SKILLS", "${vault.skills.size}", Modifier.weight(1f))
                    VaultMetricBadge("MODELS", "${vault.mentalModels.size}", Modifier.weight(1f))
                    VaultMetricBadge("QUOTES", "${vault.quotes.size}", Modifier.weight(1f))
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

        // Sub-Tab Selector & Search
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, colors.edge)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("vault_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search ${activeTab.label.lowercase()}...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (activeTab == VaultTab.BOOKS) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("all" to "All", "reading" to "Reading", "finished" to "Finished", "want-to-read" to "Queue").forEach { (st, lbl) ->
                                FilterChip(
                                    selected = bookStatusFilter == st,
                                    onClick = { bookStatusFilter = st },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            VaultTab.BOOKS -> {
                val list = vault.books.filter { b ->
                    val statusOk = bookStatusFilter == "all" || b.status == bookStatusFilter
                    val searchOk = q.isEmpty() || b.title.lowercase().contains(q) || b.author.lowercase().contains(q) || b.summary.lowercase().contains(q)
                    statusOk && searchOk
                }
                items(list, key = { it.id }) { book ->
                    val pct = if (book.totalPages > 0) ((book.currentPage.toFloat() / book.totalPages) * 100).toInt().coerceIn(0, 100) else 0
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(100.dp), color = LifeOsPalette.Purple.copy(alpha = 0.16f)) {
                                    Text(book.status.uppercase(), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Purple)
                                }
                                Row {
                                    IconButton(onClick = { editingBook = book; showAddEditDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit book", tint = colors.sub, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onUpdateVault(vault.copy(books = vault.books.filterNot { it.id == book.id })) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete book", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(book.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                            if (book.author.isNotBlank()) {
                                Text("by ${book.author} · ${book.category}", style = MaterialTheme.typography.labelMedium, color = colors.sub)
                            }
                            if (book.summary.isNotBlank()) {
                                Text(book.summary, style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                                color = LifeOsPalette.Purple,
                                trackColor = colors.paper
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${book.currentPage} / ${book.totalPages} pages ($pct%)", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = {
                                        val nextP = (book.currentPage - 10).coerceAtLeast(0)
                                        val updated = vault.books.map {
                                            if (it.id == book.id) it.copy(currentPage = nextP, status = if (nextP >= it.totalPages) "finished" else "reading") else it
                                        }
                                        onUpdateVault(vault.copy(books = updated))
                                    }) { Text("-10p") }
                                    Button(onClick = {
                                        val nextP = (book.currentPage + 10).coerceAtMost(book.totalPages)
                                        val updated = vault.books.map {
                                            if (it.id == book.id) it.copy(currentPage = nextP, status = if (nextP >= it.totalPages) "finished" else "reading") else it
                                        }
                                        onUpdateVault(vault.copy(books = updated))
                                    }) { Text("+10p") }
                                }
                            }
                            if (book.favoriteQuote.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.paper, border = BorderStroke(1.dp, colors.edge)) {
                                    Text("\"${book.favoriteQuote}\"", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = colors.goldInk)
                                }
                            }
                        }
                    }
                }
            }

            VaultTab.SKILLS -> {
                val list = vault.skills.filter { s -> q.isEmpty() || s.title.lowercase().contains(q) || s.category.lowercase().contains(q) }
                items(list, key = { it.id }) { skill ->
                    val doneCount = skill.milestones.count { it.done }
                    val totalM = skill.milestones.size.coerceAtLeast(1)
                    val pct = ((doneCount.toFloat() / totalM) * 100).toInt()
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionKicker("${skill.category} · ${skill.level}", tint = LifeOsPalette.Cyan)
                                Row {
                                    IconButton(onClick = { editingSkill = skill; showAddEditDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit skill", tint = colors.sub, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onUpdateVault(vault.copy(skills = vault.skills.filterNot { it.id == skill.id })) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete skill", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(skill.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                            if (skill.targetOutcome.isNotBlank()) {
                                Text("Target: ${skill.targetOutcome}", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$doneCount / ${skill.milestones.size} milestones", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                Text("$pct%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = LifeOsPalette.Cyan, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                                color = LifeOsPalette.Cyan,
                                trackColor = colors.paper
                            )
                            skill.milestones.forEach { m ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.paper)
                                        .clickable {
                                            val updatedSkills = vault.skills.map { s ->
                                                if (s.id != skill.id) s
                                                else s.copy(milestones = s.milestones.map { ms -> if (ms.id == m.id) ms.copy(done = !ms.done) else ms })
                                            }
                                            onUpdateVault(vault.copy(skills = updatedSkills))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(checked = m.done, onCheckedChange = null)
                                    Text(
                                        m.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (m.done) colors.sub else colors.ink,
                                        textDecoration = if (m.done) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                }
                            }
                        }
                    }
                }
            }

            VaultTab.MODELS -> {
                val list = vault.mentalModels.filter { m ->
                    q.isEmpty() || m.title.lowercase().contains(q) || m.coreIdea.lowercase().contains(q) || m.application.lowercase().contains(q)
                }
                items(list, key = { it.id }) { model ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionKicker("${model.category} · ${model.origin}", tint = LifeOsPalette.Amber)
                                Row {
                                    IconButton(onClick = { editingModel = model; showAddEditDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit model", tint = colors.sub, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onUpdateVault(vault.copy(mentalModels = vault.mentalModels.filterNot { it.id == model.id })) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete model", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(model.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                            Surface(shape = RoundedCornerShape(12.dp), color = colors.paper, border = BorderStroke(1.dp, colors.edge)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("CORE IDEA", style = MaterialTheme.typography.labelSmall, color = colors.goldInk)
                                    Text(model.coreIdea, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                }
                            }
                            if (model.application.isNotBlank()) {
                                Text("Application: ${model.application}", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                            }
                        }
                    }
                }
            }

            VaultTab.QUOTES -> {
                val list = vault.quotes.filter { qt ->
                    q.isEmpty() || qt.quote.lowercase().contains(q) || qt.author.lowercase().contains(q)
                }
                items(list, key = { it.id }) { qt ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.panel,
                        border = BorderStroke(1.dp, colors.edge)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionKicker(qt.category, Icons.Default.FormatQuote, colors.goldInk)
                                Row {
                                    IconButton(onClick = {
                                        copyTextToClipboard(context, "\"${qt.quote}\" — ${qt.author}", "Quote")
                                        bannerMsg = "Quote copied to clipboard"
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy quote", tint = colors.sub, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { editingQuote = qt; showAddEditDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit quote", tint = colors.sub, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onUpdateVault(vault.copy(quotes = vault.quotes.filterNot { it.id == qt.id })) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete quote", tint = LifeOsPalette.Rose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text("\"${qt.quote}\"", style = MaterialTheme.typography.titleLarge, fontStyle = FontStyle.Italic, color = colors.ink)
                            Text("— ${qt.author.ifBlank { "Unknown" }}${if (qt.source.isNotBlank()) " · ${qt.source}" else ""}", style = MaterialTheme.typography.labelMedium, color = colors.goldInk)
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        VaultEntryDialog(
            tab = activeTab,
            book = editingBook,
            skill = editingSkill,
            model = editingModel,
            quote = editingQuote,
            onDismiss = { showAddEditDialog = false },
            onSaveBook = { b ->
                val exists = vault.books.any { it.id == b.id }
                val next = if (exists) vault.books.map { if (it.id == b.id) b else it } else listOf(b) + vault.books
                onUpdateVault(vault.copy(books = next))
                showAddEditDialog = false
            },
            onSaveSkill = { s ->
                val exists = vault.skills.any { it.id == s.id }
                val next = if (exists) vault.skills.map { if (it.id == s.id) s else it } else listOf(s) + vault.skills
                onUpdateVault(vault.copy(skills = next))
                showAddEditDialog = false
            },
            onSaveModel = { m ->
                val exists = vault.mentalModels.any { it.id == m.id }
                val next = if (exists) vault.mentalModels.map { if (it.id == m.id) m else it } else listOf(m) + vault.mentalModels
                onUpdateVault(vault.copy(mentalModels = next))
                showAddEditDialog = false
            },
            onSaveQuote = { qt ->
                val exists = vault.quotes.any { it.id == qt.id }
                val next = if (exists) vault.quotes.map { if (it.id == qt.id) qt else it } else listOf(qt) + vault.quotes
                onUpdateVault(vault.copy(quotes = next))
                showAddEditDialog = false
            }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Knowledge Vault JSON",
            targetFileLabel = "data/vault.json",
            jsonContent = json.encodeToString(vault),
            accentColor = LifeOsPalette.LilacFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun VaultMetricBadge(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.panel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.ink, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.sub)
        }
    }
}

@Composable
private fun VaultEntryDialog(
    tab: VaultTab,
    book: BookItem?,
    skill: SkillItem?,
    model: MentalModelItem?,
    quote: QuoteItem?,
    onDismiss: () -> Unit,
    onSaveBook: (BookItem) -> Unit,
    onSaveSkill: (SkillItem) -> Unit,
    onSaveModel: (MentalModelItem) -> Unit,
    onSaveQuote: (QuoteItem) -> Unit
) {
    val colors = LocalLifeOsColors.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 540.dp).heightIn(max = 700.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when (tab) {
                        VaultTab.BOOKS -> if (book != null) "Edit Book" else "Add Book"
                        VaultTab.SKILLS -> if (skill != null) "Edit Skill" else "Add Skill"
                        VaultTab.MODELS -> if (model != null) "Edit Mental Model" else "Add Mental Model"
                        VaultTab.QUOTES -> if (quote != null) "Edit Quote" else "Add Quote"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )

                when (tab) {
                    VaultTab.BOOKS -> {
                        var title by remember { mutableStateOf(book?.title ?: "") }
                        var author by remember { mutableStateOf(book?.author ?: "") }
                        var cat by remember { mutableStateOf(book?.category ?: "Strategy") }
                        var status by remember { mutableStateOf(book?.status ?: "reading") }
                        var curP by remember { mutableStateOf((book?.currentPage ?: 0).toString()) }
                        var totP by remember { mutableStateOf((book?.totalPages ?: 250).toString()) }
                        var summary by remember { mutableStateOf(book?.summary ?: "") }
                        var favQuote by remember { mutableStateOf(book?.favoriteQuote ?: "") }

                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title *") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("reading", "finished", "want-to-read").forEach { st ->
                                FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = curP, onValueChange = { curP = it }, label = { Text("Current Page") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = totP, onValueChange = { totP = it }, label = { Text("Total Pages") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary / Takeaways") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = favQuote, onValueChange = { favQuote = it }, label = { Text("Favorite Quote") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                            Button(
                                onClick = {
                                    if (title.isNotBlank()) onSaveBook(
                                        BookItem(
                                            id = book?.id ?: "bk_${System.currentTimeMillis()}",
                                            title = title.trim(),
                                            author = author.trim(),
                                            category = cat.trim(),
                                            status = status,
                                            currentPage = curP.toIntOrNull() ?: 0,
                                            totalPages = (totP.toIntOrNull() ?: 250).coerceAtLeast(1),
                                            summary = summary.trim(),
                                            favoriteQuote = favQuote.trim()
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save") }
                        }
                    }

                    VaultTab.SKILLS -> {
                        var title by remember { mutableStateOf(skill?.title ?: "") }
                        var cat by remember { mutableStateOf(skill?.category ?: "Engineering") }
                        var level by remember { mutableStateOf(skill?.level ?: "Intermediate") }
                        var outcome by remember { mutableStateOf(skill?.targetOutcome ?: "") }
                        var milestonesText by remember { mutableStateOf(skill?.milestones?.joinToString("\n") { it.text } ?: "Foundation\nPractice Project") }

                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Skill Name *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("Beginner", "Intermediate", "Advanced", "Mastery").forEach { lvl ->
                                FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl) })
                            }
                        }
                        OutlinedTextField(value = outcome, onValueChange = { outcome = it }, label = { Text("Target Outcome") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = milestonesText, onValueChange = { milestonesText = it }, label = { Text("Milestones (one per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                            Button(
                                onClick = {
                                    if (title.isNotBlank()) {
                                        val parsedMs = milestonesText.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { idx, txt ->
                                            val oldDone = skill?.milestones?.getOrNull(idx)?.done ?: false
                                            SkillMilestone(id = "ms_${System.currentTimeMillis()}_$idx", text = txt, done = oldDone)
                                        }
                                        onSaveSkill(SkillItem(skill?.id ?: "sk_${System.currentTimeMillis()}", title.trim(), "", cat.trim(), level, outcome.trim(), parsedMs))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save") }
                        }
                    }

                    VaultTab.MODELS -> {
                        var title by remember { mutableStateOf(model?.title ?: "") }
                        var origin by remember { mutableStateOf(model?.origin ?: "") }
                        var cat by remember { mutableStateOf(model?.category ?: "Strategy") }
                        var coreIdea by remember { mutableStateOf(model?.coreIdea ?: "") }
                        var application by remember { mutableStateOf(model?.application ?: "") }

                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Model Title *") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = origin, onValueChange = { origin = it }, label = { Text("Origin / Thinker") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = coreIdea, onValueChange = { coreIdea = it }, label = { Text("Core Idea *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = application, onValueChange = { application = it }, label = { Text("Practical Application") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                            Button(
                                onClick = {
                                    if (title.isNotBlank() && coreIdea.isNotBlank()) {
                                        onSaveModel(MentalModelItem(model?.id ?: "mm_${System.currentTimeMillis()}", title.trim(), origin.trim(), cat.trim(), coreIdea.trim(), application.trim()))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save") }
                        }
                    }

                    VaultTab.QUOTES -> {
                        var quoteText by remember { mutableStateOf(quote?.quote ?: "") }
                        var author by remember { mutableStateOf(quote?.author ?: "") }
                        var source by remember { mutableStateOf(quote?.source ?: "") }
                        var cat by remember { mutableStateOf(quote?.category ?: "Wisdom") }

                        OutlinedTextField(value = quoteText, onValueChange = { quoteText = it }, label = { Text("Quote *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Source / Book") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                            Button(
                                onClick = {
                                    if (quoteText.isNotBlank()) {
                                        onSaveQuote(QuoteItem(quote?.id ?: "qt_${System.currentTimeMillis()}", quoteText.trim(), author.trim(), cat.trim(), source.trim()))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }
    }
}
