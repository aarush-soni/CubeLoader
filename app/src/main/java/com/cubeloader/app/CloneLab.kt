package com.cubeloader.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import dalvik.system.DexClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * Step 1 of "clone mode": checks whether the installed Minecraft can be loaded inside CubeLoader.
 * It only READS the original game. Everything it writes goes into CubeLoader's own storage.
 */
object CloneLab {

    fun cloneDir(ctx: Context): File = File(ctx.filesDir, "clone")

    fun clear(ctx: Context): Boolean = cloneDir(ctx).deleteRecursively()

    suspend fun run(ctx: Context): List<String> = withContext(Dispatchers.IO) { doRun(ctx) }

    private fun hasLibs(apkPath: String, abi: String): Boolean {
        return try {
            ZipFile(apkPath).use { zip ->
                zip.entries().asSequence().any { it.name.startsWith("lib/$abi/") }
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun doRun(ctx: Context): List<String> {
        val log = mutableListOf<String>()

        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_META_DATA

        val pi = try {
            ctx.packageManager.getPackageInfo(Minecraft.PACKAGE, flags)
        } catch (e: Exception) {
            null
        }
        if (pi == null) {
            log.add("FAIL: Minecraft is not installed")
            return log
        }
        val ai = pi.applicationInfo
        if (ai == null) {
            log.add("FAIL: no application info")
            return log
        }

        val versionCode = PackageInfoCompat.getLongVersionCode(pi)
        log.add("Minecraft ${pi.versionName} (code $versionCode)")
        log.add("Your original game is only read, never changed.")

        // ---- Components ----
        log.add("--- Components ---")
        pi.activities?.forEach { log.add("activity: ${it.name}") }
        pi.services?.forEach { log.add("service: ${it.name}") }
        pi.receivers?.forEach { log.add("receiver: ${it.name}") }
        pi.providers?.forEach { log.add("provider: ${it.name}") }
        val main = pi.activities?.firstOrNull { it.name.endsWith("MainActivity") }
        val meta = main?.metaData
        if (meta != null) {
            for (k in meta.keySet()) {
                log.add("main meta: $k = ${meta.get(k)}")
            }
        }

        // ---- Game info (read only) ----
        log.add("--- Game info ---")
        log.add("Application class: ${ai.className ?: "default"}")
        val hasLicenceProtection = pi.activities?.any { it.name.startsWith("com.pairip") } == true
        log.add("Google Play licence protection: ${if (hasLicenceProtection) "present" else "not found"}")
        log.add("SDK: min ${ai.minSdkVersion}, target ${ai.targetSdkVersion}")
        log.add("Game's native lib folder readable: ${File(ai.nativeLibraryDir).canRead()}")
        try {
            val gameCtx = ctx.createPackageContext(
                Minecraft.PACKAGE,
                Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY
            )
            val c = gameCtx.classLoader.loadClass("com.mojang.minecraftpe.MainActivity")
            log.add("OK: the game's own class loader works (${c.simpleName})")
        } catch (t: Throwable) {
            log.add("FAIL: game class loader: ${t.javaClass.simpleName}: ${t.message}")
        }

        // ---- Native libraries ----
        log.add("--- Native libraries ---")
        val apks = mutableListOf<String>()
        apks.add(ai.sourceDir)
        val splits = ai.splitSourceDirs
        if (splits != null) {
            for (s in splits) apks.add(s)
        }
        log.add("APKs: " + apks.joinToString { File(it).name })

        var abi: String? = null
        for (candidate in Build.SUPPORTED_ABIS) {
            if (apks.any { hasLibs(it, candidate) }) {
                abi = candidate
                break
            }
        }
        if (abi == null) {
            log.add("FAIL: no native libraries found for this phone's CPU")
            return log
        }
        log.add("Using CPU type: $abi")

        val libDir = File(cloneDir(ctx), "$versionCode/lib/$abi")
        libDir.mkdirs()

        var copied = 0
        var skipped = 0
        var bytes = 0L
        val names = mutableListOf<String>()
        for (path in apks) {
            try {
                ZipFile(path).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val e = entries.nextElement()
                        if (e.isDirectory) continue
                        if (!e.name.startsWith("lib/$abi/") || !e.name.endsWith(".so")) continue
                        val out = File(libDir, e.name.substringAfterLast('/'))
                        names.add(out.name)
                        if (out.exists() && out.length() == e.size) {
                            skipped++
                            continue
                        }
                        zip.getInputStream(e).use { input ->
                            out.outputStream().use { o -> input.copyTo(o) }
                        }
                        copied++
                        bytes += out.length()
                    }
                }
            } catch (ex: Exception) {
                log.add("WARN: could not read ${File(path).name}: ${ex.message}")
            }
        }
        log.add("Libraries: ${names.size} found, $copied copied (${Updater.sizeText(bytes)}), $skipped already there")
        if (names.isNotEmpty()) log.add(names.sorted().joinToString(", "))
        if (names.none { it == "libminecraftpe.so" }) {
            log.add("FAIL: libminecraftpe.so was not found")
        } else {
            log.add("OK: libminecraftpe.so is available")
        }

        // ---- Class loading test ----
        log.add("--- Class loading test ---")
        try {
            val loader = DexClassLoader(
                apks.joinToString(File.pathSeparator),
                ctx.codeCacheDir.absolutePath,
                libDir.absolutePath,
                ctx.classLoader
            )
            val cls = loader.loadClass("com.mojang.minecraftpe.MainActivity")
            log.add("OK: loaded ${cls.name}, extends ${cls.superclass?.name}")
        } catch (t: Throwable) {
            log.add("FAIL: ${t.javaClass.simpleName}: ${t.message}")
        }

        // ---- Storage ----
        log.add("--- Storage ---")
        log.add("Clone game data would live in: ${ctx.getExternalFilesDir(null)?.absolutePath}")
        log.add("Done. Tap Copy all and send this to the developer.")
        return log
    }
}
