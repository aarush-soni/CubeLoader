package com.cubeloader.app

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** key to label. The key decides what the overlay shows. */
val OVERLAY_WIDGETS = listOf(
    "clock" to "Clock",
    "session" to "Session timer",
    "battery" to "Battery level",
    "temp" to "Battery temperature",
    "ram" to "Free memory"
)

object OverlayPrefs {
    private val defaultWidgets = setOf("clock", "battery", "ram")

    private fun sp(ctx: Context) = ctx.getSharedPreferences("overlay", Context.MODE_PRIVATE)

    fun enabled(ctx: Context): Boolean = sp(ctx).getBoolean("enabled", false)
    fun setEnabled(ctx: Context, v: Boolean) {
        sp(ctx).edit().putBoolean("enabled", v).apply()
    }

    fun widgets(ctx: Context): Set<String> =
        sp(ctx).getStringSet("widgets", defaultWidgets)?.toSet() ?: defaultWidgets

    fun setWidgets(ctx: Context, v: Set<String>) {
        sp(ctx).edit().putStringSet("widgets", v).apply()
    }

    /** 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right */
    fun corner(ctx: Context): Int = sp(ctx).getInt("corner", 1)
    fun setCorner(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("corner", v).apply()
    }

    fun offsetX(ctx: Context): Float = sp(ctx).getFloat("offset_x", 8f)
    fun setOffsetX(ctx: Context, v: Float) {
        sp(ctx).edit().putFloat("offset_x", v).apply()
    }

    fun offsetY(ctx: Context): Float = sp(ctx).getFloat("offset_y", 8f)
    fun setOffsetY(ctx: Context, v: Float) {
        sp(ctx).edit().putFloat("offset_y", v).apply()
    }

    fun scale(ctx: Context): Float = sp(ctx).getFloat("scale", 1f)
    fun setScale(ctx: Context, v: Float) {
        sp(ctx).edit().putFloat("scale", v).apply()
    }

    fun opacity(ctx: Context): Float = sp(ctx).getFloat("opacity", 0.85f)
    fun setOpacity(ctx: Context, v: Float) {
        sp(ctx).edit().putFloat("opacity", v).apply()
    }
}

object Overlay {
    fun hasPermission(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

    fun permissionIntent(ctx: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))

    /** seconds = 0 keeps it on until stopped; otherwise it hides itself after that many seconds. */
    fun start(ctx: Context, seconds: Int = 0) {
        val i = Intent(ctx, OverlayService::class.java)
        if (seconds > 0) i.putExtra(OverlayService.EXTRA_SECONDS, seconds)
        ctx.startForegroundService(i)
    }

    fun stop(ctx: Context) {
        ctx.stopService(Intent(ctx, OverlayService::class.java))
    }
}

/**
 * Draws a small, customizable info box above other apps (such as Minecraft).
 * It never captures touches, so the game keeps working normally underneath.
 */
class OverlayService : Service() {

    companion object {
        const val EXTRA_SECONDS = "seconds"
        private const val CHANNEL = "cubeloader_overlay"
        private const val NOTIF_ID = 4101
        private const val ACTION_STOP = "com.cubeloader.app.STOP_OVERLAY"
    }

    private var windowManager: WindowManager? = null
    private var box: LinearLayout? = null
    private val labels = LinkedHashMap<String, TextView>()
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }
    private val autoStop = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        if (intent?.action == ACTION_STOP || !Overlay.hasPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        show()
        handler.removeCallbacks(autoStop)
        val secs = intent?.getIntExtra(EXTRA_SECONDS, 0) ?: 0
        if (secs > 0) handler.postDelayed(autoStop, secs * 1000L)
        return START_NOT_STICKY
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "In-game overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("CubeLoader overlay is on")
            .setContentText("Tap Stop to hide it")
            .setOngoing(true)
            .addAction(0, "Stop", stopIntent)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun show() {
        removeView()
        val density = resources.displayMetrics.density
        val scale = OverlayPrefs.scale(this)
        val enabled = OverlayPrefs.widgets(this)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val pad = (8 * density * scale).toInt()
        container.setPadding(pad, pad, pad, pad)
        val bg = GradientDrawable()
        bg.setColor(0xCC0A0A18.toInt())
        bg.cornerRadius = 12 * density
        bg.setStroke(maxOf(1, density.toInt()), 0x883DFF5A.toInt())
        container.background = bg
        container.alpha = OverlayPrefs.opacity(this)

        labels.clear()
        for ((key, _) in OVERLAY_WIDGETS) {
            if (key !in enabled) continue
            val tv = TextView(this)
            tv.setTextColor(Color.WHITE)
            tv.textSize = 13f * scale
            tv.typeface = Typeface.MONOSPACE
            container.addView(tv)
            labels[key] = tv
        }
        if (labels.isEmpty()) {
            stopSelf()
            return
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = when (OverlayPrefs.corner(this)) {
            0 -> Gravity.TOP or Gravity.START
            1 -> Gravity.TOP or Gravity.END
            2 -> Gravity.BOTTOM or Gravity.START
            else -> Gravity.BOTTOM or Gravity.END
        }
        lp.x = (OverlayPrefs.offsetX(this) * density).toInt()
        lp.y = (OverlayPrefs.offsetY(this) * density).toInt()

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            wm.addView(container, lp)
        } catch (e: Exception) {
            stopSelf()
            return
        }
        windowManager = wm
        box = container
        startedAt = System.currentTimeMillis()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun refresh() {
        for ((key, tv) in labels) {
            tv.text = when (key) {
                "clock" -> "🕒 " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                "session" -> "⏱ " + elapsedText(System.currentTimeMillis() - startedAt)
                "battery" -> "🔋 " + batteryText()
                "temp" -> "🌡 " + tempText()
                "ram" -> "💾 " + freeRamText()
                else -> ""
            }
        }
    }

    private fun elapsedText(ms: Long): String {
        val total = ms / 1000
        return "%02d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
    }

    private fun batteryIntent(): Intent? =
        registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    private fun batteryText(): String {
        val i = batteryIntent()
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (level < 0 || scale <= 0) return "?"
        return "${level * 100 / scale}%" + (if (charging) " ⚡" else "")
    }

    private fun tempText(): String {
        val t = batteryIntent()?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        return if (t < 0) "?" else "%.1f°C".format(t / 10f)
    }

    private fun freeRamText(): String {
        val am = getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return "${mi.availMem / 1_048_576} MB free"
    }

    private fun removeView() {
        try {
            val b = box
            if (b != null) windowManager?.removeView(b)
        } catch (e: Exception) {
            // already gone
        }
        box = null
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(autoStop)
        removeView()
        super.onDestroy()
    }
}
