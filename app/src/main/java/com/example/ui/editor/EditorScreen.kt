package com.example.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DrawStroke
import com.example.engine.EditorTool
import com.example.engine.LayerType
import com.example.engine.SelectionKind
import com.example.engine.SelectionState
import com.example.engine.StrokePoint
import com.example.ui.EditorPanel
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.studioGradientBrush
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondaryBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioText
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onImportImageLayer: () -> Unit,
    onImportFont: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val doc = state.document ?: return
    var renameOpen by remember { mutableStateOf(false) }
    var renameText by remember(doc.name) { mutableStateOf(doc.name) }

    // Canvas viewport transform state (pan, zoom, rotate)
    var zoom by remember(doc.id) { mutableFloatStateOf(1f) }
    var panX by remember(doc.id) { mutableFloatStateOf(0f) }
    var panY by remember(doc.id) { mutableFloatStateOf(0f) }
    var canvasRot by remember(doc.id) { mutableFloatStateOf(0f) }

    // Live in-flight stroke points before committing to engine
    val liveStroke = remember { mutableStateListOf<Offset>() }
    var liveDragStart by remember { mutableStateOf<Offset?>(null) }
    var liveDragEnd by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
    ) {
        val isWideLayout = maxWidth >= 760.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Toolbar
            if (!state.previewMode) {
                EditorTopBar(
                    projectName = doc.name,
                    autoSaveLabel = state.autoSaveLabel,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    onBack = { viewModel.closeEditor() },
                    onRenameClick = { renameText = doc.name; renameOpen = true },
                    onUndo = { viewModel.undo() },
                    onRedo = { viewModel.redo() },
                    onPreview = { viewModel.togglePreviewMode() },
                    onExport = { viewModel.openExportDialog() },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                )
            } else {
                // Floating Exit Preview pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        color = StudioSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .border(1.dp, StudioBorder, RoundedCornerShape(99.dp))
                            .clickable { viewModel.togglePreviewMode() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Exit Preview", tint = StudioPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exit Preview", style = MaterialTheme.typography.labelLarge, color = StudioText)
                        }
                    }
                }
            }

            // Main Workspace: Canvas (+ side panel on tablets)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF07080E)),
                    contentAlignment = Alignment.Center,
                ) {
                    val density = LocalDensity.current
                    val availW = with(density) { maxWidth.toPx() }
                    val availH = with(density) { maxHeight.toPx() }
                    val padPx = with(density) { 28.dp.toPx() }
                    val fitScale = remember(availW, availH, doc.width, doc.height) {
                        min(
                            (availW - padPx * 2f).coerceAtLeast(100f) / doc.width.toFloat(),
                            (availH - padPx * 2f).coerceAtLeast(100f) / doc.height.toFloat(),
                        )
                    }
                    val displayW = doc.width * fitScale
                    val displayH = doc.height * fitScale

                    // Transformable + interactive canvas container
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(state.activeTool, doc.selectedLayerId, doc.width, doc.height, zoom, panX, panY, fitScale, state.toolOptions) {
                                awaitEachGesture {
                                    val first = awaitFirstDown(requireUnconsumed = false)
                                    val startPos = first.position
                                    var isMultiTouch = false
                                    var lastSingle = startPos
                                    var accumDx = 0f
                                    var accumDy = 0f

                                    val boxCenterX = availW / 2f + panX
                                    val boxCenterY = availH / 2f + panY

                                    fun toDocPoint(screenPt: Offset): Offset {
                                        val dx = (screenPt.x - boxCenterX) / (fitScale * zoom)
                                        val dy = (screenPt.y - boxCenterY) / (fitScale * zoom)
                                        return Offset(
                                            (dx + doc.width / 2f).coerceIn(0f, doc.width.toFloat()),
                                            (dy + doc.height / 2f).coerceIn(0f, doc.height.toFloat()),
                                        )
                                    }

                                    val tool = state.activeTool
                                    val isDrawTool = tool in setOf(
                                        EditorTool.BRUSH, EditorTool.PENCIL, EditorTool.ERASER,
                                        EditorTool.SOFT_BRUSH, EditorTool.MASK_BRUSH,
                                    )
                                    val isRectSelect = tool in setOf(EditorTool.RECT_SELECT, EditorTool.ELLIPSE_SELECT, EditorTool.CROP)

                                    if (isDrawTool) {
                                        liveStroke.clear()
                                        liveStroke.add(toDocPoint(startPos))
                                    } else if (tool == EditorTool.LASSO) {
                                        liveStroke.clear()
                                        liveStroke.add(toDocPoint(startPos))
                                    } else if (isRectSelect) {
                                        val dp = toDocPoint(startPos)
                                        liveDragStart = dp
                                        liveDragEnd = dp
                                    }

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            isMultiTouch = true
                                            liveStroke.clear()
                                            liveDragStart = null
                                            liveDragEnd = null
                                            val z = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            val rot = event.calculateRotation()
                                            zoom = (zoom * z).coerceIn(0.35f, 6f)
                                            panX += pan.x
                                            panY += pan.y
                                            canvasRot += rot
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        } else if (pressedCount == 1 && !isMultiTouch) {
                                            val change = event.changes.first()
                                            val pos = change.position
                                            if (change.positionChanged()) {
                                                change.consume()
                                                when {
                                                    isDrawTool || tool == EditorTool.LASSO -> {
                                                        liveStroke.add(toDocPoint(pos))
                                                    }
                                                    isRectSelect -> {
                                                        liveDragEnd = toDocPoint(pos)
                                                    }
                                                    tool == EditorTool.MOVE -> {
                                                        val dDocX = (pos.x - lastSingle.x) / (fitScale * zoom)
                                                        val dDocY = (pos.y - lastSingle.y) / (fitScale * zoom)
                                                        accumDx += dDocX
                                                        accumDy += dDocY
                                                        if (abs(accumDx) > 1.5f || abs(accumDy) > 1.5f) {
                                                            viewModel.moveSelectedLayerBy(accumDx, accumDy, finish = false)
                                                            accumDx = 0f
                                                            accumDy = 0f
                                                        }
                                                    }
                                                }
                                                lastSingle = pos
                                            }
                                        }
                                        if (event.changes.none { it.pressed }) {
                                            if (!isMultiTouch) {
                                                val endDoc = toDocPoint(lastSingle)
                                                when {
                                                    isDrawTool && liveStroke.isNotEmpty() -> {
                                                        val opts = state.toolOptions
                                                        val hardness = when (tool) {
                                                            EditorTool.SOFT_BRUSH -> 0.15f
                                                            EditorTool.PENCIL -> 1f
                                                            else -> opts.brushHardness
                                                        }
                                                        val strokeWidth = if (tool == EditorTool.PENCIL) {
                                                            min(opts.brushSize, 10f).coerceAtLeast(3f)
                                                        } else opts.brushSize
                                                        viewModel.commitStroke(
                                                            DrawStroke(
                                                                points = liveStroke.map { StrokePoint(it.x, it.y) },
                                                                colorArgb = opts.brushColorArgb,
                                                                width = strokeWidth,
                                                                opacity = opts.brushOpacity,
                                                                hardness = hardness,
                                                                isEraser = tool == EditorTool.ERASER,
                                                                isMaskStroke = tool == EditorTool.MASK_BRUSH,
                                                                maskReveal = opts.maskRevealMode,
                                                            )
                                                        )
                                                    }
                                                    tool == EditorTool.LASSO && liveStroke.size >= 3 -> {
                                                        viewModel.setSelection(
                                                            SelectionState(
                                                                kind = SelectionKind.LASSO,
                                                                lassoPoints = liveStroke.map { StrokePoint(it.x, it.y) },
                                                            )
                                                        )
                                                    }
                                                    isRectSelect && liveDragStart != null && liveDragEnd != null -> {
                                                        val s = liveDragStart!!
                                                        val e = liveDragEnd!!
                                                        viewModel.setSelection(
                                                            SelectionState(
                                                                kind = if (tool == EditorTool.ELLIPSE_SELECT) SelectionKind.ELLIPSE else SelectionKind.RECT,
                                                                left = min(s.x, e.x),
                                                                top = min(s.y, e.y),
                                                                right = max(s.x, e.x),
                                                                bottom = max(s.y, e.y),
                                                            )
                                                        )
                                                    }
                                                    tool == EditorTool.BUCKET -> viewModel.applyBucketFillAt(endDoc.x, endDoc.y)
                                                    tool == EditorTool.EYEDROPPER -> viewModel.pickColorAt(endDoc.x, endDoc.y)
                                                    tool == EditorTool.MAGIC_WAND -> viewModel.applyMagicWandAt(endDoc.x, endDoc.y)
                                                    tool == EditorTool.GRADIENT -> viewModel.applyGradientToLayer(isRadial = false)
                                                    tool == EditorTool.MOVE -> {
                                                        viewModel.moveSelectedLayerBy(0f, 0f, finish = true)
                                                    }
                                                }
                                            }
                                            liveStroke.clear()
                                            liveDragStart = null
                                            liveDragEnd = null
                                            break
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = with(density) { displayW.toDp() },
                                    height = with(density) { displayH.toDp() },
                                )
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = panX
                                    translationY = panY
                                    rotationZ = canvasRot
                                }
                                .border(1.dp, StudioBorder.copy(alpha = 0.9f)),
                        ) {
                            state.renderedPreview?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Canvas preview",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Selected Layer bounding box + live stroke/selection overlays
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sx = size.width / doc.width.toFloat()
                                val sy = size.height / doc.height.toFloat()

                                // Selected layer handle box in Move mode
                                if (!state.previewMode && state.activeTool == EditorTool.MOVE) {
                                    doc.selectedLayer?.takeIf { it.type != LayerType.BACKGROUND && it.type != LayerType.ADJUSTMENT && it.visible }?.let { l ->
                                        val left = l.x * sx
                                        val top = l.y * sy
                                        val w = l.width * sx
                                        val h = l.height * sy
                                        drawRect(
                                            color = StudioPrimary,
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = Stroke(width = 2f / zoom),
                                        )
                                        val hr = 6f / zoom
                                        listOf(
                                            Offset(left, top),
                                            Offset(left + w, top),
                                            Offset(left, top + h),
                                            Offset(left + w, top + h),
                                        ).forEach { corner ->
                                            drawCircle(Color.White, radius = hr, center = corner)
                                            drawCircle(StudioPrimary, radius = hr, center = corner, style = Stroke(width = 2f / zoom))
                                        }
                                    }
                                }

                                // Live brush stroke preview
                                if (liveStroke.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(liveStroke.first().x * sx, liveStroke.first().y * sy)
                                        liveStroke.drop(1).forEach { lineTo(it.x * sx, it.y * sy) }
                                    }
                                    val strokeColor = when (state.activeTool) {
                                        EditorTool.ERASER -> Color.White.copy(alpha = 0.7f)
                                        EditorTool.MASK_BRUSH -> if (state.toolOptions.maskRevealMode) Color(0xFF2DD4BF) else Color(0xFFEE3FB3)
                                        EditorTool.LASSO -> StudioPrimary
                                        else -> Color(state.toolOptions.brushColorArgb).copy(alpha = state.toolOptions.brushOpacity)
                                    }
                                    drawPath(
                                        path = path,
                                        color = strokeColor,
                                        style = Stroke(
                                            width = if (state.activeTool == EditorTool.LASSO) 3f / zoom else state.toolOptions.brushSize * sx,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }

                                // Live rect/ellipse/crop drag preview
                                if (liveDragStart != null && liveDragEnd != null) {
                                    val s = liveDragStart!!
                                    val e = liveDragEnd!!
                                    val l = min(s.x, e.x) * sx
                                    val t = min(s.y, e.y) * sy
                                    val w = abs(e.x - s.x) * sx
                                    val h = abs(e.y - s.y) * sy
                                    drawRect(
                                        color = StudioPrimary.copy(alpha = 0.16f),
                                        topLeft = Offset(l, t),
                                        size = Size(w, h),
                                    )
                                    drawRect(
                                        color = Color.White,
                                        topLeft = Offset(l, t),
                                        size = Size(w, h),
                                        style = Stroke(width = 2.5f / zoom),
                                    )
                                }
                            }
                        }

                        if (state.isRendering) {
                            CircularProgressIndicator(
                                color = StudioPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                                    .size(20.dp),
                            )
                        }

                        // Compact floating Zoom & Canvas info controls
                        if (!state.previewMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(StudioSurface.copy(alpha = 0.88f))
                                    .border(1.dp, StudioBorder, RoundedCornerShape(99.dp))
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { zoom = (zoom * 0.8f).coerceAtLeast(0.35f) }) {
                                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = StudioText, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "${(zoom * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioText,
                                )
                                IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(6f) }) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = StudioText, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { zoom = 1f; panX = 0f; panY = 0f; canvasRot = 0f }) {
                                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Fit screen", tint = StudioPrimary, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Active tool pill readout
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(StudioSurface.copy(alpha = 0.88f))
                                    .border(1.dp, StudioBorder, RoundedCornerShape(99.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "${state.activeTool.label}  ·  ${doc.width}×${doc.height}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioMutedText,
                                )
                            }
                        }
                    }
                }

                // Side Inspector Panel on Wide/Tablet screens
                if (isWideLayout && !state.previewMode && state.activePanel != EditorPanel.NONE) {
                    Surface(
                        color = StudioSecondaryBg,
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .border(width = 1.dp, color = StudioBorder),
                    ) {
                        EditorPanelContent(
                            panel = state.activePanel,
                            state = state,
                            viewModel = viewModel,
                            onImportImageLayer = onImportImageLayer,
                            onImportFont = onImportFont,
                            onClose = { viewModel.setActivePanel(EditorPanel.NONE) },
                        )
                    }
                }
            }

            // Expandable Bottom Panel on Mobile Phones
            if (!isWideLayout && !state.previewMode && state.activePanel != EditorPanel.NONE) {
                Surface(
                    color = StudioSecondaryBg,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(316.dp)
                        .border(1.dp, StudioBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                ) {
                    EditorPanelContent(
                        panel = state.activePanel,
                        state = state,
                        viewModel = viewModel,
                        onImportImageLayer = onImportImageLayer,
                        onImportFont = onImportFont,
                        onClose = { viewModel.setActivePanel(EditorPanel.NONE) },
                    )
                }
            }

            // Contextual Tool Options Bar
            if (!state.previewMode && state.activePanel == EditorPanel.NONE) {
                ContextualToolBar(state = state, viewModel = viewModel)
            }

            // Bottom Studio Toolbar
            if (!state.previewMode) {
                EditorBottomToolbar(
                    activePanel = state.activePanel,
                    onSelectPanel = { viewModel.setActivePanel(it) },
                    onAddImage = onImportImageLayer,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                )
            }
        }
    }

    if (renameOpen) {
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            containerColor = StudioSurface,
            title = { Text("Rename Project", color = StudioText) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameCurrentDocument(renameText)
                        renameOpen = false
                    }
                ) { Text("Save", color = StudioPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { renameOpen = false }) { Text("Cancel", color = StudioMutedText) }
            },
        )
    }
}

@Composable
private fun EditorTopBar(
    projectName: String,
    autoSaveLabel: String,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onRenameClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPreview: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSecondaryBg)
            .border(width = 0.5.dp, color = StudioBorder)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = StudioText)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onRenameClick)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = projectName,
                style = MaterialTheme.typography.titleSmall,
                color = StudioText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = autoSaveLabel,
                style = MaterialTheme.typography.labelSmall,
                color = StudioMutedText,
            )
        }
        IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("editor_undo_btn")) {
            Icon(
                Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) StudioText else StudioMutedText.copy(alpha = 0.35f),
            )
        }
        IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("editor_redo_btn")) {
            Icon(
                Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) StudioText else StudioMutedText.copy(alpha = 0.35f),
            )
        }
        IconButton(onClick = onPreview, modifier = Modifier.testTag("editor_preview_btn")) {
            Icon(Icons.Rounded.Visibility, contentDescription = "Preview", tint = StudioText)
        }
        Box(
            modifier = Modifier
                .padding(end = 6.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(studioGradientBrush())
                .clickable(onClick = onExport)
                .padding(horizontal = 12.dp)
                .testTag("editor_export_btn"),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, contentDescription = "Export", tint = StudioText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export", style = MaterialTheme.typography.labelLarge, color = StudioText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ContextualToolBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val tool = state.activeTool
    val opts = state.toolOptions
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(width = 0.5.dp, color = StudioBorder)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (tool) {
            EditorTool.BRUSH, EditorTool.PENCIL, EditorTool.SOFT_BRUSH, EditorTool.ERASER, EditorTool.MASK_BRUSH -> {
                if (tool == EditorTool.MASK_BRUSH) {
                    FilterChip(
                        selected = !opts.maskRevealMode,
                        onClick = { viewModel.updateToolOptions { it.copy(maskRevealMode = false) } },
                        label = { Text("Hide") },
                    )
                    FilterChip(
                        selected = opts.maskRevealMode,
                        onClick = { viewModel.updateToolOptions { it.copy(maskRevealMode = true) } },
                        label = { Text("Reveal") },
                    )
                } else if (tool != EditorTool.ERASER) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(opts.brushColorArgb))
                            .border(2.dp, Color.White, CircleShape)
                            .clickable { viewModel.setActivePanel(EditorPanel.COLORS) }
                    )
                }
                Text("Size ${opts.brushSize.toInt()}", style = MaterialTheme.typography.labelSmall, color = StudioMutedText)
                Slider(
                    value = opts.brushSize,
                    onValueChange = { s -> viewModel.updateToolOptions { it.copy(brushSize = s) } },
                    valueRange = 4f..110f,
                    colors = SliderDefaults.colors(thumbColor = StudioText, activeTrackColor = StudioPrimary),
                    modifier = Modifier.weight(1f).height(28.dp),
                )
            }

            EditorTool.CROP -> {
                Text("Drag area to crop", style = MaterialTheme.typography.bodySmall, color = StudioMutedText, modifier = Modifier.weight(1f))
                if (state.selection.isActive) {
                    TextButton(onClick = { viewModel.clearSelection() }) {
                        Text("Clear", color = StudioMutedText)
                    }
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioPrimary)
                            .clickable { viewModel.applyCropToSelection() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Apply Crop", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }

            EditorTool.RECT_SELECT, EditorTool.ELLIPSE_SELECT, EditorTool.LASSO, EditorTool.MAGIC_WAND -> {
                Text(
                    if (state.selection.isActive) "Selection active" else "Drag on canvas to select",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioMutedText,
                    modifier = Modifier.weight(1f),
                )
                if (state.selection.isActive) {
                    TextButton(onClick = { viewModel.invertSelection() }) { Text("Invert", color = StudioPrimary) }
                    TextButton(onClick = { viewModel.expandSelection(24f) }) { Text("Expand", color = StudioPrimary) }
                    TextButton(onClick = { viewModel.clearSelection() }) { Text("Clear", color = StudioMutedText) }
                }
            }

            EditorTool.GRADIENT -> {
                Text("Tap canvas or apply:", style = MaterialTheme.typography.bodySmall, color = StudioMutedText, modifier = Modifier.weight(1f))
                FilterChip(
                    selected = false,
                    onClick = { viewModel.applyGradientToLayer(false) },
                    label = { Text("Linear") },
                )
                FilterChip(
                    selected = false,
                    onClick = { viewModel.applyGradientToLayer(true) },
                    label = { Text("Radial") },
                )
            }

            EditorTool.MOVE -> {
                Text(
                    text = state.document?.selectedLayer?.let { "Layer: ${it.name}" } ?: "Select a layer",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { viewModel.scaleSelectedLayer(0.88f) }) { Text("− Size", color = StudioPrimary) }
                TextButton(onClick = { viewModel.scaleSelectedLayer(1.12f) }) { Text("+ Size", color = StudioPrimary) }
            }

            else -> {
                Text(
                    text = "Tap canvas to use ${tool.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioMutedText,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EditorBottomToolbar(
    activePanel: EditorPanel,
    onSelectPanel: (EditorPanel) -> Unit,
    onAddImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSecondaryBg)
            .border(width = 0.5.dp, color = StudioBorder)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { ToolbarBtn("Tools", Icons.Rounded.Brush, activePanel == EditorPanel.TOOLS) { onSelectPanel(EditorPanel.TOOLS) } }
        item { ToolbarBtn("Layers", Icons.Rounded.Layers, activePanel == EditorPanel.LAYERS) { onSelectPanel(EditorPanel.LAYERS) } }
        item { ToolbarBtn("Text", Icons.Rounded.TextFields, activePanel == EditorPanel.TEXT) { onSelectPanel(EditorPanel.TEXT) } }
        item { ToolbarBtn("Shapes", Icons.Rounded.Category, activePanel == EditorPanel.SHAPES) { onSelectPanel(EditorPanel.SHAPES) } }
        item { ToolbarBtn("Image", Icons.Rounded.Image, false, onAddImage) }
        item { ToolbarBtn("Adjust", Icons.Rounded.Tune, activePanel == EditorPanel.ADJUSTMENTS) { onSelectPanel(EditorPanel.ADJUSTMENTS) } }
        item { ToolbarBtn("Filters", Icons.Rounded.FilterBAndW, activePanel == EditorPanel.FILTERS) { onSelectPanel(EditorPanel.FILTERS) } }
        item { ToolbarBtn("Props", Icons.Rounded.AutoFixHigh, activePanel == EditorPanel.PROPERTIES) { onSelectPanel(EditorPanel.PROPERTIES) } }
        item { ToolbarBtn("Colors", Icons.Rounded.Palette, activePanel == EditorPanel.COLORS) { onSelectPanel(EditorPanel.COLORS) } }
        item { ToolbarBtn("History", Icons.Rounded.History, activePanel == EditorPanel.HISTORY) { onSelectPanel(EditorPanel.HISTORY) } }
    }
}

@Composable
private fun ToolbarBtn(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) StudioPrimary.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag("editor_tab_${label.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) StudioPrimary else StudioMutedText,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) StudioText else StudioMutedText,
            maxLines = 1,
        )
    }
}

@Composable
private fun EditorPanelContent(
    panel: EditorPanel,
    state: StudioUiState,
    viewModel: StudioViewModel,
    onImportImageLayer: () -> Unit,
    onImportFont: () -> Unit,
    onClose: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (panel) {
                    EditorPanel.TOOLS -> "Studio Tools"
                    EditorPanel.LAYERS -> "Layers"
                    EditorPanel.PROPERTIES -> "Transform & Properties"
                    EditorPanel.ADJUSTMENTS -> "Color Adjustments"
                    EditorPanel.FILTERS -> "Filters & Effects"
                    EditorPanel.TEXT -> "Typography"
                    EditorPanel.SHAPES -> "Shapes"
                    EditorPanel.COLORS -> "Color & Gradient"
                    EditorPanel.HISTORY -> "History Timeline"
                    EditorPanel.NONE -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                color = StudioText,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close panel", tint = StudioMutedText)
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (panel) {
                EditorPanel.TOOLS -> ToolsPanel(state, viewModel)
                EditorPanel.LAYERS -> LayersPanel(state, viewModel, onImportImageLayer)
                EditorPanel.PROPERTIES -> PropertiesPanel(state, viewModel)
                EditorPanel.ADJUSTMENTS -> AdjustmentsPanel(state, viewModel)
                EditorPanel.FILTERS -> FiltersPanel(state, viewModel)
                EditorPanel.TEXT -> TypographyPanel(state, viewModel, onImportFont)
                EditorPanel.SHAPES -> ShapesPanel(state, viewModel)
                EditorPanel.COLORS -> ColorsPanel(state, viewModel)
                EditorPanel.HISTORY -> HistoryPanel(state, viewModel)
                EditorPanel.NONE -> Unit
            }
        }
    }
}
