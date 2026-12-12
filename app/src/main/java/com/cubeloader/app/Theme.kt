package com.cubeloader.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Green = Color(0xFF3DFF5A)
val Cyan = Color(0xFF22E5FF)
val Purple = Color(0xFFB57BFF)
val Bg = Color(0xFF0A0A18)
val BgTop = Color(0xFF15122E)
val CardBg = Color(0xFF16162B)
val Muted = Color(0xFF9A9AB5)
val Red = Color(0xFFFF6B6B)

val AccentBrush = Brush.horizontalGradient(listOf(Green, Cyan))
val ScreenBrush = Brush.verticalGradient(listOf(BgTop, Bg))
private val DisabledBrush = Brush.horizontalGradient(listOf(Color(0xFF3A3A4A), Color(0xFF3A3A4A)))

@Composable
fun CubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Green,
            onPrimary = Color.Black,
            secondary = Cyan,
            background = Bg,
            onBackground = Color.White,
            surface = CardBg,
            onSurface = Color.White,
            surfaceVariant = CardBg
        )
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
fun CubeCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(Green.copy(alpha = 0.45f), Cyan.copy(alpha = 0.25f)))
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) AccentBrush else DisabledBrush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) Color.Black else Muted,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Green.copy(alpha = 0.22f) else CardBg)
            .border(1.dp, if (selected) Green else Color(0xFF2A2A44), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) Green else Muted, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TypeBadge(type: String) {
    val color = when (type) {
        "World" -> Cyan
        "Template" -> Cyan
        "Pack" -> Green
        "Add-on" -> Purple
        else -> Muted
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(type, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
