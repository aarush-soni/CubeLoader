package com.cubeloader.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** CubeLoader's own storage for worlds, packs and add-ons the user has added. */
object Library {

    fun dir(ctx: Context): File = File(ctx.filesDir, "library").also { it.mkdirs() }

    fun list(ctx: Context): List<File> =
        dir(ctx).listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()

    fun importFrom(ctx: Context, uri: Uri): Boolean {
        return try {
            var name = "file_${System.currentTimeMillis()}"
            ctx.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val n: String? = c.getString(0)
                        if (!n.isNullOrBlank()) name = n
                    }
                }
            name = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")

            val out = File(dir(ctx), name)
            val input = ctx.contentResolver.openInputStream(uri) ?: return false
            input.use { src -> out.outputStream().use { dst -> src.copyTo(dst) } }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun typeOf(f: File): String = when (f.extension.lowercase()) {
        "mcworld" -> "World"
        "mcpack" -> "Pack"
        "mcaddon" -> "Add-on"
        "mctemplate" -> "Template"
        else -> "File"
    }

    fun sizeText(f: File): String {
        val b = f.length()
        return when {
            b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
            b >= 1024 -> "${b / 1024} KB"
            else -> "$b B"
        }
    }
}
