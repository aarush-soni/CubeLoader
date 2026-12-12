package com.cubeloader.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.util.zip.ZipFile

/** Talks to the user's own installed Minecraft (Bedrock). CubeLoader never bundles the game. */
object Minecraft {
    const val PACKAGE = "com.mojang.minecraftpe"

    fun info(ctx: Context): PackageInfo? = try {
        ctx.packageManager.getPackageInfo(PACKAGE, 0)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun launch(ctx: Context): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(PACKAGE) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Hands a .mcworld / .mcpack / .mcaddon / .mctemplate file to Minecraft, which imports it itself. */
    fun importFile(ctx: Context, file: File): Boolean {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)

        val direct = Intent(Intent.ACTION_VIEW).apply {
            data = uri
            setPackage(PACKAGE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            ctx.startActivity(direct)
            true
        } catch (e: ActivityNotFoundException) {
            // Fallback: let the user pick an app (choose Minecraft)
            try {
                val view = Intent(Intent.ACTION_VIEW).apply {
                    data = uri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(view, "Open with Minecraft")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(chooser)
                true
            } catch (e2: Exception) {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Facts about the device and the installed game. Used by the Game info screen. */
    fun report(ctx: Context): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        rows.add("Device" to "${Build.MANUFACTURER} ${Build.MODEL}")
        rows.add("Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        rows.add("CPU ABIs" to Build.SUPPORTED_ABIS.joinToString(", "))

        val pi = info(ctx)
        if (pi == null) {
            rows.add("Minecraft" to "Not installed")
            return rows
        }

        rows.add("Minecraft version" to (pi.versionName ?: "unknown"))
        rows.add("Version code" to PackageInfoCompat.getLongVersionCode(pi).toString())

        if (Build.VERSION.SDK_INT >= 30) {
            try {
                val source = ctx.packageManager.getInstallSourceInfo(PACKAGE).installingPackageName
                rows.add("Installed from" to (source ?: "unknown"))
            } catch (e: Exception) {
                // ignore
            }
        }

        val ai = pi.applicationInfo
        if (ai != null) {
            rows.add("Target SDK" to ai.targetSdkVersion.toString())

            val apks = mutableListOf<String>()
            apks.add(ai.sourceDir)
            val splits = ai.splitSourceDirs
            if (splits != null) {
                for (s in splits) apks.add(s)
            }
            rows.add("APK files" to apks.joinToString("\n") { File(it).name })

            val found = mutableListOf<String>()
            var readable = true
            for (path in apks) {
                try {
                    ZipFile(path).use { zip ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            val n = entries.nextElement().name
                            if (n.startsWith("lib/") && n.endsWith("/libminecraftpe.so")) {
                                val abi = n.substringAfter("lib/").substringBefore("/")
                                found.add("$abi in ${File(path).name}")
                            }
                        }
                    }
                } catch (e: Exception) {
                    readable = false
                }
            }
            rows.add("APKs readable" to (if (readable) "Yes" else "No"))
            rows.add(
                "libminecraftpe.so" to
                    (if (found.isEmpty()) "Not found in APKs" else found.joinToString("\n"))
            )
        }
        return rows
    }
}
