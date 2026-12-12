package com.cubeloader.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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

private val Green = Color(0xFF3DFF5A)
private val Bg = Color(0xFF0A0A18)
private val CardBg = Color(0xFF16162B)
private val Red = Color(0xFFFF6B6B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CubeLoaderApp() }
    }
}

@Composable
fun CubeLoaderApp() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Green,
            onPrimary = Color.Black,
            background = Bg,
            onBackground = Color.White,
            surface = CardBg,
            onSurface = Color.White
        )
    ) {
        var tab by remember { mutableIntStateOf(0) }
        val labels = listOf("Home", "Library", "About")
        val emojis = listOf("🏠", "📦", "ℹ️")

        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = CardBg) {
                    labels.forEachIndexed { i, label ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Text(emojis[i]) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen()
                    1 -> LibraryScreen()
                    else -> AboutScreen()
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val info = remember { Minecraft.info(ctx) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "CubeLoader logo",
            modifier = Modifier.size(220.dp).clip(RoundedCornerShape(36.dp))
        )
        Spacer(Modifier.height(24.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                if (info != null) {
                    Text("Minecraft detected", fontWeight = FontWeight.Bold, color = Green)
                    Text("Version ${info.versionName}")
                } else {
                    Text("Minecraft not found", fontWeight = FontWeight.Bold, color = Red)
                    Text("Install Minecraft (Bedrock) on this phone first.")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (!Minecraft.launch(ctx)) {
                    Toast.makeText(ctx, "Could not launch Minecraft", Toast.LENGTH_SHORT).show()
                }
            },
            enabled = info != null,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("LAUNCH MINECRAFT", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LibraryScreen() {
    val ctx = LocalContext.current
    var files by remember { mutableStateOf(Library.list(ctx)) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        var added = 0
        uris.forEach { if (Library.importFrom(ctx, it)) added++ }
        files = Library.list(ctx)
        Toast.makeText(ctx, "Added $added file(s)", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Library", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Worlds, resource packs, behaviour packs and add-ons", color = Color.Gray)
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Add files")
        }
        Spacer(Modifier.height(12.dp))

        if (files.isEmpty()) {
            Text(
                "Nothing here yet. Add a .mcworld, .mcpack, .mcaddon or .mctemplate file.",
                color = Color.Gray
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(files, key = { it.name }) { f ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(f.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${Library.typeOf(f)} • ${Library.sizeText(f)}",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                        Row {
                            TextButton(onClick = {
                                if (!Minecraft.importFile(ctx, f)) {
                                    Toast.makeText(ctx, "Could not open in Minecraft", Toast.LENGTH_SHORT).show()
                                }
                            }) { Text("Send to Minecraft") }
                            TextButton(onClick = {
                                f.delete()
                                files = Library.list(ctx)
                            }) { Text("Delete", color = Red) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("CubeLoader", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Green)
        Text("Version 0.1.0", color = Color.Gray)
        Text(
            "CubeLoader launches the Minecraft you already have installed and helps you manage " +
                "worlds, resource packs, behaviour packs and add-ons."
        )
        Text("Coming next", fontWeight = FontWeight.Bold)
        Text("• Export worlds\n• Backups\n• Version switcher\n• Mod loading\n• More settings")
        Text(
            "CubeLoader does not contain or download Minecraft. You need your own copy of the game.",
            color = Color.Gray
        )
        Text(
            "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.",
            color = Color.Gray,
            fontSize = 12.sp
        )
    }
}
