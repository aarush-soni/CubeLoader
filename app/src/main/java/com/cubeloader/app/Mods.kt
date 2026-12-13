package com.cubeloader.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

data class ModItem(
    val file: File,
    val name: String,
    val kind: String,
    val size: String,
    val enabled: Boolean
)

/** Stores imported mods in CubeLoader's private folder with a load order and on/off switches. */
object Mods {

    fun dir(ctx: Context): File = File(ctx.filesDir, "mods").also { it.mkdirs() }

    private fun sp(ctx: Context) = ctx.getSharedPreferences("mods", Context.MODE_PRIVATE)

    private fun savedOrder(ctx: Context): List<String> =
        (sp(ctx).getString("order", "") ?: "").split("\n").filter { it.isNotBlank() }

    private fun saveOrder(ctx: Context, names: List<String>) {
        sp(ctx).edit().putString("order", names.joinToString("\n")).apply()
    }

    // Disabled names are stored (not enabled ones) so newly imported mods start switched on.
    private fun disabledNames(ctx: Context): Set<String> =
        sp(ctx).getStringSet("disabled", emptySet())?.toSet() ?: emptySet()

    fun list(ctx: Context): List<ModItem> {
        val files = dir(ctx).listFiles()?.filter { it.isFile } ?: emptyList()
        val byName = files.associateBy { it.name }
        val saved = savedOrder(ctx)
        val ordered = saved.mapNotNull { byName[it] } +
            files.filter { it.name !in saved }.sortedBy { it.name.lowercase() }
        val disabled = disabledNames(ctx)
        return ordered.map {
            ModItem(it, it.nameWithoutExtension, kindOf(it), sizeText(it), it.name !in disabled)
        }
    }

    fun kindOf(f: File): String = when (f.extension.lowercase()) {
        "so" -> "Native mod"
        else -> "Mod file"
    }

    fun sizeText(f: File): String {
        val b = f.length()
        return when {
            b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
            b >= 1024 -> "${b / 1024} KB"
            else -> "$b B"
        }
    }

    fun importFrom(ctx: Context, uri: Uri): Boolean {
        return try {
            var name = "mod_${System.currentTimeMillis()}"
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
            val input = ctx.contentResolver.openInputStream(uri)
            if (input == null) {
                false
            } else {
                input.use { src -> out.outputStream().use { dst -> src.copyTo(dst) } }
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun setEnabled(ctx: Context, fileName: String, on: Boolean) {
        val disabled = disabledNames(ctx).toMutableSet()
        if (on) disabled.remove(fileName) else disabled.add(fileName)
        sp(ctx).edit().putStringSet("disabled", disabled).apply()
    }

    /** Moves a mod up (delta = -1) or down (delta = +1) in the load order. */
    fun move(ctx: Context, fileName: String, delta: Int) {
        val names = list(ctx).map { it.file.name }.toMutableList()
        val i = names.indexOf(fileName)
        val j = i + delta
        if (i < 0 || j < 0 || j >= names.size) return
        val tmp = names[i]
        names[i] = names[j]
        names[j] = tmp
        saveOrder(ctx, names)
    }

    fun delete(ctx: Context, item: ModItem) {
        item.file.delete()
        saveOrder(ctx, savedOrder(ctx).filter { it != item.file.name })
        val disabled = disabledNames(ctx).toMutableSet()
        disabled.remove(item.file.name)
        sp(ctx).edit().putStringSet("disabled", disabled).apply()
    }
}
