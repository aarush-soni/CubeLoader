package com.cubeloader.app

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val notes: String,
    val url: String,
    val sizeBytes: Long,
    val fileName: String
)

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    object UpToDate : UpdateState()
    data class Available(val info: UpdateInfo) : UpdateState()
    data class Downloading(val done: Long, val total: Long) : UpdateState()
    data class Downloaded(val fileName: String) : UpdateState()
    data class Failed(val message: String) : UpdateState()
}

data class DownloadProgress(val status: Int, val done: Long, val total: Long)

object Updater {
    private const val REPO = "aarush-soni/CubeLoader"

    fun currentVersion(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"
    } catch (e: Exception) {
        "0"
    }

    private fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").split(".").map { p ->
            p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }

    fun isNewer(remote: String, local: String): Boolean {
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    fun sizeText(bytes: Long): String = when {
        bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }

    /** Looks at the latest GitHub release and compares it with the installed version. */
    suspend fun check(ctx: Context): UpdateState = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = URL("https://api.github.com/repos/$REPO/releases/latest")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "CubeLoader")

            val code = conn.responseCode
            if (code == 404) return@withContext UpdateState.Failed("No releases found yet")
            if (code != 200) return@withContext UpdateState.Failed("GitHub returned error $code")

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val remote = json.getString("tag_name").removePrefix("v")

            if (!isNewer(remote, currentVersion(ctx))) {
                return@withContext UpdateState.UpToDate
            }

            val assets = json.getJSONArray("assets")
            var url: String? = null
            var size = 0L
            var name = "CubeLoader-$remote.apk"
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val n = a.getString("name")
                if (n.endsWith(".apk")) {
                    url = a.getString("browser_download_url")
                    size = a.optLong("size", 0L)
                    name = n
                    break
                }
            }
            if (url == null) {
                return@withContext UpdateState.Failed("Version $remote has no APK attached")
            }
            UpdateState.Available(UpdateInfo(remote, json.optString("body", ""), url, size, name))
        } catch (e: Exception) {
            UpdateState.Failed("Could not check: ${e.message ?: "no internet?"}")
        } finally {
            conn?.disconnect()
        }
    }

    /** Uses Android's download manager. The APK lands in the Downloads folder. */
    fun startDownload(ctx: Context, info: UpdateInfo): Long {
        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(info.url))
            .setTitle("CubeLoader ${info.version}")
            .setDescription("Downloading update")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, info.fileName)
        return dm.enqueue(request)
    }

    fun downloadProgress(ctx: Context, id: Long): DownloadProgress? {
        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = dm.query(DownloadManager.Query().setFilterById(id)) ?: return null
        return cursor.use { c ->
            if (c.moveToFirst()) {
                val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                DownloadProgress(status, done, total)
            } else {
                null
            }
        }
    }
}

/** Holds the update state so it survives switching tabs. */
class UpdateController(
    private val ctx: Context,
    private val scope: CoroutineScope
) {
    var state: UpdateState by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    fun check() {
        val s = state
        if (s is UpdateState.Checking || s is UpdateState.Downloading) return
        scope.launch {
            state = UpdateState.Checking
            state = Updater.check(ctx)
        }
    }

    fun dismiss() {
        state = UpdateState.Idle
    }

    fun download(info: UpdateInfo) {
        scope.launch {
            val id = try {
                Updater.startDownload(ctx, info)
            } catch (e: Exception) {
                state = UpdateState.Failed("Could not start the download")
                return@launch
            }
            state = UpdateState.Downloading(0L, info.sizeBytes)
            while (true) {
                val p = Updater.downloadProgress(ctx, id)
                if (p == null) {
                    state = UpdateState.Failed("The download was cancelled")
                    break
                }
                if (p.status == DownloadManager.STATUS_SUCCESSFUL) {
                    state = UpdateState.Downloaded(info.fileName)
                    break
                }
                if (p.status == DownloadManager.STATUS_FAILED) {
                    state = UpdateState.Failed("The download failed")
                    break
                }
                val total = if (p.total > 0) p.total else info.sizeBytes
                state = UpdateState.Downloading(p.done, total)
                delay(400)
            }
        }
    }
}
