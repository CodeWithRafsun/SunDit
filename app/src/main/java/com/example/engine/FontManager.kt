package com.example.engine

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object FontManager {
    private val cache = ConcurrentHashMap<String, Typeface>()

    val builtInFonts = listOf(
        CustomFontEntry("manrope", "Manrope"),
        CustomFontEntry("inter", "Inter"),
        CustomFontEntry("playfair_display", "Playfair Display"),
        CustomFontEntry("space_grotesk", "Space Grotesk"),
        CustomFontEntry("jetbrains_mono", "JetBrains Mono"),
        CustomFontEntry("pacifico", "Pacifico"),
    )

    fun getAllFonts(context: Context): List<CustomFontEntry> {
        val dir = File(context.filesDir, "fonts")
        val imported = dir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("ttf", true) || it.extension.equals("otf", true)) }
            ?.sortedBy { it.nameWithoutExtension }
            ?.map {
                CustomFontEntry(
                    key = "file:${it.name}",
                    displayName = it.nameWithoutExtension.replace('_', ' ').replace('-', ' '),
                    isImported = true,
                    filePath = it.absolutePath,
                )
            }.orEmpty()
        return builtInFonts + imported
    }

    fun getTypeface(context: Context, key: String, bold: Boolean = false, italic: Boolean = false): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val cacheKey = "$key:$style"
        cache[cacheKey]?.let { return it }

        val base = try {
            when {
                key.startsWith("file:") -> {
                    val file = File(File(context.filesDir, "fonts"), key.removePrefix("file:"))
                    if (file.exists()) Typeface.createFromFile(file) else Typeface.DEFAULT
                }
                key == "manrope" -> ResourcesCompat.getFont(context, R.font.manrope)
                key == "inter" -> ResourcesCompat.getFont(context, R.font.inter)
                key == "playfair_display" -> ResourcesCompat.getFont(context, R.font.playfair_display)
                key == "space_grotesk" -> ResourcesCompat.getFont(context, R.font.space_grotesk)
                key == "jetbrains_mono" -> ResourcesCompat.getFont(context, R.font.jetbrains_mono)
                key == "pacifico" -> ResourcesCompat.getFont(context, R.font.pacifico)
                else -> ResourcesCompat.getFont(context, R.font.manrope)
            } ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        val styled = Typeface.create(base, style)
        cache[cacheKey] = styled
        return styled
    }

    fun importFontFromUri(context: Context, uri: Uri, displayNameHint: String): CustomFontEntry? {
        return try {
            val dir = File(context.filesDir, "fonts").apply { mkdirs() }
            val safeName = displayNameHint
                .lowercase()
                .replace(Regex("[^a-z0-9._-]"), "_")
                .ifBlank { "custom_font_${System.currentTimeMillis()}.ttf" }
            val finalName = if (safeName.endsWith(".ttf") || safeName.endsWith(".otf")) {
                safeName
            } else {
                "$safeName.ttf"
            }
            val dest = File(dir, finalName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            // Verify it's a valid font file
            Typeface.createFromFile(dest)
            cache.clear()
            CustomFontEntry(
                key = "file:$finalName",
                displayName = dest.nameWithoutExtension.replace('_', ' '),
                isImported = true,
                filePath = dest.absolutePath,
            )
        } catch (_: Exception) {
            null
        }
    }
}
