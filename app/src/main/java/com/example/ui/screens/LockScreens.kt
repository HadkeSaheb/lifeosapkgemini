package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ArchiveMark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LifeOsPalette
import com.example.ui.theme.LocalLifeOsColors
import kotlinx.coroutines.delay

@Composable
fun FakeFaceLockScreen(
    onProceedToPin: () -> Unit,
    onInstantUnlock: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalLifeOsColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onProceedToPin() }
            .testTag("face_lock_screen"),
        color = colors.paper
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.rail)
                    .border(BorderStroke(1.dp, colors.edge))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clickable { onInstantUnlock() }
                        .testTag("secret_unlock_hotspot")
                ) {
                    ArchiveMark(size = 24.dp)
                    Text("Life-OS", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                }

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = colors.sub, modifier = Modifier.size(14.dp))
                        Text("Locked", style = MaterialTheme.typography.labelLarge, color = colors.sub)
                    }
                }
            }

            // Body
            Box(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = colors.panel,
                    border = BorderStroke(1.dp, colors.edge)
                ) {
                    Column {
                        // Top Print Band with Life-OS cover card & CameraX thumbnail
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFFE587), Color(0xFFF6CC4B))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            // Tilted journal book preview
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(width = 112.dp, height = 146.dp)
                                    .rotate(10f)
                                    .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, bottomStart = 4.dp))
                                    .background(Color(0xFF272922))
                                    .border(2.dp, Color(0xFF22231E), RoundedCornerShape(10.dp))
                                    .padding(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Life-OS",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LifeOsPalette.Gold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("LOG", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = LifeOsPalette.Gold)
                                        Text("VAULT", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = LifeOsPalette.Gold)
                                    }
                                }
                            }

                            // Front camera biometric thumbnail if granted
                            if (hasCameraPermission) {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            scaleType = PreviewView.ScaleType.FILL_CENTER
                                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                            providerFuture.addListener({
                                                runCatching {
                                                    val provider = providerFuture.get()
                                                    val preview = Preview.Builder().build().also {
                                                        it.surfaceProvider = surfaceProvider
                                                    }
                                                    val selector = CameraSelector.DEFAULT_FRONT_CAMERA
                                                    provider.unbindAll()
                                                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                                                }
                                            }, ContextCompat.getMainExecutor(ctx))
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color(0xFF22231E), CircleShape)
                                )
                            } else {
                                FilledIconButton(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(48.dp)
                                        .testTag("enable_camera_lock_button"),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = Color(0xFF22231E),
                                        contentColor = LifeOsPalette.Gold
                                    )
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Enable front camera preview")
                                }
                            }
                        }

                        // Copy & Unlock trigger
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.gold)
                                )
                                Text(
                                    "ARCHIVE STANDING BY",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.sub
                                )
                            }

                            Column {
                                Text("ARCHIVE", style = MaterialTheme.typography.displayLarge, color = colors.ink)
                                Text("LOCKED", style = MaterialTheme.typography.displayLarge, color = colors.goldInk)
                            }

                            HorizontalDivider(color = colors.edge)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = colors.goldInk)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Passcode verification ready", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                    Text("Tap anywhere or continue to enter 4-digit PIN.", style = MaterialTheme.typography.bodySmall, color = colors.sub)
                                }
                            }

                            Button(
                                onClick = onProceedToPin,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("enter_pin_proceed_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = LifeOsPalette.FeatureInk
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Unlock with PIN", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinLockScreen(
    onUnlocked: () -> Unit
) {
    val colors = LocalLifeOsColors.current
    var pin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val correctPin = "2718"

    LaunchedEffect(pin) {
        if (pin.length == 4) {
            if (pin == correctPin) {
                delay(120)
                onUnlocked()
            } else {
                isError = true
                delay(420)
                pin = ""
                isError = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize().testTag("pin_lock_screen"),
        color = colors.paper
    ) {
        Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
                shape = RoundedCornerShape(24.dp),
                color = colors.panel,
                border = BorderStroke(1.dp, if (isError) LifeOsPalette.Rose else colors.edge)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.gold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Archive PIN", tint = Color(0xFF211E15))
                    }

                    Text("LIFE-OS SECURITY", style = MaterialTheme.typography.titleSmall, color = colors.sub)
                    Text("ENTER PIN", style = MaterialTheme.typography.displaySmall, color = colors.ink)
                    Text(
                        text = if (isError) "Incorrect passcode. Try again." else "Enter your 4-digit archive passcode",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) LifeOsPalette.Rose else colors.sub,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        repeat(4) { idx ->
                            val filled = idx < pin.length
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isError -> LifeOsPalette.Rose
                                            filled -> colors.goldInk
                                            else -> colors.edge
                                        }
                                    )
                            )
                        }
                    }

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "DEL")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { key ->
                                    Surface(
                                        onClick = {
                                            when (key) {
                                                "C" -> {
                                                    pin = ""
                                                    isError = false
                                                }
                                                "DEL" -> {
                                                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                    isError = false
                                                }
                                                else -> {
                                                    if (pin.length < 4) {
                                                        pin += key
                                                        isError = false
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .testTag("pin_key_$key"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.paper,
                                        border = BorderStroke(1.dp, colors.edge)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (key == "DEL") {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = colors.ink,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = key,
                                                    fontSize = if (key == "C") 14.sp else 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (key == "C") colors.sub else colors.ink
                                                )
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
    }
}
