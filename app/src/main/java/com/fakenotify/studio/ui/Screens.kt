package com.fakenotify.studio.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fakenotify.studio.data.ImageUtils
import com.fakenotify.studio.data.NotifData
import com.fakenotify.studio.data.NotifIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DELAYS = listOf(0, 5, 10, 30, 60, 300, 900, 3600)

// ---------------------------------------------------------------- Home
@Composable
fun HomeScreen(
    state: AppState,
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val transition = rememberInfiniteTransition(label = "home")
    val glow by transition.animateColor(
        initialValue = NeonGreen,
        targetValue = NeonPurple,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "glow"
    )
    val cursor by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "cursor"
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("> root@fakenotify:~$ ./start", color = NeonGreen.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FAKENOTIFY_STUDIO", color = glow, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text("█", color = NeonGreen.copy(alpha = cursor), fontFamily = FontFamily.Monospace, fontSize = 22.sp)
        }
        Text("Craft custom local notifications. Offline. Instant.", color = TextDim)

        AnimatedVisibility(visible = !permissionGranted) {
            NeonCard(borderColor = NeonPurple) {
                Column {
                    Text("⚠ Notifications are disabled", color = NeonPurple, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Allow notifications so FakeNotify Studio can display them.", color = TextDim, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    NeonButton("Allow notifications", color = NeonPurple, onClick = onRequestPermission)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("SENT", state.history.size.toString(), NeonGreen, Modifier.weight(1f))
            StatCard("TEMPLATES", state.templates.size.toString(), NeonPurple, Modifier.weight(1f))
        }

        SectionLabel("// quick actions")
        ActionCard("Create notification", "Design and send a new notification", Icons.Filled.Add, NeonGreen) { onNavigate(Routes.CREATE) }
        ActionCard("Saved templates", "Reuse your favourite setups", Icons.Filled.Star, NeonPurple) { onNavigate(Routes.TEMPLATES) }
        ActionCard("History", "Everything you have sent", Icons.AutoMirrored.Filled.List, NeonGreen) { onNavigate(Routes.HISTORY) }
        ActionCard("About", "What this app does", Icons.Filled.Info, NeonPurple) { onNavigate(Routes.ABOUT) }
    }
}

// ---------------------------------------------------------------- Create
@Composable
fun CreateScreen(
    state: AppState,
    onPreview: () -> Unit,
    onSend: () -> Unit,
    onSaveTemplate: (String) -> Unit
) {
    val context = LocalContext.current
    var showSaveDialog by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val path = ImageUtils.saveIcon(context, uri)
            if (path != null) state.imagePath = path
            else Toast.makeText(context, "Could not load this image", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Create", "Design your notification")
        NotificationPreviewCard(state.appName, state.title, state.message, state.iconKey, state.imagePath)

        NeonTextField(state.appName, { state.appName = it }, "Displayed app name")
        NeonTextField(state.title, { state.title = it }, "Title")
        NeonTextField(state.message, { state.message = it }, "Message", singleLine = false)

        SectionLabel("// icon")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NotifIcons.all.forEach { (key, res) ->
                val selected = state.iconKey == key
                val bg by animateColorAsState(if (selected) NeonGreen else Surface2, label = "iconBg")
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(shape)
                        .background(bg)
                        .border(1.dp, if (selected) NeonGreen else LineColor, shape)
                        .clickable { state.iconKey = key },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(res), contentDescription = key, tint = if (selected) Color.Black else NeonGreen)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(
                if (state.imagePath == null) "Upload image" else "Change image",
                color = NeonPurple,
                icon = Icons.Filled.Face
            ) { picker.launch("image/*") }
            if (state.imagePath != null) {
                TextButton(onClick = { state.imagePath = null }) { Text("Remove", color = NeonPurple) }
            }
        }
        Text(
            "The status-bar icon uses the selected symbol; an uploaded image is shown as the large notification picture.",
            color = TextDim,
            fontSize = 12.sp
        )

        SectionLabel("// delivery")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DELAYS.forEach { d ->
                DelayChip(formatDelay(d), state.delaySeconds == d) { state.delaySeconds = d }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Preview", Modifier.weight(1f)) { onPreview() }
            NeonButton(
                if (state.delaySeconds > 0) "Schedule" else "Send",
                Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.Send
            ) { onSend() }
        }
        GhostButton("Save as template", Modifier.fillMaxWidth(), color = NeonPurple, icon = Icons.Filled.Star) {
            showSaveDialog = true
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf(state.title.take(30)) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = Surface1,
            title = { Text("Save template", color = NeonGreen, fontFamily = FontFamily.Monospace) },
            text = { NeonTextField(name, { name = it }, "Template name") },
            confirmButton = {
                TextButton(onClick = {
                    onSaveTemplate(name.ifBlank { "Template" })
                    showSaveDialog = false
                }) { Text("Save", color = NeonGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = TextDim) }
            }
        )
    }
}

// ---------------------------------------------------------------- Preview
@Composable
fun PreviewScreen(state: AppState, onBack: () -> Unit, onSend: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(600)) }
    val now = Date()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader("Preview", "How it will look", onBack)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1A0B2E), Color(0xFF05140A))))
                .padding(16.dp)
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now), color = TextDim)
                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier.graphicsLayer {
                        alpha = appear.value
                        translationY = (1f - appear.value) * 60f
                    }
                ) {
                    NotificationPreviewCard(
                        state.appName, state.title, state.message, state.iconKey, state.imagePath,
                        timeLabel = if (state.delaySeconds > 0) "in ${formatDelay(state.delaySeconds)}" else "now"
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("App label", state.appName.ifBlank { "FakeNotify" })
                InfoRow("Icon", state.iconKey)
                InfoRow("Image", if (state.imagePath != null) "custom" else "none")
                InfoRow("Delivery", if (state.delaySeconds > 0) "after ${formatDelay(state.delaySeconds)}" else "immediately")
            }
        }
        NeonButton(
            if (state.delaySeconds > 0) "Schedule notification" else "Send notification",
            Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Filled.Send
        ) { onSend() }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text(value, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- History
@Composable
fun HistoryScreen(state: AppState, onResend: (NotifData) -> Unit, onClear: () -> Unit) {
    LaunchedEffect(Unit) { state.refresh() }
    var confirm by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenHeader("History", "${state.history.size} delivered") }
            if (state.history.isNotEmpty()) {
                IconButton(onClick = { confirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Clear history", tint = NeonPurple)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.history.isEmpty()) {
            EmptyState("No notifications yet", "Notifications you send will appear here.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                itemsIndexed(state.history, key = { i, n -> "$i-${n.id}-${n.timestamp}" }) { _, n ->
                    Column(Modifier.animateItem()) {
                        NotificationPreviewCard(
                            n.appName, n.title, n.message, n.iconKey, n.imagePath,
                            timeLabel = fmt.format(Date(n.timestamp))
                        )
                        TextButton(onClick = { onResend(n) }) {
                            Text("↻ Send again", color = NeonGreen, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }

    if (confirm) {
        ConfirmDialog("Clear history?", "All history entries will be removed.", "Clear", onConfirm = {
            onClear()
            confirm = false
        }, onDismiss = { confirm = false })
    }
}

// ---------------------------------------------------------------- Templates
@Composable
fun TemplatesScreen(
    state: AppState,
    onUse: (NotifData) -> Unit,
    onSend: (NotifData) -> Unit,
    onDelete: (NotifData) -> Unit
) {
    var toDelete by remember { mutableStateOf<NotifData?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        ScreenHeader("Templates", "${state.templates.size} saved")
        Spacer(Modifier.height(12.dp))
        if (state.templates.isEmpty()) {
            EmptyState("No templates yet", "Use \"Save as template\" on the Create screen.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                itemsIndexed(state.templates, key = { _, n -> n.id }) { _, n ->
                    NeonCard(Modifier.animateItem(), borderColor = NeonPurple.copy(alpha = 0.5f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(n.templateName.ifBlank { "Template" }, color = NeonPurple, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            NotificationPreviewCard(
                                n.appName, n.title, n.message, n.iconKey, n.imagePath,
                                timeLabel = if (n.delaySeconds > 0) "+${formatDelay(n.delaySeconds)}" else "now"
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onUse(n) }) { Text("Edit / use", color = NeonGreen) }
                                TextButton(onClick = { onSend(n) }) { Text("Send", color = NeonGreen) }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { toDelete = n }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete template", tint = NeonPurple)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { n ->
        ConfirmDialog("Delete template?", "\"${n.templateName}\" will be removed.", "Delete", onConfirm = {
            onDelete(n)
            toDelete = null
        }, onDismiss = { toDelete = null })
    }
}

// ---------------------------------------------------------------- Settings
@Composable
fun SettingsScreen(
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onCancelScheduled: () -> Unit,
    onClearHistory: () -> Unit,
    onAbout: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Settings", "System & app preferences")

        NeonCard(borderColor = if (permissionGranted) NeonGreen else NeonPurple) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notification permission", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    if (permissionGranted) "✓ Granted" else "✗ Not granted",
                    color = if (permissionGranted) NeonGreen else NeonPurple,
                    fontFamily = FontFamily.Monospace
                )
                if (!permissionGranted) NeonButton("Request permission", onClick = onRequestPermission)
                GhostButton("Open system notification settings") { onOpenSystemSettings() }
            }
        }

        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Scheduled notifications", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Cancel every notification that is still waiting to be delivered.", color = TextDim, fontSize = 13.sp)
                GhostButton("Cancel scheduled", color = NeonPurple) { onCancelScheduled() }
            }
        }

        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("History", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Remove all entries from the notification history.", color = TextDim, fontSize = 13.sp)
                GhostButton("Clear history", color = NeonPurple) { confirmClear = true }
            }
        }

        NeonCard(onClick = onAbout) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = NeonGreen)
                Spacer(Modifier.width(12.dp))
                Text("About FakeNotify Studio", color = Color.White)
            }
        }

        Text("Version 1.0.0", color = TextDim, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }

    if (confirmClear) {
        ConfirmDialog("Clear history?", "All history entries will be removed.", "Clear", onConfirm = {
            onClearHistory()
            confirmClear = false
        }, onDismiss = { confirmClear = false })
    }
}

// ---------------------------------------------------------------- About
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("About", "FakeNotify Studio v1.0.0", onBack)
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What it does", color = NeonGreen, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text(
                    "FakeNotify Studio creates real local Android notifications with your own label, icon, " +
                        "title and message. You can send them instantly or after a delay, keep a history " +
                        "and save templates. Everything works offline – no server, no account.",
                    color = TextMain
                )
            }
        }
        NeonCard(borderColor = NeonPurple) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fair use", color = NeonPurple, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text(
                    "All notifications are generated by FakeNotify Studio itself. Android always attributes " +
                        "them to this app (long-press a notification to see it). They are not sent by Instagram, " +
                        "WhatsApp, Google or any other app. Use it for fun, mockups and testing – not to deceive people.",
                    color = TextMain
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Shared dialog
@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text(title, color = NeonGreen, fontFamily = FontFamily.Monospace) },
        text = { Text(text, color = TextMain) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = NeonPurple) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextDim) } }
    )
}
