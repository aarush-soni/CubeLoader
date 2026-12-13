package com.cubeloader.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

data class LibraryItem(
    val file: File,
    val title: String,
    val type: String,
    val size: String
)

/** CubeLoader's own storage for worlds, packs and add-ons the user has added. */
object Library {

    fun dir(ctx: Context): File = File(ctx.filesDir, "library").also { it.mkdirs() }

    fun count(ctx: Context): Int = dir(ctx).listFiles()?.count { it.isFile } ?: 0

    /** Cheap counts per type (no zip reading), used by the Home screen. */
    fun countsByType(ctx: Context): Map<String, Int> =
        dir(ctx).listFiles()
            ?.filter { it.isFile }
            ?.groupingBy { typeOf(it) }
            ?.eachCount()
            ?: emptyMap()

    fun list(ctx: Context): List<LibraryItem> =
        dir(ctx).listFiles()
            ?.filter { it.isFile }
            ?.map { LibraryItem(it, titleFor(it), typeOf(it), sizeText(it)) }
            ?.sortedBy { it.title.lowercase() }
            ?: emptyList()

    fun importFrom(ctx: Context, uri: Uri): Boolean {
        try {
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
            return true
        } catch (e: Exception) {
            return false
        }
    }

    /** Copies a library file to a place the user picked (Save as...). */
    fun exportTo(ctx: Context, file: File, dest: Uri): Boolean {
        try {
            val output = ctx.contentResolver.openOutputStream(dest) ?: return false
            output.use { o -> file.inputStream().use { it.copyTo(o) } }
            return true
        } catch (e: Exception) {
            return false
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

    private fun readEntry(file: File, entryName: String): String? {
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry(entryName)
                if (entry == null) {
                    null
                } else {
                    zip.getInputStream(entry).bufferedReader().use { it.readText() }
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Nice display name: world name from levelname.txt, pack name from manifest.json. */
    private fun titleFor(file: File): String {
        val fallback = file.nameWithoutExtension
        return when (file.extension.lowercase()) {
            "mcworld" -> {
                val name = readEntry(file, "levelname.txt")?.trim()
                if (!name.isNullOrEmpty()) name else fallback
            }
            "mcpack" -> {
                val json = readEntry(file, "manifest.json")
                val name: String? = try {
                    JSONObject(json ?: "").getJSONObject("header").getString("name")
                } catch (e: Exception) {
                    null
                }
                if (!name.isNullOrBlank() && !name.startsWith("pack.")) name else fallback
            }
            else -> fallback
        }
    }
}
