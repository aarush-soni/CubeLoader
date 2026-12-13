package com.cubeloader.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun stamp(): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

/**
 * Full-screen "Starting Minecraft" page. Every log line is a real check:
 * is the game installed, which version, how many library items. Then it hands over to Minecraft.
 * The short pauses between steps are only so the lines can be read.
 */
@Composable
fun LaunchScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val log = remember { mutableStateListOf<String>() }
    var progress by remember { mutableFloatStateOf(0f) }
    var title by remember { mutableStateOf("Starting Minecraft") }
    var status by remember { mutableStateOf("Getting ready") }
    var failed by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(progress, tween(400), label = "launchProgress")
    val listState = rememberLazyListState()

    BackHandler(enabled = true) { if (failed) onClose() }

    LaunchedEffect(Unit) {
        suspend fun step(p: Float, line: String, label: String) {
            log.add("[${stamp()}] $line")
            progress = p
            status = label
            delay(450)
        }

        step(0.10f, "Checking Minecraft installation", "Checking your game")
        val info = Minecraft.info(ctx)
        if (info == null) {
            log.add("[${stamp()}] Minecraft is not installed on this phone")
            title = "Could not start Minecraft"
            status = "Install Minecraft (Bedrock) and try again"
            failed = true
            return@LaunchedEffect
        }
        step(0.35f, "Found Minecraft ${info.versionName}", "Game found")
        step(0.55f, "Reading library: ${Library.count(ctx)} item(s)", "Checking your library")
        step(0.75f, "Library ready", "Library ready")
        if (OverlayPrefs.enabled(ctx)) {
            if (Overlay.hasPermission(ctx)) {
                Overlay.start(ctx)
                step(0.82f, "Overlay started", "Overlay ready")
            } else {
                step(0.82f, "Overlay skipped: permission not allowed", "Overlay skipped")
            }
        }
        step(0.90f, "Handing over to Minecraft", "Game ready")

        if (Minecraft.launch(ctx)) {
            log.add("[${stamp()}] Entering Minecraft")
            progress = 1f
            status = "Entering Minecraft"
            delay(1500)
            onClose()
        } else {
            Overlay.stop(ctx)
            log.add("[${stamp()}] Android refused to open Minecraft")
            title = "Could not start Minecraft"
            status = "Try opening it once from your app drawer"
            failed = true
        }
    }

    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) listState.animateScrollToItem(log.size - 1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Snowfield(Modifier.fillMaxSize(), count = 70)

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        title,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (failed) Red else Color.White
                    )
                    Text("Checking your game and library", color = Muted, fontSize = 14.sp)
                }
            }

            Text(
                status,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (failed) Red else Green
            )
            ProgressBar(shown)

            Text("Launch log", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0D1412))
                    .border(BorderStroke(1.dp, Green.copy(alpha = 0.35f)), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(log) { line ->
                        Text(
                            line,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = if (line.contains("not installed") || line.contains("refused")) Red else Color(0xFFD7E6DF)
                        )
                    }
                }
            }

            if (failed) {
                GradientButton(text = "BACK", modifier = Modifier.fillMaxWidth()) { onClose() }
            }
        }
    }
}
