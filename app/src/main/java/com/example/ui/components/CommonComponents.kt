package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors

@Composable
fun ArchiveMark(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalLifeOsColors.current
    val tileColor = if (colors.isDark) colors.gold else Color(0xFF28271C)
    Box(
        modifier = modifier
            .size(size)
            .rotate(-6f),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                LeafTile(tileColor, (size - 2.dp) / 2)
                LeafTile(tileColor, (size - 2.dp) / 2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                LeafTile(tileColor, (size - 2.dp) / 2)
                LeafTile(tileColor, (size - 2.dp) / 2)
            }
        }
    }
}

@Composable
private fun LeafTile(color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 2.dp, bottomEnd = 7.dp, bottomStart = 2.dp))
            .background(color)
    )
}

@Composable
fun SectionKicker(
    text: String,
    icon: ImageVector? = null,
    tint: Color = LocalLifeOsColors.current.sub,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = tint
        )
    }
}

@Composable
fun CollectionCoverHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAdd: () -> Unit,
    coverColorDark: Color,
    coverColorLight: Color,
    accentColor: Color,
    onCopyJson: () -> Unit,
    onOpenJsonSync: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val colors = LocalLifeOsColors.current
    val coverBg = if (colors.isDark) coverColorDark else coverColorLight
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = coverBg,
        border = BorderStroke(1.dp, colors.edge)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.sub
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("collection_add_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (colors.isDark) accentColor else LifeOsPalette.FeatureInk,
                        contentColor = if (colors.isDark) LifeOsPalette.FeatureInk else Color.White
                    ),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = actionLabel, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }

                Box {
                    OutlinedButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("data_tools_button"),
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, colors.edge),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink)
                    ) {
                        Text("Data tools")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Open data tools", modifier = Modifier.size(16.dp))
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy JSON") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onCopyJson()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sync & backup") },
                            leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onOpenJsonSync()
                            }
                        )
                        if (extraActionLabel != null && onExtraAction != null) {
                            DropdownMenuItem(
                                text = { Text(extraActionLabel) },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onExtraAction()
                                }
                            )
                        }
                    }
                }
            }

            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

@Composable
fun JsonSyncDialog(
    title: String,
    targetFileLabel: String,
    jsonContent: String,
    accentColor: Color = LifeOsPalette.Gold,
    onDismiss: () -> Unit,
    onImportJson: (String) -> Boolean,
    onResetBaseline: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalLifeOsColors.current
    var copied by remember { mutableStateOf(false) }
    var showImportBox by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.edge)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Text(targetFileLabel, style = MaterialTheme.typography.labelMedium, color = colors.sub)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_json_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close dialog", tint = colors.sub)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            copyTextToClipboard(context, jsonContent, title)
                            copied = true
                            statusMsg = "Copied JSON to clipboard"
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_json_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = LifeOsPalette.FeatureInk),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "Copied" else "Copy")
                    }

                    OutlinedButton(
                        onClick = { shareText(context, jsonContent, title) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("share_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }

                    OutlinedButton(
                        onClick = { showImportBox = !showImportBox },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("toggle_import_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                }

                if (showImportBox) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        label = { Text("Paste valid JSON to import") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 160.dp),
                        textStyle = LocalTextStyle.current.copy(fontFamily = JetBrainsMonoFamily)
                    )
                    Button(
                        onClick = {
                            if (onImportJson(importText)) {
                                statusMsg = "JSON imported successfully"
                                showImportBox = false
                            } else {
                                statusMsg = "Invalid JSON structure"
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_import_json_button")
                    ) {
                        Text("Apply Imported JSON")
                    }
                }

                if (statusMsg != null) {
                    Text(
                        text = statusMsg!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = LifeOsPalette.Emerald
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0C0D0C))
                        .border(1.dp, colors.edge, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = jsonContent,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFAFE5C4)
                    )
                }

                if (onResetBaseline != null) {
                    TextButton(
                        onClick = {
                            onResetBaseline()
                            statusMsg = "Reset to bundled archive baseline"
                        },
                        modifier = Modifier.align(Alignment.End).testTag("reset_baseline_button"),
                        colors = ButtonDefaults.textButtonColors(contentColor = LifeOsPalette.Rose)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to Default Baseline")
                    }
                }
            }
        }
    }
}

fun copyTextToClipboard(context: Context, text: String, label: String = "Life-OS") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareText(context: Context, text: String, subject: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share $subject"))
}
