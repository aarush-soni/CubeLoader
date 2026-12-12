package com.cubeloader.app

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 28) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        hideSystemBars()
        setContent {
            CubeTheme {
                CubeLoaderApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun CubeLoaderApp() {
    val ctx = LocalContext.current
    var showSplash by remember { mutableStateOf(Prefs.splashEnabled(ctx)) }

    Crossfade(targetState = showSplash, animationSpec = tween(500), label = "splash") { splash ->
        if (splash) {
            SplashScreen(onDone = { showSplash = false })
        } else {
            MainShell()
        }
    }
}

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val scaleAnim = remember { Animatable(0.6f) }
    val alphaAnim = remember { Animatable(0f) }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    LaunchedEffect(Unit) {
        launch { alphaAnim.animateTo(1f, tween(600)) }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        delay(1900)
        onDone()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(ScreenBrush),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(240.dp)
                        .alpha(glowAlpha * alphaAnim.value)
                        .background(
                            Brush.radialGradient(listOf(Green.copy(alpha = 0.5f), Color.Transparent)),
                            CircleShape
                        )
                )
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "CubeLoader",
                    modifier = Modifier
                        .size(170.dp)
                        .scale(scaleAnim.value)
                        .alpha(alphaAnim.value)
                        .clip(RoundedCornerShape(32.dp))
                )
            }
            Column(Modifier.alpha(alphaAnim.value)) {
                Text("CubeLoader", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text("Loading your blocks...", color = Muted, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun MainShell() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val updater = remember { UpdateController(ctx.applicationContext, scope) }
    var tab by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().background(ScreenBrush)) {
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            SideNav(selected = tab, onSelect = { tab = it })
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Crossfade(targetState = tab, animationSpec = tween(250), label = "tab") { t ->
                    when (t) {
                        0 -> HomeScreen()
                        1 -> LibraryScreen()
                        2 -> GameScreen()
                        else -> SettingsScreen(updater)
                    }
                }
            }
        }
    }
}

private val navItems = listOf(
    "Home" to "🏠",
    "Library" to "📦",
    "Game" to "🎮",
    "Settings" to "⚙️"
)

@Composable
fun SideNav(selected: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(96.dp)
            .background(CardBg.copy(alpha = 0.9f))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(11.dp))
        )
        Spacer(Modifier.height(6.dp))
        navItems.forEachIndexed { i, item ->
            NavItem(label = item.first, emoji = item.second, selected = selected == i) {
                onSelect(i)
            }
        }
    }
}

@Composable
private fun NavItem(label: String, emoji: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) Green.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Green.copy(alpha = 0.7f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Green else Muted,
        animationSpec = tween(250),
        label = "navText"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = tween(250),
        label = "navScale"
    )

    Column(
        modifier = Modifier
            .width(78.dp)
            .scale(scale)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 22.sp)
        Text(
            label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
