package com.cubeloader.app

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

private fun copyText(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("CubeLoader", text))
    toast(ctx, "Copied")
}

private fun emojiFor(type: String): String = when (type) {
    "World" -> "🌍"
    "Template" -> "🌍"
    "Pack" -> "🎨"
    "Add-on" -> "🧩"
    else -> "📄"
}

/* ------------------------------ HOME ------------------------------ */

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val info = remember(tick) { Minecraft.info(ctx) }
    val count = remember(tick) { Library.count(ctx) }

    val float = rememberInfiniteTransition(label = "float")
    val floatY by float.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "floatY"
    )

    Row(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(240.dp)
                        .background(
                            Brush.radialGradient(listOf(Green.copy(alpha = 0.35f), Color.Transparent)),
                            CircleShape
                        )
                )
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "CubeLoader logo",
                    modifier = Modifier
                        .size(170.dp)
                        .offset(y = floatY.dp)
                        .clip(RoundedCornerShape(32.dp))
                )
            }
            Text("CubeLoader", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text("Launch  •  Manage  •  Mod", color = Muted)
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CubeCard {
                if (info != null) {
                    Text("●  Minecraft detected", fontWeight = FontWeight.Bold, color = Green)
                    Text("Ready to launch", color = Muted, fontSize = 13.sp)
                } else {
                    Text("●  Minecraft not found", fontWeight = FontWeight.Bold, color = Red)
                    Text("Install Minecraft (Bedrock) on this phone first.", color = Muted, fontSize = 13.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Minecraft", info?.versionName ?: "-", Modifier.weight(1f))
                StatTile("Library", "$count item(s)", Modifier.weight(1f))
            }

            GradientButton(
                text = "▶   LAUNCH MINECRAFT",
                modifier = Modifier.fillMaxWidth(),
                enabled = info != null
            ) {
                if (!Minecraft.launch(ctx)) toast(ctx, "Could not launch Minecraft")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Refresh status", Muted) { tick++ }
            }
        }
    }
}

/* ----------------------------- LIBRARY ---------------------------- */

private val filters = listOf("All", "Worlds", "Packs", "Add-ons")

private fun matches(item: LibraryItem, filter: String): Boolean = when (filter) {
    "Worlds" -> item.type == "World" || item.type == "Template"
    "Packs" -> item.type == "Pack"
    "Add-ons" -> item.type == "Add-on"
    else -> true
}

@Composable
fun LibraryScreen() {
    val ctx = LocalContext.current
    var library by remember { mutableStateOf(Library.list(ctx)) }
    var filter by remember { mutableStateOf("All") }
    var pendingSave by remember { mutableStateOf<LibraryItem?>(null) }
    var pendingDelete by remember { mutableStateOf<LibraryItem?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        var added = 0
        uris.forEach { if (Library.importFrom(ctx, it)) added++ }
        library = Library.list(ctx)
        toast(ctx, "Added $added file(s)")
    }

    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val target = pendingSave
        if (uri != null && target != null) {
            toast(ctx, if (Library.exportTo(ctx, target.file, uri)) "Saved" else "Could not save")
        }
        pendingSave = null
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CardBg,
            title = { Text("Delete file?") },
            text = { Text("Remove ${toDelete.title} from your library?") },
            confirmButton = {
                TextButton(onClick = {
                    toDelete.file.delete()
                    library = Library.list(ctx)
                    pendingDelete = null
                }) { Text("Delete", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    val visible = library.filter { matches(it, filter) }

    Row(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.width(220.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeader("Library", "${library.size} item(s)")
            GradientButton(text = "+   ADD FILES", modifier = Modifier.fillMaxWidth()) {
                picker.launch(arrayOf("*/*"))
            }
            Text("Filter", color = Muted, fontSize = 12.sp)
            filters.forEach { f -> Chip(f, filter == f) { filter = f } }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (visible.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("📦", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (library.isEmpty()) "Your library is empty" else "Nothing in this filter",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Add a .mcworld, .mcpack, .mcaddon or .mctemplate file",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.file.name }) { item ->
                        CubeCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(emojiFor(item.type), fontSize = 28.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.file.name,
                                        color = Muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TypeBadge(item.type)
                                Text(item.size, color = Muted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillButton("Import", Green) {
                                    if (!Minecraft.importFile(ctx, item.file)) {
                                        toast(ctx, "Could not open in Minecraft")
                                    }
                                }
                                PillButton("Save", Cyan) {
                                    pendingSave = item
                                    saver.launch(item.file.name)
                                }
                                PillButton("Delete", Red) {
                                    if (Prefs.confirmDelete(ctx)) {
                                        pendingDelete = item
                                    } else {
                                        item.file.delete()
                                        library = Library.list(ctx)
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

/* ------------------------------ GAME ------------------------------ */

@Composable
fun GameScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val rows = remember(tick) { Minecraft.report(ctx) }
    var running by remember { mutableStateOf(false) }
    var labLog by remember { mutableStateOf<List<String>>(emptyList()) }

    Row(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeader("Game info", "Your phone and installed Minecraft")
            CubeCard {
                rows.forEach { (key, value) ->
                    Text(key, color = Muted, fontSize = 12.sp)
                    Text(value, modifier = Modifier.padding(bottom = 8.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Refresh", Muted) { tick++ }
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeader("Clone lab (beta)", "Step 1 of running Minecraft inside CubeLoader")
            CubeCard {
                Text(
                    "Checks whether your Minecraft can be loaded inside CubeLoader with its own " +
                        "separate data. It only reads your Minecraft and writes to CubeLoader's own " +
                        "storage. Your original game is never changed.",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = if (running) "WORKING..." else "RUN CLONE CHECK",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !running
                ) {
                    scope.launch {
                        running = true
                        labLog = CloneLab.run(ctx)
                        running = false
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Copy all", Cyan) {
                        val text = rows.joinToString("\n") { "${it.first}: ${it.second}" } +
                            "\n\n" + labLog.joinToString("\n")
                        copyText(ctx, text)
                    }
                    PillButton("Clear clone files", Red) {
                        CloneLab.clear(ctx)
                        toast(ctx, "Clone files cleared")
                    }
                }
            }
            if (labLog.isNotEmpty()) {
                CubeCard {
                    labLog.forEach { line ->
                        Text(
                            line,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = when {
                                line.startsWith("FAIL") -> Red
                                line.startsWith("OK") -> Green
                                line.startsWith("---") -> Cyan
                                else -> Color.White
                            }
                        )
                    }
                }
            }
        }
    }
}

/* ---------------------------- SETTINGS ---------------------------- */

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Green
            )
        )
    }
}

@Composable
private fun UpdateCard(updater: UpdateController, version: String) {
    val ctx = LocalContext.current
    val s = updater.state

    if (s is UpdateState.Available) {
        val sizeNote = if (s.info.sizeBytes > 0) " (${Updater.sizeText(s.info.sizeBytes)})" else ""
        val notes = s.info.notes.trim().take(300)
        AlertDialog(
            onDismissRequest = { updater.dismiss() },
            containerColor = CardBg,
            title = { Text("Update available") },
            text = {
                Text(
                    "CubeLoader v${s.info.version}$sizeNote is ready. Download it now?" +
                        if (notes.isNotEmpty()) "\n\n$notes" else ""
                )
            },
            confirmButton = {
                TextButton(onClick = { updater.download(s.info) }) {
                    Text("Download", color = Green)
                }
            },
            dismissButton = {
                TextButton(onClick = { updater.dismiss() }) { Text("Not now") }
            }
        )
    }

    val busy = s is UpdateState.Checking || s is UpdateState.Downloading

    CubeCard {
        Text("Updates", fontWeight = FontWeight.Bold)
        Text("Installed: v$version", color = Green, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))

        when (s) {
            is UpdateState.Idle ->
                Text("Tap the button to look for a new version.", color = Muted, fontSize = 13.sp)
            is UpdateState.Checking ->
                Text("Checking for updates...", color = Muted, fontSize = 13.sp)
            is UpdateState.UpToDate ->
                Text("✓  The app is already up to date.", color = Green, fontWeight = FontWeight.Bold)
            is UpdateState.Available ->
                Text("Version ${s.info.version} is available.", color = Cyan, fontWeight = FontWeight.Bold)
            is UpdateState.Downloading -> {
                val frac = if (s.total > 0) s.done.toFloat() / s.total.toFloat() else 0f
                ProgressBar(frac)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.total > 0) {
                        "${Updater.sizeText(s.done)} / ${Updater.sizeText(s.total)}"
                    } else {
                        Updater.sizeText(s.done)
                    },
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            is UpdateState.Downloaded -> {
                Text("✓  Downloaded ${s.fileName}", color = Green, fontWeight = FontWeight.Bold)
                Text(
                    "Open your Downloads folder and tap the APK to install it.",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                PillButton("Open Downloads", Cyan) {
                    try {
                        ctx.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                    } catch (e: Exception) {
                        toast(ctx, "Open your Downloads folder manually")
                    }
                }
            }
            is UpdateState.Failed ->
                Text(s.message, color = Red, fontSize = 13.sp)
        }

        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = when {
                busy -> "PLEASE WAIT..."
                s is UpdateState.Available -> "DOWNLOAD UPDATE"
                else -> "CHECK FOR UPDATES"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        ) {
            if (s is UpdateState.Available) updater.download(s.info) else updater.check()
        }
    }
}

@Composable
fun SettingsScreen(updater: UpdateController) {
    val ctx = LocalContext.current
    var splash by remember { mutableStateOf(Prefs.splashEnabled(ctx)) }
    var confirm by remember { mutableStateOf(Prefs.confirmDelete(ctx)) }
    val version = remember { Updater.currentVersion(ctx) }

    Row(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeader("Settings", "Make CubeLoader yours")
            CubeCard {
                SettingRow(
                    "Opening animation",
                    "Play the animation when the app starts",
                    splash
                ) {
                    splash = it
                    Prefs.setSplashEnabled(ctx, it)
                }
                Spacer(Modifier.height(14.dp))
                SettingRow(
                    "Confirm before deleting",
                    "Ask before removing files from your library",
                    confirm
                ) {
                    confirm = it
                    Prefs.setConfirmDelete(ctx, it)
                }
            }
            CubeCard {
                Text("About", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Launches the Minecraft you already have installed and helps you manage " +
                        "worlds, resource packs, behaviour packs and add-ons. " +
                        "CubeLoader does not contain or download Minecraft.",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            UpdateCard(updater, version)
        }
    }
}
