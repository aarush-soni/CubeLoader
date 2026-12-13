package com.cubeloader.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

@Composable
fun ModsScreen() {
    val ctx = LocalContext.current
    var view by remember { mutableStateOf("Mods") }
    var mods by remember { mutableStateOf(Mods.list(ctx)) }
    var pendingDelete by remember { mutableStateOf<ModItem?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        var added = 0
        uris.forEach { if (Mods.importFrom(ctx, it)) added++ }
        mods = Mods.list(ctx)
        toast(ctx, "Added $added mod(s)")
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CardBg,
            title = { Text("Remove mod?") },
            text = { Text("Remove ${toDelete.name} from CubeLoader?") },
            confirmButton = {
                TextButton(onClick = {
                    Mods.delete(ctx, toDelete)
                    mods = Mods.list(ctx)
                    pendingDelete = null
                }) { Text("Remove", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Mods", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (view == "Mods") "${mods.size} imported" else "In-game overlay",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.width(16.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Chip("My mods", view == "Mods") { view = "Mods" }
                Chip("Overlay", view == "Overlay") { view = "Overlay" }
            }
            if (view == "Mods") {
                Spacer(Modifier.width(12.dp))
                GradientButton(text = "+  Import mod", modifier = Modifier.width(160.dp)) {
                    picker.launch(arrayOf("*/*"))
                }
            }
        }

        if (view == "Overlay") {
            OverlayEditor()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CubeCard {
                        Text("How mods work here", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Imported mods are saved here and can be switched on or off. " +
                                "The mod at the top loads first. They will be loaded into the game " +
                                "once Clone mode is ready. Only import mods from sources you trust, " +
                                "because native mods run inside the game.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }
                }
                if (mods.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🧩", fontSize = 40.sp)
                            Text("No mods imported yet", fontWeight = FontWeight.Bold)
                            Text("Tap Import mod and pick a .so or mod file", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
                items(mods, key = { it.file.name }) { m ->
                    ModRow(
                        mod = m,
                        onToggle = {
                            Mods.setEnabled(ctx, m.file.name, it)
                            mods = Mods.list(ctx)
                        },
                        onUp = {
                            Mods.move(ctx, m.file.name, -1)
                            mods = Mods.list(ctx)
                        },
                        onDown = {
                            Mods.move(ctx, m.file.name, 1)
                            mods = Mods.list(ctx)
                        },
                        onDelete = {
                            if (Prefs.confirmDelete(ctx)) {
                                pendingDelete = m
                            } else {
                                Mods.delete(ctx, m)
                                mods = Mods.list(ctx)
                            }
                        }
                    )
                }
                item {
                    RowCard {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Cyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) { Text("🧰", fontSize = 24.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Built-in mods", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Ready-made mods from CubeLoader", color = Muted, fontSize = 12.sp)
                        }
                        SoonBadge()
                    }
                }
            }
        }
    }
}

@Composable
private fun ModRow(
    mod: ModItem,
    onToggle: (Boolean) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onDelete: () -> Unit
) {
    RowCard {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Purple.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { Text("🧩", fontSize = 24.sp) }
        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                mod.name,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypeBadge("Add-on")
                Text(
                    "${mod.kind}  •  ${mod.size}",
                    color = Muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Switch(
            checked = mod.enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Green
            )
        )
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconAction(emoji = "▲", color = Cyan, onClick = onUp)
            IconAction(emoji = "▼", color = Cyan, onClick = onDown)
            IconAction(emoji = "🗑️", color = Red, onClick = onDelete)
        }
    }
}
