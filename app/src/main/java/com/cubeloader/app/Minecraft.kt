package com.cubeloader.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import java.io.File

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
}
