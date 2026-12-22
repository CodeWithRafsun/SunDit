package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ProjectEntity
import com.example.data.ProjectRepository
import com.example.data.StudioPreferences
import com.example.data.StudioSettings
import com.example.engine.AdjustmentParams
import com.example.engine.CanvasPreset
import com.example.engine.CanvasRenderer
import com.example.engine.CustomFontEntry
import com.example.engine.DrawStroke
import com.example.engine.EditorLayer
import com.example.engine.EditorTool
import com.example.engine.ExportFormat
import com.example.engine.FilterParams
import com.example.engine.FontManager
import com.example.engine.GradientFillPayload
import com.example.engine.HistoryEntry
import com.example.engine.HistoryManager
import com.example.engine.ImageEffects
import com.example.engine.LayerBlendMode
import com.example.engine.LayerType
import com.example.engine.ProjectExportService
import com.example.engine.SelectionKind
import com.example.engine.SelectionState
import com.example.engine.ShapeKind
import com.example.engine.ShapePayload
import com.example.engine.StrokePoint
import com.example.engine.StudioAsset
import com.example.engine.StudioDocument
import com.example.engine.StudioTemplate
import com.example.engine.TextPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class AppDestination {
    HOME,
    PROJECTS,
    TEMPLATES,
    ASSETS,
    SETTINGS,
    EDITOR,
}

enum class ProjectSortMode(val label: String) {
    RECENT("Recent"),
    NAME("Name"),
    DATE("Newest"),
}

enum class EditorPanel {
    NONE,
    TOOLS,
    LAYERS,
    PROPERTIES,
    ADJUSTMENTS,
    FILTERS,
    TEXT,
    SHAPES,
    COLORS,
    HISTORY,
}

data class ToolOptions(
    val brushColorArgb: Long = 0xFF3D7BFA,
    val secondaryColorArgb: Long = 0xFFEE3FB3,
    val brushSize: Float = 24f,
    val brushHardness: Float = 0.78f,
    val brushOpacity: Float = 1f,
    val maskRevealMode: Boolean = false,
    val tolerance: Int = 34,
    val shapeKind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val shapeUseGradient: Boolean = false,
    val shapeStrokeWidth: Float = 0f,
    val bgRemovalTolerance: Int = 36,
)

data class ExportDialogState(
    val visible: Boolean = false,
    val format: ExportFormat = ExportFormat.PNG,
    val quality: Int = 92,
    val scaleFactor: Float = 1f,
    val transparentBg: Boolean = false,
    val currentLayerOnly: Boolean = false,
    val isExporting: Boolean = false,
    val lastFile: File? = null,
    val lastMime: String = "image/png",
)

data class StudioUiState(
    val destination: AppDestination = AppDestination.HOME,
    val previousTab: AppDestination = AppDestination.HOME,
    val sortMode: ProjectSortMode = ProjectSortMode.RECENT,
    val isGridView: Boolean = true,
    val projectSearch: String = "",
    val document: StudioDocument? = null,
    val renderedPreview: Bitmap? = null,
    val isRendering: Boolean = false,
    val activeTool: EditorTool = EditorTool.MOVE,
    val activePanel: EditorPanel = EditorPanel.NONE,
    val toolOptions: ToolOptions = ToolOptions(),
    val selection: SelectionState = SelectionState(),
    val previewMode: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val historyTimeline: List<HistoryEntry> = emptyList(),
    val historyIndex: Int = 0,
    val fonts: List<CustomFontEntry> = FontManager.builtInFonts,
    val statusMessage: String? = null,
    val autoSaveLabel: String = "Saved",
    val exportState: ExportDialogState = ExportDialogState(),
    val cacheSizeMb: Double = 0.0,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = ProjectRepository(application, db.projectDao())
    private val preferences = StudioPreferences(application)
    private val history = HistoryManager(maxEntries = 35)

    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var renderJob: Job? = null
    private var autoSaveJob: Job? = null

    init {
        refreshFonts()
        refreshCacheSize()
    }

    fun navigate(dest: AppDestination) {
        _uiState.update {
            val prev = if (it.destination != AppDestination.EDITOR) it.destination else it.previousTab
            it.copy(
                destination = dest,
                previousTab = if (dest == AppDestination.EDITOR) prev else dest,
            )
        }
    }

    fun closeEditor() {
        val doc = _uiState.value.document
        if (doc != null && settings.value.autoSaveEnabled) {
            viewModelScope.launch { repository.saveDocument(doc) }
        }
        _uiState.update {
            it.copy(
                destination = it.previousTab,
                activePanel = EditorPanel.NONE,
                previewMode = false,
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun setProjectSort(mode: ProjectSortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }

    fun toggleProjectViewMode() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun setProjectSearch(query: String) {
        _uiState.update { it.copy(projectSearch = query) }
    }

    // ---- Project lifecycle ----

    fun createNewProject(
        name: String,
        width: Int,
        height: Int,
        backgroundArgb: Long = 0xFF101220,
        isTransparent: Boolean = false,
    ) {
        viewModelScope.launch {
            val doc = repository.createNewProject(name, width, height, backgroundArgb, isTransparent)
            openDocumentInEditor(doc, "New Canvas")
        }
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val doc = repository.loadDocument(projectId)
            if (doc != null) {
                openDocumentInEditor(doc, "Open Project")
            } else {
                showStatus("Could not load project file.")
            }
        }
    }

    fun openTemplate(template: StudioTemplate) {
        viewModelScope.launch {
            val doc = template.builder()
            repository.saveDocument(doc)
            openDocumentInEditor(doc, "Template: ${template.title}")
        }
    }

    fun importImageAsNewProject(uri: Uri) {
        viewModelScope.launch {
            val imported = repository.importImageToLocalFile(uri)
            if (imported == null) {
                showStatus("Unable to import that image.")
                return@launch
            }
            val (path, dims) = imported
            val imgW = dims.first.coerceAtLeast(64)
            val imgH = dims.second.coerceAtLeast(64)
            val layer = EditorLayer(
                name = "Imported Image",
                type = LayerType.IMAGE,
                x = 0f, y = 0f,
                width = imgW.toFloat(),
                height = imgH.toFloat(),
                imagePath = path,
            )
            val doc = StudioDocument(
                id = UUID.randomUUID().toString(),
                name = "Photo Edit",
                width = imgW,
                height = imgH,
                backgroundArgb = 0xFF0A0B12,
                isTransparent = false,
                layers = listOf(layer),
                selectedLayerId = layer.id,
            )
            repository.saveDocument(doc)
            openDocumentInEditor(doc, "Import Photo")
        }
    }

    fun importImageAsLayer(uri: Uri) {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch {
            val imported = repository.importImageToLocalFile(uri) ?: run {
                showStatus("Unable to import image layer.")
                return@launch
            }
            val (path, dims) = imported
            val scale = minOf(doc.width * 0.85f / dims.first, doc.height * 0.85f / dims.second, 1f)
            val lw = dims.first * scale
            val lh = dims.second * scale
            val layer = EditorLayer(
                name = "Image ${doc.layers.size + 1}",
                type = LayerType.IMAGE,
                x = (doc.width - lw) / 2f,
                y = (doc.height - lh) / 2f,
                width = lw,
                height = lh,
                imagePath = path,
            )
            val next = doc.copy(layers = doc.layers + layer, selectedLayerId = layer.id)
            commitDocument(next, "Import Image Layer")
        }
    }

    fun importSunditProject(uri: Uri) {
        viewModelScope.launch {
            val doc = repository.importSunditFile(uri)
            if (doc != null) {
                openDocumentInEditor(doc, "Import .sundit")
                showStatus("Imported ${doc.name}")
            } else {
                showStatus("Invalid .sundit project file.")
            }
        }
    }

    fun importCustomFont(uri: Uri, nameHint: String) {
        viewModelScope.launch {
            val entry = withContext(Dispatchers.IO) {
                FontManager.importFontFromUri(getApplication(), uri, nameHint)
            }
            if (entry != null) {
                refreshFonts()
                showStatus("Installed font: ${entry.displayName}")
                // Apply to selected text layer if one is active
                val doc = _uiState.value.document
                val sel = doc?.selectedLayer
                if (sel?.type == LayerType.TEXT && sel.text != null) {
                    updateSelectedLayer("Font: ${entry.displayName}") {
                        it.copy(text = sel.text.copy(fontKey = entry.key))
                    }
                }
            } else {
                showStatus("Could not load font file (.ttf/.otf).")
            }
        }
    }

    private fun refreshFonts() {
        _uiState.update { it.copy(fonts = FontManager.getAllFonts(getApplication())) }
    }

    fun renameProject(id: String, newName: String) {
        viewModelScope.launch {
            repository.renameProject(id, newName)
            if (_uiState.value.document?.id == id) {
                _uiState.update { it.copy(document = it.document?.copy(name = newName.trim())) }
            }
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            val copy = repository.duplicateProject(id)
            if (copy != null) showStatus("Duplicated ${copy.name}")
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            if (_uiState.value.document?.id == id) {
                _uiState.update { it.copy(document = null, destination = AppDestination.PROJECTS) }
            }
            showStatus("Project deleted")
        }
    }

    fun applyAsset(asset: StudioAsset) {
        val currentDoc = _uiState.value.document
        if (currentDoc == null) {
            // Create a new project preloaded with this asset!
            viewModelScope.launch {
                val base = repository.createNewProject(
                    name = asset.title,
                    width = 1080,
                    height = 1080,
                    backgroundArgb = asset.previewColorHex,
                    isTransparent = false,
                )
                openDocumentInEditor(base, "Asset Project")
                addAssetToDocument(base, asset)
            }
        } else {
            addAssetToDocument(currentDoc, asset)
            navigate(AppDestination.EDITOR)
        }
    }

    private fun addAssetToDocument(doc: StudioDocument, asset: StudioAsset) {
        val newLayer: EditorLayer = when {
            asset.imageResKey != null -> EditorLayer(
                name = asset.title,
                type = LayerType.IMAGE,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                imagePath = "res://${asset.imageResKey}",
            )
            asset.gradient != null -> EditorLayer(
                name = asset.title,
                type = LayerType.DRAWING,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                gradient = asset.gradient,
            )
            asset.stickerText != null -> EditorLayer(
                name = asset.title,
                type = LayerType.TEXT,
                x = doc.width * 0.25f,
                y = doc.height * 0.42f,
                width = doc.width * 0.5f,
                height = doc.height * 0.14f,
                text = TextPayload(
                    text = asset.stickerText,
                    fontKey = "space_grotesk",
                    fontSize = minOf(doc.width, doc.height) * 0.065f,
                    isBold = true,
                    letterSpacing = 3f,
                    colorArgb = 0xFFFFFFFF,
                    backgroundArgb = asset.previewColorHex,
                ),
            )
            asset.shapeKind != null -> {
                val isFrame = asset.category == com.example.engine.AssetCategory.FRAMES
                val size = if (isFrame) minOf(doc.width, doc.height) * 0.86f else minOf(doc.width, doc.height) * 0.42f
                EditorLayer(
                    name = asset.title,
                    type = LayerType.SHAPE,
                    x = (doc.width - size) / 2f,
                    y = (doc.height - size) / 2f,
                    width = size,
                    height = size,
                    shape = ShapePayload(
                        kind = asset.shapeKind,
                        fillArgb = if (isFrame) 0x00000000 else asset.previewColorHex,
                        strokeArgb = asset.previewColorHex,
                        strokeWidth = if (isFrame) 12f else 0f,
                        cornerRadius = if (asset.shapeKind == ShapeKind.ROUNDED_RECT) 40f else 0f,
                    ),
                )
            }
            else -> return
        }
        val next = doc.copy(layers = doc.layers + newLayer, selectedLayerId = newLayer.id)
        commitDocument(next, "Add ${asset.title}")
        showStatus("Added ${asset.title}")
    }

    private fun openDocumentInEditor(doc: StudioDocument, label: String) {
        history.reset(doc, label)
        _uiState.update {
            it.copy(
                document = doc,
                destination = AppDestination.EDITOR,
                activeTool = EditorTool.MOVE,
                activePanel = EditorPanel.NONE,
                selection = SelectionState(),
                previewMode = false,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                historyTimeline = history.timeline,
                historyIndex = history.currentIndex,
                autoSaveLabel = "Saved",
            )
        }
        scheduleRender(doc)
    }

    // ---- Editor State & History ----

    fun selectTool(tool: EditorTool) {
        _uiState.update {
            val autoPanel = when (tool) {
                EditorTool.TEXT -> EditorPanel.TEXT
                EditorTool.SHAPE -> EditorPanel.SHAPES
                else -> it.activePanel
            }
            it.copy(activeTool = tool, activePanel = autoPanel)
        }
    }

    fun setActivePanel(panel: EditorPanel) {
        _uiState.update {
            it.copy(activePanel = if (it.activePanel == panel) EditorPanel.NONE else panel)
        }
    }

    fun togglePreviewMode() {
        _uiState.update { it.copy(previewMode = !it.previewMode, activePanel = EditorPanel.NONE) }
    }

    fun updateToolOptions(transform: (ToolOptions) -> ToolOptions) {
        _uiState.update { it.copy(toolOptions = transform(it.toolOptions)) }
    }

    fun renameCurrentDocument(newName: String) {
        val doc = _uiState.value.document ?: return
        val trimmed = newName.trim().ifBlank { return }
        commitDocument(doc.copy(name = trimmed), "Rename Project")
    }

    fun updateCanvasBackground(colorArgb: Long, isTransparent: Boolean) {
        val doc = _uiState.value.document ?: return
        val layers = doc.layers.map {
            if (it.type == LayerType.BACKGROUND) it.copy(backgroundArgb = colorArgb, visible = !isTransparent) else it
        }
        commitDocument(doc.copy(backgroundArgb = colorArgb, isTransparent = isTransparent, layers = layers), "Canvas Background")
    }

    fun commitDocument(newDoc: StudioDocument, actionLabel: String, recordHistory: Boolean = true) {
        if (recordHistory) {
            history.push(newDoc, actionLabel)
        }
        _uiState.update {
            it.copy(
                document = newDoc,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                historyTimeline = history.timeline,
                historyIndex = history.currentIndex,
                autoSaveLabel = "Saving…",
            )
        }
        scheduleRender(newDoc)
        if (settings.value.autoSaveEnabled) {
            scheduleAutoSave(newDoc)
        }
    }

    fun previewDocumentLive(newDoc: StudioDocument) {
        _uiState.update { it.copy(document = newDoc) }
        scheduleRender(newDoc, debounceMs = 18L)
    }

    fun undo() {
        val prev = history.undo() ?: return
        _uiState.update {
            it.copy(
                document = prev,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                historyIndex = history.currentIndex,
            )
        }
        scheduleRender(prev)
        scheduleAutoSave(prev)
    }

    fun redo() {
        val next = history.redo() ?: return
        _uiState.update {
            it.copy(
                document = next,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                historyIndex = history.currentIndex,
            )
        }
        scheduleRender(next)
        scheduleAutoSave(next)
    }

    fun jumpToHistory(index: Int) {
        val doc = history.jumpTo(index) ?: return
        _uiState.update {
            it.copy(
                document = doc,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                historyIndex = history.currentIndex,
            )
        }
        scheduleRender(doc)
        scheduleAutoSave(doc)
    }

    // ---- Layer operations ----

    fun selectLayer(layerId: String) {
        val doc = _uiState.value.document ?: return
        _uiState.update { it.copy(document = doc.copy(selectedLayerId = layerId)) }
    }

    fun addLayer(type: LayerType) {
        val doc = _uiState.value.document ?: return
        val newLayer = when (type) {
            LayerType.TEXT -> EditorLayer(
                name = "Text ${doc.layers.count { it.type == LayerType.TEXT } + 1}",
                type = LayerType.TEXT,
                x = doc.width * 0.1f,
                y = doc.height * 0.4f,
                width = doc.width * 0.8f,
                height = doc.height * 0.18f,
                text = TextPayload(
                    text = "New Headline",
                    fontKey = "manrope",
                    fontSize = minOf(doc.width, doc.height) * 0.085f,
                    colorArgb = 0xFFFFFFFF,
                ),
            )
            LayerType.SHAPE -> {
                val size = minOf(doc.width, doc.height) * 0.36f
                EditorLayer(
                    name = _uiState.value.toolOptions.shapeKind.label,
                    type = LayerType.SHAPE,
                    x = (doc.width - size) / 2f,
                    y = (doc.height - size) / 2f,
                    width = size,
                    height = size,
                    shape = ShapePayload(
                        kind = _uiState.value.toolOptions.shapeKind,
                        fillArgb = _uiState.value.toolOptions.brushColorArgb,
                        useGradient = _uiState.value.toolOptions.shapeUseGradient,
                        gradientEndArgb = _uiState.value.toolOptions.secondaryColorArgb,
                        strokeWidth = _uiState.value.toolOptions.shapeStrokeWidth,
                    ),
                )
            }
            LayerType.DRAWING -> EditorLayer(
                name = "Paint Layer ${doc.layers.count { it.type == LayerType.DRAWING } + 1}",
                type = LayerType.DRAWING,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
            )
            LayerType.ADJUSTMENT -> EditorLayer(
                name = "Adjustment ${doc.layers.count { it.type == LayerType.ADJUSTMENT } + 1}",
                type = LayerType.ADJUSTMENT,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
            )
            LayerType.GROUP -> EditorLayer(
                name = "Group ${doc.layers.count { it.type == LayerType.GROUP } + 1}",
                type = LayerType.GROUP,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
            )
            else -> EditorLayer(
                name = "Layer ${doc.layers.size + 1}",
                type = LayerType.DRAWING,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
            )
        }
        val next = doc.copy(layers = doc.layers + newLayer, selectedLayerId = newLayer.id)
        commitDocument(next, "Add ${newLayer.type.label} Layer")
        if (type == LayerType.TEXT) _uiState.update { it.copy(activePanel = EditorPanel.TEXT) }
    }

    fun addShapeLayer(kind: ShapeKind) {
        updateToolOptions { it.copy(shapeKind = kind) }
        addLayer(LayerType.SHAPE)
    }

    fun updateSelectedLayer(actionLabel: String, recordHistory: Boolean = true, transform: (EditorLayer) -> EditorLayer) {
        val doc = _uiState.value.document ?: return
        val id = doc.selectedLayerId ?: return
        val updated = doc.layers.map { if (it.id == id) transform(it) else it }
        val next = doc.copy(layers = updated)
        if (recordHistory) {
            commitDocument(next, actionLabel)
        } else {
            previewDocumentLive(next)
        }
    }

    fun toggleLayerVisibility(layerId: String) {
        val doc = _uiState.value.document ?: return
        val updated = doc.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it }
        commitDocument(doc.copy(layers = updated), "Toggle Visibility")
    }

    fun toggleLayerLock(layerId: String) {
        val doc = _uiState.value.document ?: return
        val updated = doc.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it }
        commitDocument(doc.copy(layers = updated), "Toggle Lock")
    }

    fun renameLayer(layerId: String, newName: String) {
        val doc = _uiState.value.document ?: return
        val trimmed = newName.trim().ifBlank { return }
        val updated = doc.layers.map { if (it.id == layerId) it.copy(name = trimmed) else it }
        commitDocument(doc.copy(layers = updated), "Rename Layer")
    }

    fun duplicateLayer(layerId: String) {
        val doc = _uiState.value.document ?: return
        val idx = doc.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return
        val orig = doc.layers[idx]
        val copy = orig.copy(
            id = UUID.randomUUID().toString(),
            name = "${orig.name} Copy",
            x = orig.x + 24f,
            y = orig.y + 24f,
            locked = false,
        )
        val mutable = doc.layers.toMutableList()
        mutable.add(idx + 1, copy)
        commitDocument(doc.copy(layers = mutable, selectedLayerId = copy.id), "Duplicate Layer")
    }

    fun deleteLayer(layerId: String) {
        val doc = _uiState.value.document ?: return
        if (doc.layers.size <= 1) {
            showStatus("Cannot delete the last layer.")
            return
        }
        val remaining = doc.layers.filterNot { it.id == layerId }
        commitDocument(doc.copy(layers = remaining, selectedLayerId = remaining.lastOrNull()?.id), "Delete Layer")
    }

    fun moveLayerOrder(layerId: String, moveUp: Boolean) {
        val doc = _uiState.value.document ?: return
        val idx = doc.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return
        val target = if (moveUp) idx + 1 else idx - 1
        if (target !in doc.layers.indices) return
        val list = doc.layers.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        commitDocument(doc.copy(layers = list), "Reorder Layer")
    }

    fun mergeLayerDown(layerId: String) {
        val doc = _uiState.value.document ?: return
        val idx = doc.layers.indexOfFirst { it.id == layerId }
        if (idx <= 0) {
            showStatus("No layer below to merge.")
            return
        }
        viewModelScope.launch {
            val upper = doc.layers[idx]
            val lower = doc.layers[idx - 1]
            val bmp = withContext(Dispatchers.Default) {
                val base = CanvasRenderer.renderDocument(
                    getApplication(),
                    doc.copy(layers = listOf(lower, upper)),
                    maxDimension = maxOf(doc.width, doc.height).coerceAtMost(1440),
                    drawCheckerboard = false,
                )
                base
            }
            val savedPath = repository.saveBitmapAsLayerFile(bmp)
            bmp.recycle()
            val merged = EditorLayer(
                name = "Merged ${lower.name}",
                type = LayerType.IMAGE,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                imagePath = savedPath,
            )
            val nextLayers = doc.layers.toMutableList()
            nextLayers.removeAt(idx)
            nextLayers[idx - 1] = merged
            commitDocument(doc.copy(layers = nextLayers, selectedLayerId = merged.id), "Merge Layers")
        }
    }

    fun flattenImage() {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.Default) {
                CanvasRenderer.renderDocument(
                    getApplication(),
                    doc,
                    maxDimension = maxOf(doc.width, doc.height).coerceAtMost(1440),
                    drawCheckerboard = false,
                )
            }
            val savedPath = repository.saveBitmapAsLayerFile(bmp)
            bmp.recycle()
            val flat = EditorLayer(
                name = "Flattened Canvas",
                type = LayerType.IMAGE,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                imagePath = savedPath,
            )
            commitDocument(doc.copy(layers = listOf(flat), selectedLayerId = flat.id), "Flatten Image")
        }
    }

    fun toggleLayerMask() {
        updateSelectedLayer("Toggle Layer Mask") { layer ->
            layer.copy(hasMask = !layer.hasMask)
        }
    }

    fun invertLayerMask() {
        updateSelectedLayer("Invert Layer Mask") { layer ->
            layer.copy(hasMask = true, maskInverted = !layer.maskInverted)
        }
    }

    fun removeSelectedLayerBackground() {
        val doc = _uiState.value.document ?: return
        val layer = doc.selectedLayer ?: return
        val path = layer.imagePath ?: run {
            showStatus("Select an image layer to remove background.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRendering = true) }
            val resultPath = withContext(Dispatchers.Default) {
                val bmp = CanvasRenderer.loadLayerBitmap(getApplication(), path) ?: return@withContext null
                val cut = ImageEffects.removeBackground(bmp, _uiState.value.toolOptions.bgRemovalTolerance)
                val outPath = repository.saveBitmapAsLayerFile(cut)
                cut.recycle()
                outPath
            }
            if (resultPath != null) {
                updateSelectedLayer("Remove Background") { it.copy(imagePath = resultPath) }
                showStatus("Background removed!")
            } else {
                showStatus("Background removal failed.")
            }
            _uiState.update { it.copy(isRendering = false) }
        }
    }

    // ---- Drawing, Painting, Selection & Cropping ----

    fun commitStroke(stroke: DrawStroke) {
        val doc = _uiState.value.document ?: return
        val active = _uiState.value.activeTool
        val current = doc.selectedLayer
        if (active == EditorTool.MASK_BRUSH && current != null) {
            updateSelectedLayer("Mask Brush") {
                it.copy(hasMask = true, maskStrokes = it.maskStrokes + stroke)
            }
            return
        }
        if (current != null && current.type == LayerType.DRAWING && !current.locked) {
            updateSelectedLayer(if (stroke.isEraser) "Eraser Stroke" else "Brush Stroke") {
                it.copy(strokes = it.strokes + stroke)
            }
        } else {
            // Auto-create a drawing layer above current so painting always works smoothly!
            val paintLayer = EditorLayer(
                name = "Paint Layer ${doc.layers.count { it.type == LayerType.DRAWING } + 1}",
                type = LayerType.DRAWING,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                strokes = listOf(stroke),
            )
            commitDocument(doc.copy(layers = doc.layers + paintLayer, selectedLayerId = paintLayer.id), "Brush Stroke")
        }
    }

    fun applyGradientToLayer(isRadial: Boolean = false) {
        val doc = _uiState.value.document ?: return
        val opts = _uiState.value.toolOptions
        val current = doc.selectedLayer
        val grad = GradientFillPayload(
            startArgb = opts.brushColorArgb,
            endArgb = opts.secondaryColorArgb,
            isRadial = isRadial,
            angleDegrees = 135f,
        )
        if (current != null && (current.type == LayerType.BACKGROUND || current.type == LayerType.DRAWING)) {
            updateSelectedLayer("Gradient Fill") { it.copy(gradient = grad) }
        } else {
            val layer = EditorLayer(
                name = "Gradient Layer",
                type = LayerType.DRAWING,
                x = 0f, y = 0f,
                width = doc.width.toFloat(),
                height = doc.height.toFloat(),
                gradient = grad,
            )
            commitDocument(doc.copy(layers = doc.layers + layer, selectedLayerId = layer.id), "Gradient Fill")
        }
    }

    fun applyBucketFillAt(docX: Float, docY: Float) {
        val doc = _uiState.value.document ?: return
        val opts = _uiState.value.toolOptions
        val layer = doc.selectedLayer
        viewModelScope.launch {
            if (layer?.type == LayerType.IMAGE && layer.imagePath != null) {
                val resPath = withContext(Dispatchers.Default) {
                    val bmp = CanvasRenderer.loadLayerBitmap(getApplication(), layer.imagePath) ?: return@withContext null
                    val lx = ((docX - layer.x) / layer.width * bmp.width).toInt()
                    val ly = ((docY - layer.y) / layer.height * bmp.height).toInt()
                    val filled = ImageEffects.floodFill(bmp, lx, ly, opts.brushColorArgb.toInt(), opts.tolerance)
                    val path = repository.saveBitmapAsLayerFile(filled)
                    filled.recycle()
                    path
                }
                if (resPath != null) {
                    updateSelectedLayer("Paint Bucket") { it.copy(imagePath = resPath) }
                }
            } else {
                // Fill a drawing layer with a fresh solid color bitmap or background
                val bmp = Bitmap.createBitmap(doc.width.coerceAtMost(1080), doc.height.coerceAtMost(1080), Bitmap.Config.ARGB_8888)
                bmp.eraseColor(opts.brushColorArgb.toInt())
                val path = repository.saveBitmapAsLayerFile(bmp)
                bmp.recycle()
                val newLayer = EditorLayer(
                    name = "Color Fill",
                    type = LayerType.DRAWING,
                    x = 0f, y = 0f,
                    width = doc.width.toFloat(),
                    height = doc.height.toFloat(),
                    imagePath = path,
                )
                commitDocument(doc.copy(layers = doc.layers + newLayer, selectedLayerId = newLayer.id), "Paint Bucket")
            }
        }
    }

    fun pickColorAt(docX: Float, docY: Float) {
        val bmp = _uiState.value.renderedPreview ?: return
        val doc = _uiState.value.document ?: return
        val px = (docX / doc.width * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val py = (docY / doc.height * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        val color = bmp.getPixel(px, py).toLong() and 0xFFFFFFFFL
        updateToolOptions { it.copy(brushColorArgb = color) }
        showStatus(String.format("Picked #%06X", color and 0xFFFFFF))
    }

    fun applyMagicWandAt(docX: Float, docY: Float) {
        val bmp = _uiState.value.renderedPreview ?: return
        val doc = _uiState.value.document ?: return
        viewModelScope.launch {
            val rect = withContext(Dispatchers.Default) {
                val sx = (docX / doc.width * bmp.width).toInt()
                val sy = (docY / doc.height * bmp.height).toInt()
                ImageEffects.magicWandBounds(bmp, sx, sy, _uiState.value.toolOptions.tolerance)
            }
            val scaleX = doc.width.toFloat() / bmp.width
            val scaleY = doc.height.toFloat() / bmp.height
            val sel = SelectionState(
                kind = SelectionKind.RECT,
                left = rect.left * scaleX,
                top = rect.top * scaleY,
                right = rect.right * scaleX,
                bottom = rect.bottom * scaleY,
            )
            _uiState.update { it.copy(selection = sel) }
            scheduleRender(doc)
        }
    }

    fun setSelection(sel: SelectionState) {
        _uiState.update { it.copy(selection = sel) }
        _uiState.value.document?.let { scheduleRender(it, debounceMs = 16L) }
    }

    fun clearSelection() {
        setSelection(SelectionState())
    }

    fun invertSelection() {
        val cur = _uiState.value.selection
        if (!cur.isActive) return
        setSelection(cur.copy(inverted = !cur.inverted))
    }

    fun expandSelection(delta: Float) {
        val cur = _uiState.value.selection
        val doc = _uiState.value.document ?: return
        if (!cur.isActive) return
        setSelection(
            cur.copy(
                left = (cur.left - delta).coerceIn(0f, doc.width.toFloat()),
                top = (cur.top - delta).coerceIn(0f, doc.height.toFloat()),
                right = (cur.right + delta).coerceIn(0f, doc.width.toFloat()),
                bottom = (cur.bottom + delta).coerceIn(0f, doc.height.toFloat()),
            )
        )
    }

    fun applyCropToSelection() {
        val doc = _uiState.value.document ?: return
        val sel = _uiState.value.selection
        if (!sel.isActive) {
            showStatus("Drag on canvas to choose a crop area first.")
            return
        }
        val cropL = sel.left.coerceIn(0f, doc.width - 32f)
        val cropT = sel.top.coerceIn(0f, doc.height - 32f)
        val cropW = (sel.right - cropL).toInt().coerceIn(64, doc.width)
        val cropH = (sel.bottom - cropT).toInt().coerceIn(64, doc.height)

        val shifted = doc.layers.map { layer ->
            if (layer.type == LayerType.BACKGROUND) {
                layer.copy(width = cropW.toFloat(), height = cropH.toFloat())
            } else {
                layer.copy(x = layer.x - cropL, y = layer.y - cropT)
            }
        }
        _uiState.update { it.copy(selection = SelectionState(), activeTool = EditorTool.MOVE) }
        commitDocument(doc.copy(width = cropW, height = cropH, layers = shifted), "Crop Canvas")
        showStatus("Cropped to ${cropW} × ${cropH}")
    }

    fun moveSelectedLayerBy(dx: Float, dy: Float, finish: Boolean) {
        val doc = _uiState.value.document ?: return
        val sel = doc.selectedLayer ?: return
        if (sel.locked || sel.type == LayerType.BACKGROUND) return
        updateSelectedLayer("Move Layer", recordHistory = finish) {
            it.copy(x = it.x + dx, y = it.y + dy)
        }
    }

    fun scaleSelectedLayer(factor: Float, finish: Boolean = true) {
        val doc = _uiState.value.document ?: return
        val sel = doc.selectedLayer ?: return
        if (sel.locked) return
        val newW = (sel.width * factor).coerceIn(24f, doc.width * 3f)
        val newH = (sel.height * factor).coerceIn(24f, doc.height * 3f)
        val dx = (sel.width - newW) / 2f
        val dy = (sel.height - newH) / 2f
        updateSelectedLayer("Resize Layer", recordHistory = finish) {
            it.copy(x = it.x + dx, y = it.y + dy, width = newW, height = newH)
        }
    }

    fun updateLayerAdjustments(adj: AdjustmentParams, commit: Boolean) {
        updateSelectedLayer("Color Adjustment", recordHistory = commit) { it.copy(adjustments = adj) }
    }

    fun updateLayerFilters(filt: FilterParams, commit: Boolean) {
        updateSelectedLayer("Apply Filter", recordHistory = commit) { it.copy(filters = filt) }
    }

    // ---- Export Dialog & Saving ----

    fun openExportDialog() {
        val doc = _uiState.value.document ?: return
        _uiState.update {
            it.copy(
                exportState = ExportDialogState(
                    visible = true,
                    format = settings.value.defaultExportFormat,
                    quality = settings.value.defaultExportQuality,
                    transparentBg = doc.isTransparent,
                )
            )
        }
    }

    fun closeExportDialog() {
        _uiState.update { it.copy(exportState = it.exportState.copy(visible = false)) }
    }

    fun updateExportState(transform: (ExportDialogState) -> ExportDialogState) {
        _uiState.update { it.copy(exportState = transform(it.exportState)) }
    }

    fun runExport(shareAfter: Boolean = false) {
        val doc = _uiState.value.document ?: return
        val es = _uiState.value.exportState
        viewModelScope.launch {
            _uiState.update { it.copy(exportState = it.exportState.copy(isExporting = true)) }
            val result = ProjectExportService.export(
                context = getApplication(),
                document = doc,
                format = es.format,
                quality = es.quality,
                scaleFactor = es.scaleFactor,
                transparentBg = es.transparentBg,
                currentLayerOnly = es.currentLayerOnly,
                saveToGallery = true,
            )
            _uiState.update {
                it.copy(
                    exportState = it.exportState.copy(
                        isExporting = false,
                        lastFile = result.cachedFile,
                        lastMime = result.mimeType,
                    ),
                    statusMessage = result.message,
                )
            }
            if (shareAfter && result.success && result.cachedFile != null) {
                ProjectExportService.shareFile(getApplication(), result.cachedFile, result.mimeType, doc.name)
            }
            refreshCacheSize()
        }
    }

    fun exportProjectAsSundit(projectId: String) {
        viewModelScope.launch {
            val doc = repository.loadDocument(projectId) ?: return@launch
            val result = ProjectExportService.export(
                context = getApplication(),
                document = doc,
                format = ExportFormat.SUNDIT,
                saveToGallery = true,
            )
            showStatus(result.message)
            result.cachedFile?.let {
                ProjectExportService.shareFile(getApplication(), it, result.mimeType, doc.name)
            }
        }
    }

    // ---- Settings ----

    fun setAutoSave(enabled: Boolean) { viewModelScope.launch { preferences.setAutoSave(enabled) } }
    fun setDefaultPreset(preset: CanvasPreset) { viewModelScope.launch { preferences.setDefaultPreset(preset.id) } }
    fun setCheckerAlpha(alpha: Float) { viewModelScope.launch { preferences.setCheckerAlpha(alpha) } }
    fun setDefaultExportFormat(fmt: ExportFormat) { viewModelScope.launch { preferences.setDefaultExportFormat(fmt) } }
    fun setDefaultExportQuality(q: Int) { viewModelScope.launch { preferences.setDefaultExportQuality(q) } }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _uiState.update { it.copy(cacheSizeMb = repository.calculateCacheSizeMb()) }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearExportCache()
            refreshCacheSize()
            showStatus("Cache cleared")
        }
    }

    // ---- Internal async renderer & autosave ----

    private fun scheduleRender(doc: StudioDocument, debounceMs: Long = 0L) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _uiState.update { it.copy(isRendering = true) }
            val sel = _uiState.value.selection
            val cAlpha = settings.value.checkerAlpha
            val rendered = withContext(Dispatchers.Default) {
                CanvasRenderer.renderDocument(
                    context = getApplication(),
                    document = doc,
                    maxDimension = 1080,
                    drawCheckerboard = true,
                    selection = if (sel.isActive) sel else null,
                    checkerAlpha = cAlpha,
                )
            }
            _uiState.update { it.copy(renderedPreview = rendered, isRendering = false) }
        }
    }

    private fun scheduleAutoSave(doc: StudioDocument) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(850L)
            repository.saveDocument(doc)
            _uiState.update { it.copy(autoSaveLabel = "Saved") }
        }
    }
}
