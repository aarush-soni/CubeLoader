package com.cubeloader.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val RELEASES_URL = "https://github.com/aarush-soni/CubeLoader/releases"

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

/* ------------------------------ HOME ------------------------------ */

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val info = remember(tick) { Minecraft.info(ctx) }
    val count = remember(tick) { Library.count(ctx) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "CubeLoader logo",
            modifier = Modifier.size(170.dp).clip(RoundedCornerShape(32.dp))
        )
        Text("CubeLoader", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text("Launch  •  Manage  •  Mod", color = Muted)

        CubeCard {
            if (info != null) {
                Text("●  Minecraft detected", fontWeight = FontWeight.Bold, color = Green)
                Text("Version ${info.versionName}", color = Muted)
            } else {
                Text("●  Minecraft not found", fontWeight = FontWeight.Bold, color = Red)
                Text("Install Minecraft (Bedrock) on this phone first.", color = Muted)
            }
        }

        CubeCard {
            Text("Library", color = Muted, fontSize = 12.sp)
            Text("$count item(s)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        GradientButton(
            text = "▶   LAUNCH MINECRAFT",
            modifier = Modifier.fillMaxWidth(),
            enabled = info != null
        ) {
            if (!Minecraft.launch(ctx)) toast(ctx, "Could not launch Minecraft")
        }

        TextButton(onClick = { tick++ }) { Text("Refresh status", color = Muted) }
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

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Library", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("Worlds, packs and add-ons", color = Muted)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { f -> Chip(f, filter == f) { filter = f } }
        }
        Spacer(Modifier.height(12.dp))

        GradientButton(text = "+   ADD FILES", modifier = Modifier.fillMaxWidth()) {
            picker.launch(arrayOf("*/*"))
        }
        Spacer(Modifier.height(12.dp))

        if (visible.isEmpty()) {
            Text(
                if (library.isEmpty()) {
                    "Nothing here yet. Add a .mcworld, .mcpack, .mcaddon or .mctemplate file."
                } else {
                    "Nothing in this filter."
                },
                color = Muted
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.file.name }) { item ->
                CubeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(item.file.name, color = Muted, fontSize = 12.sp, maxLines = 1)
                        }
                        TypeBadge(item.type)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.size, color = Muted, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            if (!Minecraft.importFile(ctx, item.file)) {
                                toast(ctx, "Could not open in Minecraft")
                            }
                        }) { Text("Import", color = Green) }
                        TextButton(onClick = {
                            pendingSave = item
                            saver.launch(item.file.name)
                        }) { Text("Save") }
                        TextButton(onClick = {
                            if (Prefs.confirmDelete(ctx)) {
                                pendingDelete = item
                            } else {
                                item.file.delete()
                                library = Library.list(ctx)
                            }
                        }) { Text("Delete", color = Red) }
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
    var tick by remember { mutableIntStateOf(0) }
    val rows = remember(tick) { Minecraft.report(ctx) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Game info", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("Details about your phone and installed Minecraft", color = Muted)

        CubeCard {
            rows.forEach { (key, value) ->
                Text(key, color = Muted, fontSize = 12.sp)
                Text(value, modifier = Modifier.padding(bottom = 10.dp))
            }
        }

        GradientButton(text = "COPY REPORT", modifier = Modifier.fillMaxWidth()) {
            val text = rows.joinToString("\n") { "${it.first}: ${it.second}" }
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("CubeLoader report", text))
            toast(ctx, "Report copied")
        }
        TextButton(onClick = { tick++ }, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh", color = Muted)
        }

        CubeCard {
            Text("Clone mode (planned)", fontWeight = FontWeight.Bold, color = Purple)
            Spacer(Modifier.height(4.dp))
            Text(
                "Runs Minecraft inside CubeLoader with its own separate data. " +
                    "This is what makes mods and full world access possible. " +
                    "Copy the report above and share it with the developer to help build it.",
                color = Muted,
                fontSize = 13.sp
            )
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
fun SettingsScreen() {
    val ctx = LocalContext.current
    var splash by remember { mutableStateOf(Prefs.splashEnabled(ctx)) }
    var confirm by remember { mutableStateOf(Prefs.confirmDelete(ctx)) }
    val version = remember {
        try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)

        CubeCard {
            SettingRow(
                "Opening animation",
                "Play the animation when the app starts",
                splash
            ) {
                splash = it
                Prefs.setSplashEnabled(ctx, it)
            }
            Spacer(Modifier.height(12.dp))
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
            Text("CubeLoader v$version", color = Green, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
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

        GradientButton(text = "CHECK FOR UPDATES", modifier = Modifier.fillMaxWidth()) {
            try {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)))
            } catch (e: Exception) {
                toast(ctx, "Could not open the browser")
            }
        }
    }
}
