package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.engine.CanvasRenderer
import com.example.engine.DocumentSerializer
import com.example.engine.EditorLayer
import com.example.engine.LayerType
import com.example.engine.StudioDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ProjectRepository(
    private val context: Context,
    private val projectDao: ProjectDao,
) {
    private val projectsDir get() = File(context.filesDir, "projects").apply { mkdirs() }
    private val thumbnailsDir get() = File(context.filesDir, "thumbnails").apply { mkdirs() }
    val bitmapsDir get() = File(context.filesDir, "bitmaps").apply { mkdirs() }

    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    suspend fun saveDocument(document: StudioDocument): ProjectEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updatedDoc = document.copy(updatedAt = now)
        val docFile = File(projectsDir, "${updatedDoc.id}.sundit")
        docFile.writeText(DocumentSerializer.toJson(updatedDoc, embedBitmaps = false))

        val thumbFile = File(thumbnailsDir, "${updatedDoc.id}.jpg")
        try {
            val thumb = CanvasRenderer.renderDocument(
                context = context,
                document = updatedDoc,
                maxDimension = 360,
                drawCheckerboard = true,
            )
            FileOutputStream(thumbFile).use { fos ->
                thumb.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            thumb.recycle()
        } catch (_: Exception) {
            // Keep existing thumbnail if render fails
        }

        val existing = projectDao.getProjectById(updatedDoc.id)
        val entity = ProjectEntity(
            id = updatedDoc.id,
            name = updatedDoc.name,
            width = updatedDoc.width,
            height = updatedDoc.height,
            backgroundArgb = updatedDoc.backgroundArgb,
            isTransparent = updatedDoc.isTransparent,
            layerCount = updatedDoc.layers.size,
            thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else existing?.thumbnailPath,
            documentPath = docFile.absolutePath,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        projectDao.upsertProject(entity)
        entity
    }

    suspend fun loadDocument(id: String): StudioDocument? = withContext(Dispatchers.IO) {
        val docFile = File(projectsDir, "$id.sundit")
        if (!docFile.exists()) return@withContext null
        return@withContext try {
            DocumentSerializer.fromJson(docFile.readText(), bitmapsDir)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createNewProject(
        name: String,
        width: Int,
        height: Int,
        backgroundArgb: Long,
        isTransparent: Boolean,
    ): StudioDocument = withContext(Dispatchers.IO) {
        val bgLayer = EditorLayer(
            name = "Background",
            type = LayerType.BACKGROUND,
            width = width.toFloat(),
            height = height.toFloat(),
            backgroundArgb = backgroundArgb,
            visible = !isTransparent,
            locked = true,
        )
        val doc = StudioDocument(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "Untitled Design" },
            width = width.coerceIn(64, 4096),
            height = height.coerceIn(64, 4096),
            backgroundArgb = backgroundArgb,
            isTransparent = isTransparent,
            layers = listOf(bgLayer),
            selectedLayerId = bgLayer.id,
        )
        saveDocument(doc)
        doc
    }

    suspend fun renameProject(id: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim().ifBlank { return@withContext }
        val doc = loadDocument(id)
        if (doc != null) {
            saveDocument(doc.copy(name = trimmed))
        } else {
            projectDao.renameProject(id, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun duplicateProject(id: String): ProjectEntity? = withContext(Dispatchers.IO) {
        val doc = loadDocument(id) ?: return@withContext null
        val copy = doc.copy(
            id = UUID.randomUUID().toString(),
            name = "${doc.name} Copy",
            updatedAt = System.currentTimeMillis(),
        )
        saveDocument(copy)
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        File(projectsDir, "$id.sundit").delete()
        File(thumbnailsDir, "$id.jpg").delete()
        projectDao.deleteProjectById(id)
    }

    suspend fun importImageToLocalFile(uri: Uri): Pair<String, Pair<Int, Int>>? = withContext(Dispatchers.IO) {
        try {
            val dest = File(bitmapsDir, "img_${UUID.randomUUID()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val raw = BitmapFactory.decodeStream(input) ?: return@withContext null
                // Cap maximum imported dimension to 2048px to protect low-memory mobile GPUs
                val maxDim = maxOf(raw.width, raw.height)
                val finalBmp = if (maxDim > 2048) {
                    val ratio = 2048f / maxDim
                    val scaled = Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * ratio).toInt().coerceAtLeast(1),
                        (raw.height * ratio).toInt().coerceAtLeast(1),
                        true,
                    )
                    if (scaled !== raw) raw.recycle()
                    scaled
                } else raw
                FileOutputStream(dest).use { fos ->
                    finalBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                val dims = finalBmp.width to finalBmp.height
                finalBmp.recycle()
                dest.absolutePath to dims
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBitmapAsLayerFile(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val dest = File(bitmapsDir, "edit_${UUID.randomUUID()}.png")
        FileOutputStream(dest).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        dest.absolutePath
    }

    suspend fun importSunditFile(uri: Uri): StudioDocument? = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext null
            val parsed = DocumentSerializer.fromJson(json, bitmapsDir)
            val reId = parsed.copy(
                id = UUID.randomUUID().toString(),
                updatedAt = System.currentTimeMillis(),
            )
            saveDocument(reId)
            reId
        } catch (_: Exception) {
            null
        }
    }

    suspend fun calculateCacheSizeMb(): Double = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports")
        val bytes = (exportDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
        bytes / (1024.0 * 1024.0)
    }

    suspend fun clearExportCache() = withContext(Dispatchers.IO) {
        File(context.cacheDir, "exports").deleteRecursively()
        CanvasRenderer.clearCache()
    }
}
