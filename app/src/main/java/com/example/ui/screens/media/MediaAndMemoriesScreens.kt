package com.example.ui.screens.media

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.TalqentEmptyState
import com.example.ui.theme.AccentSlate
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import com.example.util.extractFirstLinkPreview
import kotlinx.coroutines.delay

/** Screen 12: Camera (with graceful runtime CAMERA permission & zero-permission Photo Picker) */
@Composable
fun CameraScreen(
    onOpenEditor: (String) -> Unit,
    onOpenVideoNote: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val g = LocalTalqentGlass.current
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onOpenEditor(uri.lastPathSegment ?: "Picked_Photo.jpg")
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Camera", if (cameraGranted) "Ready to capture" else "Permission optional", onBack = onBack)
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(g.brandDark, AccentSlate, g.brand))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Viewfinder", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (cameraGranted) "Calm Liquid-Glass viewfinder active" else "Tap below to grant camera access or pick a photo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        if (!cameraGranted) {
                            Spacer(Modifier.height(12.dp))
                            GlassPill(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }, testTag = "grant_camera_btn") {
                                Text("Enable Camera", style = MaterialTheme.typography.labelLarge, color = g.brand)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassPill(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        testTag = "camera_gallery_btn"
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Gallery", tint = g.brand, modifier = Modifier.size(20.dp))
                    }
                    Surface(
                        onClick = { onOpenEditor("Capture_${System.currentTimeMillis() % 10000}.jpg") },
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(5.dp, g.brand),
                        modifier = Modifier.size(76.dp).testTag("camera_shutter_btn")
                    ) {}
                    GlassPill(onClick = onOpenVideoNote, testTag = "camera_videonote_btn") {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video Note", tint = g.brand, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/** Screen 40: Photo Editor */
@Composable
fun PhotoEditorScreen(
    photoLabel: String,
    onOpenCrop: () -> Unit,
    onSend: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var filter by remember { mutableStateOf("Natural") }
    var brightness by remember { mutableFloatStateOf(0.55f) }
    var caption by remember { mutableStateOf("") }

    val tint = when (filter) {
        "Noir" -> listOf(Color(0xFF27272A), Color(0xFF09090B))
        "Silver" -> listOf(Color(0xFFA1A1AA), Color(0xFF3F3F46))
        "Graphite" -> listOf(Color(0xFF52525B), Color(0xFF18181B))
        "Contrast" -> listOf(Color(0xFF18181B), Color(0xFF000000))
        else -> listOf(Color(0xFF71717A), Color(0xFF27272A))
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Photo Editor", photoLabel, onBack = onBack) {
                GlassPill(onClick = onOpenCrop, testTag = "editor_crop_btn") {
                    Icon(Icons.Rounded.Crop, contentDescription = "Crop", tint = g.brand, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Crop", style = MaterialTheme.typography.labelMedium)
                }
            }
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(tint)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White.copy(alpha = brightness.coerceIn(0.3f, 1f)), modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("$filter Filter · ${(brightness * 100).toInt()}% light", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Natural", "Noir", "Silver", "Graphite", "Contrast").forEach { f ->
                        GlassPill(selected = filter == f, onClick = { filter = f }) {
                            Text(f, style = MaterialTheme.typography.labelMedium, color = if (filter == f) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    colors = SliderDefaults.colors(thumbColor = g.brand, activeTrackColor = g.brand)
                )
                OutlinedTextField(caption, { caption = it }, label = { Text("Add caption") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = PillShape)
                Button(
                    onClick = { onSend(caption.ifBlank { "Shared edited photo ($photoLabel · $filter)" }) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("editor_send_btn"),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Photo")
                }
            }
        }
    }
}

/** Screen 18: Crop & Rotate */
@Composable
fun CropRotateScreen(onApply: () -> Unit, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    var angle by remember { mutableFloatStateOf(0f) }
    var aspect by remember { mutableStateOf("1:1") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Crop & Rotate", "Aspect $aspect · ${angle.toInt()}°", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (aspect == "9:16") 0.55f else 0.85f)
                            .aspectRatio(
                                when (aspect) {
                                    "4:5" -> 0.8f
                                    "16:9" -> 1.77f
                                    "9:16" -> 0.56f
                                    else -> 1f
                                }
                            )
                            .rotate(angle)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(g.brand, AccentSlate)))
                            .border(2.dp, Color.White, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$aspect", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("1:1", "4:5", "16:9", "9:16").forEach { r ->
                            GlassPill(selected = aspect == r, onClick = { aspect = r }) {
                                Text(r, style = MaterialTheme.typography.labelLarge, color = if (aspect == r) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { angle = (angle + 90f) % 360f }, modifier = Modifier.weight(1f).height(50.dp), shape = PillShape) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate", tint = g.brand)
                            Spacer(Modifier.width(6.dp))
                            Text("Rotate 90°", color = g.brand)
                        }
                        Button(onClick = onApply, modifier = Modifier.weight(1f).height(50.dp).testTag("crop_apply_btn"), shape = PillShape, colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

/** Screen 56: Video Note Recorder */
@Composable
fun VideoNoteScreen(onSendNote: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val g = LocalTalqentGlass.current
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    var recording by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(recording) {
        if (recording) {
            while (recording) {
                delay(1000L)
                seconds += 1
            }
        }
    }

    val pulse by rememberInfiniteTransition(label = "rec").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "rec_p"
    )

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Video Note", "Circular voice & video clip", onBack = onBack)
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("%02d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"))
                Box(
                    modifier = Modifier
                        .size((220 * if (recording) pulse else 1f).dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(g.brand, AccentSlate)))
                        .border(5.dp, if (recording) g.danger else Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Video note preview", tint = Color.White, modifier = Modifier.size(64.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!micGranted) {
                        OutlinedButton(onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) }, shape = PillShape) {
                            Text("Enable Microphone", color = g.brand)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { recording = !recording },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("videonote_record_btn"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(containerColor = if (recording) g.danger else g.brand, contentColor = g.onBrand)
                        ) {
                            Icon(if (recording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (recording) "Stop" else "Record")
                        }
                        OutlinedButton(
                            onClick = { onSendNote("0:${"%02d".format(seconds.coerceAtLeast(6))}") },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("videonote_send_btn"),
                            shape = PillShape
                        ) {
                            Text("Send Clip", color = g.brand)
                        }
                    }
                }
            }
        }
    }
}

/** Screen 36: Media Gallery */
@Composable
fun MediaGalleryScreen(
    conversationTitle: String,
    messages: List<ChatMessage> = emptyList(),
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var tab by remember { mutableStateOf("Photos") }
    val items = remember(messages, tab) {
        when (tab) {
            "Docs" -> messages
                .filter { it.kind == "file" }
                .map { "${it.text} · ${it.timeLabel}" }
            "Links" -> messages
                .mapNotNull { m -> extractFirstLinkPreview(m.text)?.let { "${it.url} · ${m.timeLabel}" } }
            else -> messages
                .filter { it.kind == "image" || it.kind == "video_note" }
                .map { "${it.text} · ${it.timeLabel}" }
        }
    }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Media Gallery", conversationTitle.ifBlank { "Shared items" }, onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Photos", "Docs", "Links").forEach { t ->
                        GlassPill(selected = tab == t, onClick = { tab = t }) {
                            Text(t, style = MaterialTheme.typography.labelLarge, color = if (tab == t) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                if (items.isEmpty()) {
                    GlassPanel {
                        TalqentEmptyState(
                            icon = if (tab == "Docs") Icons.Rounded.Description else Icons.Rounded.Image,
                            title = "No ${tab.lowercase()} shared yet",
                            subtitle = "Shared ${tab.lowercase()} in this chat will appear here."
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(items) { label ->
                            GlassPanel {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(g.brand.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                        Icon(if (tab == "Docs") Icons.Rounded.Description else Icons.Rounded.Image, contentDescription = null, tint = g.brand)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 38: Memories */
@Composable
fun MemoriesScreen(
    highlights: List<Triple<String, String, Color>> = emptyList(),
    onBack: () -> Unit
) {
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Memories", "Highlights from your chats", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (highlights.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "No memories yet",
                                subtitle = "Star important messages or share photos in your chats to see highlights here."
                            )
                        }
                    }
                } else {
                    items(highlights) { (title, body, accent) ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = accent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(22.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(10.dp))
                                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(body, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
                            }
                        }
                    }
                }
            }
        }
    }
}
