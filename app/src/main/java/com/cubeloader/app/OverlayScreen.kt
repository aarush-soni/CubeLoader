package com.cubeloader.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val switchColors
    @Composable get() = SwitchDefaults.colors(
        checkedThumbColor = Color.Black,
        checkedTrackColor = Green
    )

private fun sampleFor(key: String): String = when (key) {
    "clock" -> "🕒 21:45"
    "session" -> "⏱ 00:12:34"
    "battery" -> "🔋 56%"
    "temp" -> "🌡 34.5°C"
    "ram" -> "💾 2431 MB free"
    else -> ""
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onDone: () -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, modifier = Modifier.weight(1f), fontSize = 13.sp)
            Text(valueText, color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            onValueChangeFinished = onDone,
            colors = SliderDefaults.colors(
                thumbColor = Green,
                activeTrackColor = Green,
                inactiveTrackColor = Outline
            )
        )
    }
}

private fun openPermissionSettings(ctx: Context) {
    try {
        ctx.startActivity(Overlay.permissionIntent(ctx))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Open Settings > Apps > CubeLoader > Display over other apps", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun OverlayEditor() {
    val ctx = LocalContext.current
    var master by remember { mutableStateOf(OverlayPrefs.enabled(ctx)) }
    var widgets by remember { mutableStateOf(OverlayPrefs.widgets(ctx)) }
    var corner by remember { mutableIntStateOf(OverlayPrefs.corner(ctx)) }
    var offX by remember { mutableFloatStateOf(OverlayPrefs.offsetX(ctx)) }
    var offY by remember { mutableFloatStateOf(OverlayPrefs.offsetY(ctx)) }
    var sizeScale by remember { mutableFloatStateOf(OverlayPrefs.scale(ctx)) }
    var opacity by remember { mutableFloatStateOf(OverlayPrefs.opacity(ctx)) }
    var granted by remember { mutableStateOf(Overlay.hasPermission(ctx)) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------- Left: what to show and where ----------------
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CubeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Show overlay in game", fontWeight = FontWeight.Bold)
                        Text("Starts when you launch from CubeLoader", color = Muted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = master,
                        onCheckedChange = {
                            master = it
                            OverlayPrefs.setEnabled(ctx, it)
                        },
                        colors = switchColors
                    )
                }
            }

            CubeCard {
                Text("Widgets", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OVERLAY_WIDGETS.forEach { (key, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, modifier = Modifier.weight(1f))
                        Switch(
                            checked = key in widgets,
                            onCheckedChange = { on ->
                                val next = widgets.toMutableSet()
                                if (on) next.add(key) else next.remove(key)
                                widgets = next
                                OverlayPrefs.setWidgets(ctx, next)
                            },
                            colors = switchColors
                        )
                    }
                }
            }

            CubeCard {
                Text("Position and look", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Top left", corner == 0) {
                        corner = 0
                        OverlayPrefs.setCorner(ctx, 0)
                    }
                    Chip("Top right", corner == 1) {
                        corner = 1
                        OverlayPrefs.setCorner(ctx, 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Bottom left", corner == 2) {
                        corner = 2
                        OverlayPrefs.setCorner(ctx, 2)
                    }
                    Chip("Bottom right", corner == 3) {
                        corner = 3
                        OverlayPrefs.setCorner(ctx, 3)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LabeledSlider(
                    "Distance from side", "${offX.toInt()} dp", offX, 0f..200f,
                    onChange = { offX = it },
                    onDone = { OverlayPrefs.setOffsetX(ctx, offX) }
                )
                LabeledSlider(
                    "Distance from top/bottom", "${offY.toInt()} dp", offY, 0f..200f,
                    onChange = { offY = it },
                    onDone = { OverlayPrefs.setOffsetY(ctx, offY) }
                )
                LabeledSlider(
                    "Size", "${(sizeScale * 100).toInt()}%", sizeScale, 0.7f..1.6f,
                    onChange = { sizeScale = it },
                    onDone = { OverlayPrefs.setScale(ctx, sizeScale) }
                )
                LabeledSlider(
                    "Opacity", "${(opacity * 100).toInt()}%", opacity, 0.3f..1f,
                    onChange = { opacity = it },
                    onDone = { OverlayPrefs.setOpacity(ctx, opacity) }
                )
            }
        }

        // ---------------- Right: preview, permission, test ----------------
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val aligned = when (corner) {
                0 -> Alignment.TopStart
                1 -> Alignment.TopEnd
                2 -> Alignment.BottomStart
                else -> Alignment.BottomEnd
            }
            val previewShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(previewShape)
                    .background(Color(0xFF0D1412))
                    .border(1.dp, Outline, previewShape)
            ) {
                Text(
                    "Minecraft screen",
                    color = Muted.copy(alpha = 0.35f),
                    modifier = Modifier.align(Alignment.Center)
                )
                val shown = OVERLAY_WIDGETS.filter { it.first in widgets }
                if (shown.isNotEmpty()) {
                    val boxShape = RoundedCornerShape(8.dp)
                    Column(
                        modifier = Modifier
                            .align(aligned)
                            .padding(horizontal = (offX * 0.4f).dp, vertical = (offY * 0.4f).dp)
                            .alpha(opacity)
                            .clip(boxShape)
                            .background(Color(0xCC0A0A18))
                            .border(1.dp, Green.copy(alpha = 0.5f), boxShape)
                            .padding((5f * sizeScale).dp)
                    ) {
                        shown.forEach { (key, _) ->
                            Text(
                                sampleFor(key),
                                color = Color.White,
                                fontSize = (11f * sizeScale).sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
            Text(
                "Preview. The real overlay uses your phone's live values.",
                color = Muted,
                fontSize = 11.sp
            )

            CubeCard {
                if (granted) {
                    Text("✓  Permission granted", color = Green, fontWeight = FontWeight.Bold)
                    Text(
                        "The overlay does not block touches, so the game keeps working underneath. " +
                            "It hides itself when you come back to CubeLoader.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                } else {
                    Text("Permission needed", color = Red, fontWeight = FontWeight.Bold)
                    Text(
                        "Allow \"Display over other apps\" for CubeLoader so the overlay can show above Minecraft.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton("Open settings", Cyan) { openPermissionSettings(ctx) }
                        PillButton("I allowed it", Green) { granted = Overlay.hasPermission(ctx) }
                    }
                }
            }

            GradientButton(text = "SHOW ON SCREEN FOR 8 SECONDS", modifier = Modifier.fillMaxWidth()) {
                if (Overlay.hasPermission(ctx)) {
                    granted = true
                    Overlay.start(ctx, 8)
                } else {
                    granted = false
                    openPermissionSettings(ctx)
                }
            }
        }
    }
}
