package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ExportResult(
    val success: Boolean,
    val message: String,
    val cachedFile: File? = null,
    val mimeType: String = "image/png",
)

object ProjectExportService {

    suspend fun export(
        context: Context,
        document: StudioDocument,
        format: ExportFormat,
        quality: Int = 92,
        scaleFactor: Float = 1f,
        transparentBg: Boolean = document.isTransparent,
        currentLayerOnly: Boolean = false,
        saveToGallery: Boolean = true,
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = document.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "sundit_design" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.${format.ext}"
            val outFile = File(exportDir, fileName)

            val docForExport = document.copy(isTransparent = transparentBg && (format == ExportFormat.PNG || format == ExportFormat.WEBP || format == ExportFormat.SVG))
            val targetMax = (maxOf(docForExport.width, docForExport.height) * scaleFactor).toInt().coerceIn(256, 3200)
            val singleId = if (currentLayerOnly) docForExport.selectedLayerId else null

            when (format) {
                ExportFormat.PNG, ExportFormat.JPG, ExportFormat.WEBP -> {
                    val bmp = CanvasRenderer.renderDocument(
                        context = context,
                        document = docForExport,
                        maxDimension = targetMax,
                        drawCheckerboard = false,
                        singleLayerId = singleId,
                    )
                    val compressFmt = when (format) {
                        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                        ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
                        ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        else -> Bitmap.CompressFormat.PNG
                    }
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(compressFmt, quality.coerceIn(20, 100), fos)
                    }
                    if (saveToGallery) {
                        saveImageToMediaStore(context, outFile, fileName, format.mime)
                    }
                    bmp.recycle()
                }

                ExportFormat.PDF -> {
                    val bmp = CanvasRenderer.renderDocument(
                        context = context,
                        document = docForExport,
                        maxDimension = targetMax,
                        drawCheckerboard = false,
                        singleLayerId = singleId,
                    )
                    val pdf = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
                    val page = pdf.startPage(pageInfo)
                    page.canvas.drawBitmap(bmp, 0f, 0f, null)
                    pdf.finishPage(page)
                    FileOutputStream(outFile).use { pdf.writeTo(it) }
                    pdf.close()
                    bmp.recycle()
                    if (saveToGallery) {
                        saveDocToDownloads(context, outFile, fileName, format.mime)
                    }
                }

                ExportFormat.SVG -> {
                    val bmp = CanvasRenderer.renderDocument(
                        context = context,
                        document = docForExport,
                        maxDimension = targetMax.coerceAtMost(1440),
                        drawCheckerboard = false,
                        singleLayerId = singleId,
                    )
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    val svg = """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <svg xmlns="http://www.w3.org/2000/svg" width="${docForExport.width}" height="${docForExport.height}" viewBox="0 0 ${docForExport.width} ${docForExport.height}">
                          <title>${docForExport.name.replace("<", "&lt;")}</title>
                          <image width="${docForExport.width}" height="${docForExport.height}" href="data:image/png;base64,$b64" />
                        </svg>
                    """.trimIndent()
                    outFile.writeText(svg)
                    bmp.recycle()
                    if (saveToGallery) {
                        saveDocToDownloads(context, outFile, fileName, format.mime)
                    }
                }

                ExportFormat.SUNDIT -> {
                    val json = DocumentSerializer.toJson(document, embedBitmaps = true)
                    outFile.writeText(json)
                    if (saveToGallery) {
                        saveDocToDownloads(context, outFile, fileName, format.mime)
                    }
                }
            }

            ExportResult(
                success = true,
                message = if (saveToGallery && format in listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.WEBP)) {
                    "Saved ${format.label} to Pictures/SunDit Studio"
                } else if (saveToGallery) {
                    "Saved $fileName to Downloads/SunDit Studio"
                } else {
                    "Exported $fileName"
                },
                cachedFile = outFile,
                mimeType = format.mime,
            )
        } catch (e: Exception) {
            ExportResult(false, e.message ?: "Export failed")
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $title"))
    }

    private fun saveImageToMediaStore(context: Context, file: File, displayName: String, mime: String) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SunDit Studio")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        context.contentResolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        }
    }

    private fun saveDocToDownloads(context: Context, file: File, displayName: String, mime: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/SunDit Studio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            context.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
        }
    }
}
