package com.cubeloader.app

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    Spacer(Modifier.height(10.dp))
}

/** One of the three side-by-side tiles inside the Content card. */
@Composable
private fun ContentTile(
    emoji: String,
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 20.sp)
        Text(count.toString(), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun HomeScreen(onLaunch: () -> Unit, onOpenLibrary: (String) -> Unit) {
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
                CardHeader("Mods") { SoonBadge() }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🧩", fontSize = 32.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Mod loading is on the way", color = Muted, fontSize = 13.sp)
                }
            }

            CubeCard(Modifier.weight(1.5f).fillMaxHeight()) {
                CardHeader("Content") {
                    Text(
                        "View all ›",
                        color = Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onOpenLibrary("All") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ContentTile("🌍", "Worlds", worlds, Cyan, Modifier.weight(1f)) {
                        onOpenLibrary("Worlds")
                    }
                    ContentTile("🎨", "Packs", packs, Green, Modifier.weight(1f)) {
                        onOpenLibrary("Packs")
                    }
                    ContentTile("🧩", "Add-ons", addons, Purple, Modifier.weight(1f)) {
                        onOpenLibrary("Add-ons")
                    }
                }
            }

            CubeCard(Modifier.weight(1f).fillMaxHeight()) {
                CardHeader("Resource hub") { SoonBadge() }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🌐", fontSize = 32.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Add-ons and resources will appear here", color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}
