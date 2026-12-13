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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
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

    override fun onStart() {
        super.onStart()
        // Back in CubeLoader means the game is closed or left, so hide the in-game overlay.
        Overlay.stop(this)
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
        Snowfield(Modifier.fillMaxSize())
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
    var launching by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf("All") }

    Box(Modifier.fillMaxSize().background(ScreenBrush)) {
        Snowfield(Modifier.fillMaxSize())

        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            TopBar(
                selected = tab,
                onSelect = {
                    tab = it
                    if (it == 1) libraryFilter = "All"
                }
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(targetState = tab, animationSpec = tween(250), label = "tab") { t ->
                    when (t) {
                        0 -> HomeScreen(
                            onLaunch = { launching = true },
                            onOpenLibrary = { f ->
                                libraryFilter = f
                                tab = 1
                            }
                        )
                        1 -> LibraryScreen(initialFilter = libraryFilter)
                        2 -> ModsScreen()
                        3 -> GameScreen()
                        else -> SettingsScreen(updater)
                    }
                }
            }
        }

        if (launching) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
                LaunchScreen(onClose = { launching = false })
            }
        }
    }
}

private val tabs = listOf(
    "Launch" to "🚀",
    "Library" to "📦",
    "Mods" to "🧩",
    "Game" to "🎮",
    "Settings" to "⚙️"
)

@Composable
fun TopBar(selected: Int, onSelect: (Int) -> Unit) {
    val ctx = LocalContext.current
    val version = remember { Updater.currentVersion(ctx) }
    val installed = remember { Minecraft.info(ctx) != null }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(CardBg.copy(alpha = 0.92f))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "CubeLoader",
                style = TextStyle(brush = AccentBrush, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            )
            Spacer(Modifier.width(18.dp))

            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { i, t ->
                    TopTab(label = t.first, emoji = t.second, selected = selected == i) {
                        onSelect(i)
                    }
                }
            }

            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (installed) Green else Red)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (installed) "Minecraft found" else "Minecraft missing",
                color = Muted,
                fontSize = 12.sp
            )
            Spacer(Modifier.width(12.dp))
            Chip("v$version", false) {}
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Outline))
    }
}

@Composable
private fun TopTab(label: String, emoji: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) Green.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(250),
        label = "tabBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Green else Muted,
        animationSpec = tween(250),
        label = "tabFg"
    )
    val barWidth by animateDpAsState(
        targetValue = if (selected) 24.dp else 0.dp,
        animationSpec = tween(250),
        label = "tabBar"
    )

    Column(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(emoji, fontSize = 16.sp)
            Text(
                label,
                color = fg,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .width(barWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(AccentBrush)
        )
    }
}
