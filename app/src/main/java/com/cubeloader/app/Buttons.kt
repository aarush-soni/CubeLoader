package com.cubeloader.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Compact button with an icon. filled = bright gradient (main action), otherwise outlined. */
@Composable
fun ActionButton(
    text: String,
    emoji: String,
    color: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val look = if (filled) {
        Modifier.background(AccentBrush)
    } else {
        Modifier
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.55f), shape)
    }
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .then(look)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(emoji, fontSize = 14.sp)
        Text(
            text,
            color = if (filled) Color.Black else color,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

/** Square icon-only button (used for delete). */
@Composable
fun IconAction(emoji: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 16.sp)
    }
}

/** A wide, flat card laid out horizontally. Used for library listings. */
@Composable
fun RowCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg.copy(alpha = 0.92f))
            .border(1.dp, Outline, shape)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Small purple badge for features that are not built yet. */
@Composable
fun SoonBadge(text: String = "Coming soon") {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Purple.copy(alpha = 0.18f))
            .border(1.dp, Purple.copy(alpha = 0.5f), shape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, color = Purple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
