package com.cubeloader.app

import android.content.Context

/** Small settings store. */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("cubeloader", Context.MODE_PRIVATE)

    fun splashEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("splash", true)

    fun setSplashEnabled(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("splash", value).apply()
    }

    fun confirmDelete(ctx: Context): Boolean = sp(ctx).getBoolean("confirm_delete", true)

    fun setConfirmDelete(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("confirm_delete", value).apply()
    }
}
