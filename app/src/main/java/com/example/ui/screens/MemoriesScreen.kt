package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.MemoriesStore
import com.example.data.model.MemoryItem
import com.example.ui.components.CollectionCoverHeader
import com.example.ui.components.JsonSyncDialog
import com.example.ui.components.SectionKicker
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

private val MEMORY_DEFAULT_CATEGORIES = listOf("All", "Travel", "Friends", "Family", "School", "Milestone", "Personal")

@Composable
fun MemoriesScreen(
    store: MemoriesStore,
    json: Json,
    onAddMemory: (MemoryItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var categoryFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var newestFirst by remember { mutableStateOf(true) }

    var selectedMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val syncedSelected = remember(selectedMemory, store.memories) {
        selectedMemory?.let { sel -> store.memories.find { it.id == sel.id } }
    }

    val categories = remember(store.memories) {
        val set = LinkedHashSet<String>(MEMORY_DEFAULT_CATEGORIES)
        store.memories.forEach { if (it.category.isNotBlank()) set.add(it.category) }
        set.toList()
    }

    val filteredMemories = remember(store.memories, categoryFilter, searchQuery, onlyFavorites, newestFirst) {
        val q = searchQuery.trim().lowercase()
        store.memories.filter { m ->
            val catOk = categoryFilter == "All" || m.category.equals(categoryFilter, ignoreCase = true)
            val favOk = !onlyFavorites || m.isFavorite
            val searchOk = q.isEmpty() ||
                m.title.lowercase().contains(q) ||
                m.description.lowercase().contains(q) ||
                m.location.lowercase().contains(q) ||
                m.tags.any { it.lowercase().contains(q) }
            catOk && favOk && searchOk
        }.let { list ->
            if (newestFirst) list.sortedByDescending { it.date } else list.sortedBy { it.date }
        }
    }

    val uniqueLocations = remember(store.memories) {
        store.memories.mapNotNull { it.location.trim().lowercase().takeIf(String::isNotEmpty) }.toSet().size
    }
    val favoriteCount = remember(store.memories) { store.memories.count { it.isFavorite } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("memories_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollectionCoverHeader(
                title = "Memories",
                subtitle = "Moments captured across places, milestones & stories.",
                actionLabel = "Add memory",
                onAdd = { showAddDialog = true },
                coverColorDark = LifeOsPalette.CoverWineDark,
                coverColorLight = LifeOsPalette.CoverWineLight,
                accentColor = LifeOsPalette.RoseFg,
                onCopyJson = {
                    copyTextToClipboard(context, json.encodeToString(store), "Memories JSON")
                    feedbackBanner = "Memories JSON copied to clipboard"
                },
                onOpenJsonSync = { showJsonDialog = true }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MemoryStatPill("ARCHIVED", "${store.memories.size}", Modifier.weight(1f))
                    MemoryStatPill("PLACES", "$uniqueLocations", Modifier.weight(1f))
                    MemoryStatPill("FAVORITES", "$favoriteCount", Modifier.weight(1f))
                }
            }
        }

        if (feedbackBanner != null) {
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
                        Text(feedbackBanner!!, style = MaterialTheme.typography.bodySmall, color = LifeOsPalette.Emerald)
                        IconButton(onClick = { feedbackBanner = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = colors.sub, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Search, Favorites, Sort & Category Filters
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
                        placeholder = { Text("Search moments, places, tags...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("memories_search_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { Text("Favorites ($favoriteCount)") },
                            leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = !newestFirst,
                            onClick = { newestFirst = !newestFirst },
                            label = { Text(if (newestFirst) "Newest First" else "Oldest First") },
                            leadingIcon = { Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter.equals(cat, ignoreCase = true),
                                onClick = { categoryFilter = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredMemories.isEmpty()) {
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
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = LifeOsPalette.Rose, modifier = Modifier.size(40.dp))
                        Text("No memories match these filters", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Button(
                            onClick = {
                                if (store.memories.isEmpty()) showAddDialog = true
                                else {
                                    categoryFilter = "All"
                                    onlyFavorites = false
                                    searchQuery = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (store.memories.isEmpty()) "Capture First Memory" else "Clear Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredMemories, key = { it.id }) { memory ->
                Surface(
                    onClick = { selectedMemory = memory },
                    modifier = Modifier.fillMaxWidth().testTag("memory_card_${memory.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .background(colors.paper),
                            contentAlignment = Alignment.Center
                        ) {
                            if (memory.image.isNotBlank()) {
                                AsyncImage(
                                    model = memory.image,
                                    contentDescription = memory.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = colors.sub, modifier = Modifier.size(44.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { onToggleFavorite(memory.id) },
                                    shape = RoundedCornerShape(100.dp),
                                    color = Color(0xAA101110)
                                ) {
                                    Icon(
                                        if (memory.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite memory",
                                        tint = if (memory.isFavorite) LifeOsPalette.Rose else Color.White,
                                        modifier = Modifier.padding(8.dp).size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xBA101110)
                            ) {
                                Text(
                                    memory.category.uppercase(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(memory.title, style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.sub, modifier = Modifier.size(13.dp))
                                    Text(memory.date, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                }
                                if (memory.location.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = colors.goldInk, modifier = Modifier.size(13.dp))
                                        Text(memory.location, style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                    }
                                }
                            }
                            if (memory.description.isNotBlank()) {
                                Text(
                                    memory.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.sub,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (memory.tags.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    memory.tags.forEach { tag ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = colors.paper, border = BorderStroke(1.dp, colors.edge)) {
                                            Text("#$tag", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = colors.sub)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (syncedSelected != null) {
        MemoryStoryModal(
            memory = syncedSelected,
            onDismiss = { selectedMemory = null },
            onToggleFavorite = { onToggleFavorite(syncedSelected.id) },
            onCopyStory = {
                copyTextToClipboard(context, "${syncedSelected.title} (${syncedSelected.date})\n${syncedSelected.location}\n\n${syncedSelected.description}", syncedSelected.title)
                feedbackBanner = "Story copied to clipboard"
            },
            onDelete = {
                onDeleteMemory(syncedSelected.id)
                selectedMemory = null
            }
        )
    }

    if (showAddDialog) {
        AddMemoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { item ->
                onAddMemory(item)
                showAddDialog = false
            }
        )
    }

    if (showJsonDialog) {
        JsonSyncDialog(
            title = "Memories Archive JSON",
            targetFileLabel = "data/memories.json",
            jsonContent = json.encodeToString(store),
            accentColor = LifeOsPalette.RoseFg,
            onDismiss = { showJsonDialog = false },
            onImportJson = onImportJson,
            onResetBaseline = onResetBaseline
        )
    }
}

@Composable
private fun MemoryStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalLifeOsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.panel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.sub)
            Text(value, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleMedium, color = colors.ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MemoryStoryModal(
    memory: MemoryItem,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyStory: () -> Unit,
    onDelete: () -> Unit
) {
    BackHandler { onDismiss() }
    val colors = LocalLifeOsColors.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(280.dp).background(colors.panel)) {
                    if (memory.image.isNotBlank()) {
                        AsyncImage(
                            model = memory.image,
                            contentDescription = memory.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilledIconButton(
                            onClick = onDismiss,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xAA101110), contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledIconButton(
                                onClick = onToggleFavorite,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xAA101110), contentColor = if (memory.isFavorite) LifeOsPalette.Rose else Color.White)
                            ) {
                                Icon(if (memory.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Toggle favorite")
                            }
                            FilledIconButton(
                                onClick = onCopyStory,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xAA101110), contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy story")
                            }
                            FilledIconButton(
                                onClick = onDelete,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xAA101110), contentColor = LifeOsPalette.Rose)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memory")
                            }
                        }
                    }
                }

                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionKicker("${memory.category} · ${memory.date}")
                    Text(memory.title, style = MaterialTheme.typography.displayMedium, color = colors.ink)
                    if (memory.location.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = colors.goldInk, modifier = Modifier.size(16.dp))
                            Text(memory.location, style = MaterialTheme.typography.titleSmall, color = colors.goldInk)
                        }
                    }
                    HorizontalDivider(color = colors.edge)
                    Text(memory.description, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                }
            }
        }
    }
}

@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (MemoryItem) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current

    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var category by remember { mutableStateOf("Travel") }
    var location by remember { mutableStateOf("") }
    var imageUriOrUrl by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker storing a local durable copy in filesDir/memories
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "memories").apply { mkdirs() }
                val outFile = File(dir, "mem_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                Uri.fromFile(outFile).toString()
            }.getOrDefault(uri.toString())
            imageUriOrUrl = savedPath
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 560.dp).heightIn(max = 740.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Capture Memory", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.sub) }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelMedium, color = LifeOsPalette.Rose)
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Memory Title *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MEMORY_DEFAULT_CATEGORIES.filter { it != "All" }.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }

                // Zero-permission Photo Picker button + manual URL
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_memory_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Photo from Gallery")
                }

                OutlinedTextField(
                    value = imageUriOrUrl,
                    onValueChange = { imageUriOrUrl = it },
                    label = { Text("Image URL or Selected Photo *") },
                    placeholder = { Text("https://... or select from gallery") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Story & Notes *") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isBlank() || description.isBlank()) {
                                errorMsg = "Please provide a title and memory story."
                            } else {
                                onSave(
                                    MemoryItem(
                                        id = "${System.currentTimeMillis()}",
                                        date = date.trim().ifBlank { LocalDate.now().toString() },
                                        title = title.trim(),
                                        description = description.trim(),
                                        category = category,
                                        tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                        image = imageUriOrUrl.trim(),
                                        location = location.trim(),
                                        isFavorite = false
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_memory_button")
                    ) { Text("Save Memory") }
                }
            }
        }
    }
}
