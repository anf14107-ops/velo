package com.velolite.player.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.velolite.player.model.CustomThemeItem
import java.io.File
import java.io.FileOutputStream

class ThemeManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("velolite_themes", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val themeDir = File(context.filesDir, "saved_themes").apply { mkdirs() }

    fun getSavedThemes(): List<CustomThemeItem> {
        val json = prefs.getString("themes_list", null) ?: return emptyList()
        val type = object : TypeToken<List<CustomThemeItem>>() {}.type
        return runCatching { gson.fromJson<List<CustomThemeItem>>(json, type) }.getOrDefault(emptyList())
    }

    fun saveThemes(themes: List<CustomThemeItem>) {
        prefs.edit().putString("themes_list", gson.toJson(themes)).apply()
    }

    fun saveCroppedBitmap(bitmap: Bitmap, cropRect: Rect, themeName: String): File {
        val safeLeft = cropRect.left.coerceIn(0, bitmap.width - 1)
        val safeTop = cropRect.top.coerceIn(0, bitmap.height - 1)
        val safeWidth = cropRect.width().coerceIn(1, bitmap.width - safeLeft)
        val safeHeight = cropRect.height().coerceIn(1, bitmap.height - safeTop)

        val cropped = Bitmap.createBitmap(bitmap, safeLeft, safeTop, safeWidth, safeHeight)
        val outFile = File(themeDir, "${System.currentTimeMillis()}_$themeName.png")
        FileOutputStream(outFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return outFile
    }
}
