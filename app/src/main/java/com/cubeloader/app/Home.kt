package com.cubeloader.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val tips = listOf(
    "Add .mcworld, .mcpack and .mcaddon files in Library, then tap Import.",
    "Tap Save on any library item to export a copy to your phone.",
    "Run the Clone check in the Game tab to help build clone mode.",
    "You can turn off the opening animation in Settings."
)

private fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Could not open the browser", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Outline))
}

@Composable
private fun CardHeader(title: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        trailing()
    }
    Spacer(Modifier.height(8.dp))
    Divider()
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ItemRow(emoji: String, title: String, trailing: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Green.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 17.sp) }
        Spacer(Modifier.width(10.dp))
        Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        if (trailing.isNotEmpty()) {
            Text(trailing, color = Green, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
        }
        Text("›", color = Muted, fontSize = 18.sp)
    }
}

@Composable
fun HomeScreen(onLaunch: () -> Unit, onOpenLibrary: () -> Unit) {
    val ctx = LocalContext.current
    val info = remember { Minecraft.info(ctx) }
    val counts = remember { Library.countsByType(ctx) }
    val worlds = (counts["World"] ?: 0) + (counts["Template"] ?: 0)
    val packs = counts["Pack"] ?: 0
    val addons = counts["Add-on"] ?: 0

    var tipIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            tipIndex = (tipIndex + 1) % tips.size
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---- Hero card ----
        CubeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Minecraft",
                        style = TextStyle(brush = AccentBrush, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    )
                    Text("Bedrock Edition", fontSize = 15.sp)
                }
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Current instance", color = Muted, fontSize = 12.sp)
                    Text(
                        if (info != null) "Minecraft ${info.versionName}" else "Not installed",
                        fontWeight = FontWeight.Bold,
                        color = if (info != null) Color.White else Red
                    )
                }
                Spacer(Modifier.width(18.dp))
                GradientButton(
                    text = "🚀  Launch",
                    modifier = Modifier.width(150.dp),
                    enabled = info != null
                ) { onLaunch() }
            }
            Spacer(Modifier.height(10.dp))
            Divider()
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💡", fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Crossfade(targetState = tipIndex, label = "tip") { i ->
                    Text(tips[i], color = Muted, fontSize = 13.sp)
                }
            }
        }

        // ---- Three cards ----
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CubeCard(Modifier.weight(1f).fillMaxHeight()) {
                CardHeader("Mods") { PillButton("Soon", Purple) {} }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🧩", fontSize = 34.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Mod loading is coming soon", color = Muted, fontSize = 13.sp)
                }
            }

            CubeCard(Modifier.weight(1f).fillMaxHeight()) {
                CardHeader("Content") {
                    Text(
                        "View all ›",
                        color = Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable(onClick = onOpenLibrary)
                    )
                }
                ItemRow("🌍", "Worlds", worlds.toString(), onOpenLibrary)
                ItemRow("🎨", "Packs", packs.toString(), onOpenLibrary)
                ItemRow("🧩", "Add-ons", addons.toString(), onOpenLibrary)
            }

            CubeCard(Modifier.weight(1f).fillMaxHeight()) {
                CardHeader("Resource hub") {}
                ItemRow("🔥", "CurseForge", "") {
                    openUrl(ctx, "https://www.curseforge.com/minecraft-bedrock")
                }
                ItemRow("📥", "CubeLoader releases", "") {
                    openUrl(ctx, "https://github.com/aarush-soni/CubeLoader/releases")
                }
            }
        }
    }
}
