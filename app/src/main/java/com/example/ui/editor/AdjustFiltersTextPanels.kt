package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AdjustmentParams
import com.example.engine.EditorTool
import com.example.engine.FilterParams
import com.example.engine.LayerType
import com.example.engine.ShapeKind
import com.example.engine.StudioTextAlign
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.StudioSwatchPalette
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText

@Composable
fun ToolsPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        items(EditorTool.entries) { tool ->
            val active = state.activeTool == tool
            Column(
                modifier = Modifier
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) StudioPrimary.copy(alpha = 0.22f) else StudioSurface)
                    .border(1.dp, if (active) StudioPrimary else StudioBorder, RoundedCornerShape(12.dp))
                    .clickable { viewModel.selectTool(tool) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = toolIcon(tool),
                    contentDescription = tool.label,
                    tint = if (active) StudioPrimary else StudioText,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(tool.label, style = MaterialTheme.typography.labelSmall, color = if (active) StudioText else StudioMutedText, maxLines = 1)
            }
        }
    }
}

private fun toolIcon(tool: EditorTool): ImageVector = when (tool) {
    EditorTool.MOVE -> Icons.Rounded.OpenWith
    EditorTool.RECT_SELECT -> Icons.Rounded.SelectAll
    EditorTool.ELLIPSE_SELECT -> Icons.Rounded.RadioButtonUnchecked
    EditorTool.LASSO -> Icons.Rounded.Gesture
    EditorTool.MAGIC_WAND -> Icons.Rounded.AutoFixHigh
    EditorTool.CROP -> Icons.Rounded.Crop
    EditorTool.BRUSH, EditorTool.SOFT_BRUSH, EditorTool.MASK_BRUSH -> Icons.Rounded.Brush
    EditorTool.PENCIL -> Icons.Rounded.Edit
    EditorTool.ERASER -> Icons.Rounded.Rectangle
    EditorTool.GRADIENT -> Icons.Rounded.Gradient
    EditorTool.BUCKET -> Icons.Rounded.FormatColorFill
    EditorTool.SHAPE -> Icons.Rounded.Rectangle
    EditorTool.TEXT -> Icons.Rounded.TextFields
    EditorTool.EYEDROPPER -> Icons.Rounded.Colorize
}

@Composable
fun AdjustmentsPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val layer = state.document?.selectedLayer ?: return
    val adj = layer.adjustments

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { viewModel.addLayer(LayerType.ADJUSTMENT) }) {
                Text("+ Adjustment Layer", color = StudioPrimary)
            }
            TextButton(onClick = { viewModel.updateLayerAdjustments(AdjustmentParams(), commit = true) }) {
                Text("Reset All", color = StudioMutedText)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(adj.blackAndWhite, { viewModel.updateLayerAdjustments(adj.copy(blackAndWhite = !adj.blackAndWhite), true) }, { Text("B&W") }) }
            item { FilterChip(adj.grayscale, { viewModel.updateLayerAdjustments(adj.copy(grayscale = !adj.grayscale), true) }, { Text("Grayscale") }) }
            item { FilterChip(adj.invert, { viewModel.updateLayerAdjustments(adj.copy(invert = !adj.invert), true) }, { Text("Invert") }) }
            item { FilterChip(adj.posterizeLevels > 0, { viewModel.updateLayerAdjustments(adj.copy(posterizeLevels = if (adj.posterizeLevels > 0) 0 else 5), true) }, { Text("Posterize") }) }
            item { FilterChip(adj.thresholdLevel > 0, { viewModel.updateLayerAdjustments(adj.copy(thresholdLevel = if (adj.thresholdLevel > 0) 0 else 128), true) }, { Text("Threshold") }) }
        }
        StudioSliderRow("Brightness", adj.brightness, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(brightness = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Contrast", adj.contrast, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(contrast = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Exposure", adj.exposure, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(exposure = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Saturation", adj.saturation, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(saturation = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Vibrance", adj.vibrance, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(vibrance = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Temperature", adj.temperature, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(temperature = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Tint", adj.tint, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(tint = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Hue Rotate", adj.hue, -180f..180f, { viewModel.updateLayerAdjustments(adj.copy(hue = it), false) }, { viewModel.updateLayerAdjustments(adj, true) }, { "${it.toInt()}°" })
        StudioSliderRow("Gamma", adj.gamma, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(gamma = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Highlights", adj.highlights, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(highlights = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        StudioSliderRow("Shadows", adj.shadows, -100f..100f, { viewModel.updateLayerAdjustments(adj.copy(shadows = it), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        if (adj.posterizeLevels > 0) {
            StudioSliderRow("Posterize Levels", adj.posterizeLevels.toFloat(), 2f..16f, { viewModel.updateLayerAdjustments(adj.copy(posterizeLevels = it.toInt()), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        }
        if (adj.thresholdLevel > 0) {
            StudioSliderRow("Threshold Cutoff", adj.thresholdLevel.toFloat(), 1f..255f, { viewModel.updateLayerAdjustments(adj.copy(thresholdLevel = it.toInt()), false) }, { viewModel.updateLayerAdjustments(adj, true) })
        }
    }
}

@Composable
fun FiltersPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val layer = state.document?.selectedLayer ?: return
    val filt = layer.filters

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(false, { viewModel.updateLayerFilters(FilterParams(vintage = 75f, vignette = 35f, grain = 20f), true) }, { Text("Vintage") })
            FilterChip(false, { viewModel.updateLayerFilters(FilterParams(cinematic = 80f, vignette = 40f), true) }, { Text("Cinematic") })
            FilterChip(false, { viewModel.updateLayerFilters(FilterParams(glow = 55f, vignette = 25f), true) }, { Text("Dreamy") })
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { viewModel.updateLayerFilters(FilterParams(), true) }) { Text("Reset", color = StudioMutedText) }
        }
        StudioSliderRow("Gaussian Blur", filt.gaussianBlur, 0f..20f, { viewModel.updateLayerFilters(filt.copy(gaussianBlur = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Motion Blur", filt.motionBlur, 0f..20f, { viewModel.updateLayerFilters(filt.copy(motionBlur = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Sharpen", filt.sharpen, 0f..100f, { viewModel.updateLayerFilters(filt.copy(sharpen = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Glow", filt.glow, 0f..100f, { viewModel.updateLayerFilters(filt.copy(glow = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Vignette", filt.vignette, 0f..100f, { viewModel.updateLayerFilters(filt.copy(vignette = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Film Grain", filt.grain, 0f..100f, { viewModel.updateLayerFilters(filt.copy(grain = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Noise", filt.noise, 0f..100f, { viewModel.updateLayerFilters(filt.copy(noise = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Pixelate", filt.pixelate, 0f..28f, { viewModel.updateLayerFilters(filt.copy(pixelate = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Emboss", filt.emboss, 0f..100f, { viewModel.updateLayerFilters(filt.copy(emboss = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Vintage Grade", filt.vintage, 0f..100f, { viewModel.updateLayerFilters(filt.copy(vintage = it), false) }, { viewModel.updateLayerFilters(filt, true) })
        StudioSliderRow("Cinematic Grade", filt.cinematic, 0f..100f, { viewModel.updateLayerFilters(filt.copy(cinematic = it), false) }, { viewModel.updateLayerFilters(filt, true) })
    }
}

@Composable
fun TypographyPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onImportFont: () -> Unit,
) {
    val selected = state.document?.selectedLayer
    val tp = selected?.text

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (tp == null) {
            Text("No text layer selected", style = MaterialTheme.typography.bodyMedium, color = StudioMutedText)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioPrimary)
                    .clickable { viewModel.addLayer(LayerType.TEXT) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Add Text Layer", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
            return@Column
        }

        OutlinedTextField(
            value = tp.text,
            onValueChange = { str -> viewModel.updateSelectedLayer("Edit Text", false) { it.copy(text = tp.copy(text = str)) } },
            label = { Text("Text Content") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(tp.isBold, { viewModel.updateSelectedLayer("Bold") { it.copy(text = tp.copy(isBold = !tp.isBold)) } }, { Icon(Icons.Rounded.FormatBold, contentDescription = "Bold") })
            FilterChip(tp.isItalic, { viewModel.updateSelectedLayer("Italic") { it.copy(text = tp.copy(isItalic = !tp.isItalic)) } }, { Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic") })
            FilterChip(tp.isVertical, { viewModel.updateSelectedLayer("Vertical Text") { it.copy(text = tp.copy(isVertical = !tp.isVertical)) } }, { Text("Vertical") })
            FilterChip(tp.align == StudioTextAlign.LEFT, { viewModel.updateSelectedLayer("Align Left") { it.copy(text = tp.copy(align = StudioTextAlign.LEFT)) } }, { Icon(Icons.Rounded.FormatAlignLeft, contentDescription = "Left") })
            FilterChip(tp.align == StudioTextAlign.CENTER, { viewModel.updateSelectedLayer("Align Center") { it.copy(text = tp.copy(align = StudioTextAlign.CENTER)) } }, { Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Center") })
            FilterChip(tp.align == StudioTextAlign.RIGHT, { viewModel.updateSelectedLayer("Align Right") { it.copy(text = tp.copy(align = StudioTextAlign.RIGHT)) } }, { Icon(Icons.Rounded.FormatAlignRight, contentDescription = "Right") })
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Font Family", style = MaterialTheme.typography.labelLarge, color = StudioMutedText, modifier = Modifier.weight(1f))
            TextButton(onClick = onImportFont) {
                Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioPrimary)
                Spacer(Modifier.width(4.dp))
                Text("Import TTF/OTF", color = StudioPrimary)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.fonts, key = { it.key }) { font ->
                FilterChip(
                    selected = tp.fontKey == font.key,
                    onClick = { viewModel.updateSelectedLayer("Font: ${font.displayName}") { it.copy(text = tp.copy(fontKey = font.key)) } },
                    label = { Text(font.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioPrimary.copy(alpha = 0.25f), selectedLabelColor = StudioText),
                )
            }
        }

        Text("Color", style = MaterialTheme.typography.labelLarge, color = StudioMutedText)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioSwatchPalette) { c ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(if (tp.colorArgb == c) 2.5.dp else 1.dp, if (tp.colorArgb == c) StudioPrimary else StudioBorder, CircleShape)
                        .clickable { viewModel.updateSelectedLayer("Text Color") { it.copy(text = tp.copy(colorArgb = c)) } }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Gradient Text Fill", style = MaterialTheme.typography.bodyMedium, color = StudioText, modifier = Modifier.weight(1f))
            Switch(tp.useGradient, { on -> viewModel.updateSelectedLayer("Gradient Text") { it.copy(text = tp.copy(useGradient = on)) } })
        }

        StudioSliderRow("Font Size", tp.fontSize, 16f..180f, { viewModel.updateSelectedLayer("Font Size", false) { l -> l.copy(text = tp.copy(fontSize = it)) } }, { viewModel.updateSelectedLayer("Font Size", true) { it } })
        StudioSliderRow("Letter Spacing", tp.letterSpacing, -4f..24f, { viewModel.updateSelectedLayer("Spacing", false) { l -> l.copy(text = tp.copy(letterSpacing = it)) } }, { viewModel.updateSelectedLayer("Spacing", true) { it } })
        StudioSliderRow("Curved Text Arc", tp.curveAngle, -140f..140f, { viewModel.updateSelectedLayer("Curve Text", false) { l -> l.copy(text = tp.copy(curveAngle = it)) } }, { viewModel.updateSelectedLayer("Curve Text", true) { it } }, { "${it.toInt()}°" })
        StudioSliderRow("Outline Stroke", tp.strokeWidth, 0f..18f, { viewModel.updateSelectedLayer("Stroke", false) { l -> l.copy(text = tp.copy(strokeWidth = it)) } }, { viewModel.updateSelectedLayer("Stroke", true) { it } })
        StudioSliderRow("Text Shadow", tp.shadowRadius, 0f..40f, { viewModel.updateSelectedLayer("Shadow", false) { l -> l.copy(text = tp.copy(shadowRadius = it)) } }, { viewModel.updateSelectedLayer("Shadow", true) { it } })
    }
}

@Composable
fun ShapesPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Tap to add a vector shape layer", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShapeKind.entries.take(4).forEach { kind ->
                ShapeChip(kind, modifier = Modifier.weight(1f)) { viewModel.addShapeLayer(kind) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShapeKind.entries.drop(4).forEach { kind ->
                ShapeChip(kind, modifier = Modifier.weight(1f)) { viewModel.addShapeLayer(kind) }
            }
        }
        state.document?.selectedLayer?.shape?.let { sh ->
            Text("Selected Shape Style", style = MaterialTheme.typography.labelLarge, color = StudioPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioSwatchPalette) { c ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (sh.fillArgb == c) 2.5.dp else 1.dp, if (sh.fillArgb == c) StudioPrimary else StudioBorder, CircleShape)
                            .clickable { viewModel.updateSelectedLayer("Shape Color") { it.copy(shape = sh.copy(fillArgb = c)) } }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Gradient Fill", style = MaterialTheme.typography.bodyMedium, color = StudioText, modifier = Modifier.weight(1f))
                Switch(sh.useGradient, { on -> viewModel.updateSelectedLayer("Shape Gradient") { it.copy(shape = sh.copy(useGradient = on)) } })
            }
            StudioSliderRow("Stroke Width", sh.strokeWidth, 0f..28f, { viewModel.updateSelectedLayer("Stroke", false) { l -> l.copy(shape = sh.copy(strokeWidth = it)) } }, { viewModel.updateSelectedLayer("Stroke", true) { it } })
            if (sh.kind == ShapeKind.ROUNDED_RECT) {
                StudioSliderRow("Corner Radius", sh.cornerRadius, 0f..140f, { viewModel.updateSelectedLayer("Corners", false) { l -> l.copy(shape = sh.copy(cornerRadius = it)) } }, { viewModel.updateSelectedLayer("Corners", true) { it } })
            }
            if (sh.kind == ShapeKind.POLYGON) {
                StudioSliderRow("Polygon Sides", sh.polygonSides.toFloat(), 3f..12f, { viewModel.updateSelectedLayer("Sides", false) { l -> l.copy(shape = sh.copy(polygonSides = it.toInt())) } }, { viewModel.updateSelectedLayer("Sides", true) { it } })
            }
        }
    }
}

@Composable
private fun ShapeChip(kind: ShapeKind, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(kind.label, style = MaterialTheme.typography.labelSmall, color = StudioText, maxLines = 1)
    }
}

@Composable
fun ColorsPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val opts = state.toolOptions
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Primary Brush / Fill Color", style = MaterialTheme.typography.labelLarge, color = StudioPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioSwatchPalette) { c ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(if (opts.brushColorArgb == c) 3.dp else 1.dp, if (opts.brushColorArgb == c) Color.White else StudioBorder, CircleShape)
                        .clickable { viewModel.updateToolOptions { it.copy(brushColorArgb = c) } }
                )
            }
        }
        Text("Secondary Gradient Stop", style = MaterialTheme.typography.labelLarge, color = StudioMutedText)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioSwatchPalette) { c ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(if (opts.secondaryColorArgb == c) 2.5.dp else 1.dp, if (opts.secondaryColorArgb == c) StudioPrimary else StudioBorder, CircleShape)
                        .clickable { viewModel.updateToolOptions { it.copy(secondaryColorArgb = c) } }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(false, { viewModel.applyGradientToLayer(false) }, { Text("Apply Linear Gradient") })
            FilterChip(false, { viewModel.applyGradientToLayer(true) }, { Text("Apply Radial") })
        }
        StudioSliderRow(
            label = "Brush Opacity",
            value = opts.brushOpacity * 100f,
            valueRange = 10f..100f,
            onValueChange = { viewModel.updateToolOptions { o -> o.copy(brushOpacity = it / 100f) } },
            valueFormatter = { "${it.toInt()}%" },
        )
        StudioSliderRow(
            label = "Brush Hardness",
            value = opts.brushHardness * 100f,
            valueRange = 5f..100f,
            onValueChange = { viewModel.updateToolOptions { o -> o.copy(brushHardness = it / 100f) } },
            valueFormatter = { "${it.toInt()}%" },
        )
    }
}
