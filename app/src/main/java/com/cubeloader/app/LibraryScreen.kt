package com.cubeloader.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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

private val filterNames = listOf("All", "Worlds", "Packs", "Add-ons")

private fun inFilter(item: LibraryItem, filter: String): Boolean = when (filter) {
    "Worlds" -> item.type == "World" || item.type == "Template"
    "Packs" -> item.type == "Pack"
    "Add-ons" -> item.type == "Add-on"
    else -> true
}

private fun typeEmoji(type: String): String = when (type) {
    "World", "Template" -> "🌍"
    "Pack" -> "🎨"
    "Add-on" -> "🧩"
    else -> "📄"
}

private fun typeColor(type: String): Color = when (type) {
    "World", "Template" -> Cyan
    "Pack" -> Green
    "Add-on" -> Purple
    else -> Muted
}

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

@Composable
fun LibraryScreen(initialFilter: String = "All") {
    val ctx = LocalContext.current
    var library by remember { mutableStateOf(Library.list(ctx)) }
    var filter by remember { mutableStateOf(initialFilter) }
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

    val visible = library.filter { inFilter(it, filter) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---- Header: title, horizontal filters, add button ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Library", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("${library.size} item(s)", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.width(16.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterNames.forEach { f ->
                    val n = library.count { inFilter(it, f) }
                    Chip("$f  $n", filter == f) { filter = f }
                }
            }
            Spacer(Modifier.width(12.dp))
            GradientButton(text = "+  Add files", modifier = Modifier.width(150.dp)) {
                picker.launch(arrayOf("*/*"))
            }
        }

        // ---- Listings, one wide row per item ----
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.file.name }) { item ->
                    LibraryRow(
                        item = item,
                        onImport = {
                            if (!Minecraft.importFile(ctx, item.file)) {
                                toast(ctx, "Could not open in Minecraft")
                            }
                        },
                        onSave = {
                            pendingSave = item
                            saver.launch(item.file.name)
                        },
                        onDelete = {
                            if (Prefs.confirmDelete(ctx)) {
                                pendingDelete = item
                            } else {
                                item.file.delete()
                                library = Library.list(ctx)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(
    item: LibraryItem,
    onImport: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    val color = typeColor(item.type)
    RowCard {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(typeEmoji(item.type), fontSize = 24.sp)
        }
        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                item.title,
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
                TypeBadge(item.type)
                Text(
                    "${item.size}  •  ${item.file.name}",
                    color = Muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionButton(text = "Import", emoji = "📥", color = Green, filled = true, onClick = onImport)
            ActionButton(text = "Save", emoji = "💾", color = Cyan, filled = false, onClick = onSave)
            IconAction(emoji = "🗑️", color = Red, onClick = onDelete)
        }
    }
}
