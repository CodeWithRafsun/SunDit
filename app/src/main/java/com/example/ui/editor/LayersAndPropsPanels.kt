package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.EditorTool
import com.example.engine.LayerBlendMode
import com.example.engine.LayerType
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.StudioSwatchPalette
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText

@Composable
fun LayersPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onImportImageLayer: () -> Unit,
) {
    val doc = state.document ?: return
    val selected = doc.selectedLayer

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        // Quick Add Layer strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { AddLayerPill("Image") { onImportImageLayer() } }
            item { AddLayerPill("Text") { viewModel.addLayer(LayerType.TEXT) } }
            item { AddLayerPill("Shape") { viewModel.addLayer(LayerType.SHAPE) } }
            item { AddLayerPill("Paint") { viewModel.addLayer(LayerType.DRAWING) } }
            item { AddLayerPill("Adjust") { viewModel.addLayer(LayerType.ADJUSTMENT) } }
            item { AddLayerPill("Group") { viewModel.addLayer(LayerType.GROUP) } }
        }

        // Selected layer blend & opacity controls
        if (selected != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    StudioSliderRow(
                        label = "Opacity",
                        value = selected.opacity * 100f,
                        valueRange = 0f..100f,
                        onValueChange = { viewModel.updateSelectedLayer("Opacity", recordHistory = false) { l -> l.copy(opacity = it / 100f) } },
                        onValueChangeFinished = { viewModel.updateSelectedLayer("Opacity", recordHistory = true) { it } },
                        valueFormatter = { "${it.toInt()}%" },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    StudioSliderRow(
                        label = "Fill",
                        value = selected.fillOpacity * 100f,
                        valueRange = 0f..100f,
                        onValueChange = { viewModel.updateSelectedLayer("Fill", recordHistory = false) { l -> l.copy(fillOpacity = it / 100f) } },
                        onValueChangeFinished = { viewModel.updateSelectedLayer("Fill", recordHistory = true) { it } },
                        valueFormatter = { "${it.toInt()}%" },
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LayerBlendMode.entries) { mode ->
                    FilterChip(
                        selected = selected.blendMode == mode,
                        onClick = { viewModel.updateSelectedLayer("Blend: ${mode.label}") { it.copy(blendMode = mode) } },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioPrimary.copy(alpha = 0.25f),
                            selectedLabelColor = StudioText,
                            labelColor = StudioMutedText,
                        ),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selected.hasMask,
                    onClick = { viewModel.toggleLayerMask() },
                    label = { Text(if (selected.hasMask) "Mask On" else "Add Mask") },
                )
                if (selected.hasMask) {
                    FilterChip(
                        selected = selected.maskInverted,
                        onClick = { viewModel.invertLayerMask() },
                        label = { Text("Invert") },
                    )
                    FilterChip(
                        selected = state.activeTool == EditorTool.MASK_BRUSH,
                        onClick = { viewModel.selectTool(EditorTool.MASK_BRUSH) },
                        label = { Text("Paint Mask") },
                        leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    )
                }
                TextButton(onClick = { viewModel.flattenImage() }) {
                    Icon(Icons.Rounded.LayersClear, contentDescription = null, tint = StudioMutedText, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Flatten", color = StudioMutedText, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Layer stack (top-most shown first)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp),
        ) {
            items(doc.layers.reversed(), key = { it.id }) { layer ->
                val isSelected = layer.id == doc.selectedLayerId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) StudioPrimary.copy(alpha = 0.16f) else StudioSurface)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) StudioPrimary else StudioBorder,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { viewModel.selectLayer(layer.id) }
                        .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.toggleLayerVisibility(layer.id) }) {
                        Icon(
                            if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle visibility",
                            tint = if (layer.visible) StudioPrimary else StudioMutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            layer.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (layer.visible) StudioText else StudioMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${layer.type.label} · ${layer.blendMode.label} · ${(layer.opacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioMutedText,
                            maxLines = 1,
                        )
                    }
                    if (isSelected) {
                        IconButton(onClick = { viewModel.moveLayerOrder(layer.id, moveUp = true) }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = StudioText, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { viewModel.moveLayerOrder(layer.id, moveUp = false) }) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = StudioText, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { viewModel.duplicateLayer(layer.id) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = StudioText, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { viewModel.mergeLayerDown(layer.id) }) {
                            Icon(Icons.Rounded.Merge, contentDescription = "Merge down", tint = StudioText, modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(onClick = { viewModel.toggleLayerLock(layer.id) }) {
                        Icon(
                            if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = "Toggle lock",
                            tint = if (layer.locked) StudioAccent else StudioMutedText,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    if (isSelected && doc.layers.size > 1) {
                        IconButton(onClick = { viewModel.deleteLayer(layer.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete layer", tint = StudioError, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLayerPill(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = StudioPrimary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = StudioText)
    }
}

@Composable
fun PropertiesPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val doc = state.document ?: return
    val layer = doc.selectedLayer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (layer != null && layer.type != LayerType.BACKGROUND) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = layer.flipH,
                    onClick = { viewModel.updateSelectedLayer("Flip Horizontal") { it.copy(flipH = !it.flipH) } },
                    label = { Text("Flip H") },
                    leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = layer.flipV,
                    onClick = { viewModel.updateSelectedLayer("Flip Vertical") { it.copy(flipV = !it.flipV) } },
                    label = { Text("Flip V") },
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        viewModel.updateSelectedLayer("Reset Transform") {
                            it.copy(rotation = 0f, scaleX = 1f, scaleY = 1f, flipH = false, flipV = false, skewX = 0f, skewY = 0f)
                        }
                    },
                    label = { Text("Reset") },
                )
            }

            StudioSliderRow(
                label = "Rotation",
                value = layer.rotation,
                valueRange = -180f..180f,
                onValueChange = { viewModel.updateSelectedLayer("Rotate", false) { l -> l.copy(rotation = it) } },
                onValueChangeFinished = { viewModel.updateSelectedLayer("Rotate", true) { it } },
                valueFormatter = { "${it.toInt()}°" },
            )
            StudioSliderRow(
                label = "Scale",
                value = layer.scaleX * 100f,
                valueRange = 20f..250f,
                onValueChange = { v ->
                    val s = v / 100f
                    viewModel.updateSelectedLayer("Scale", false) { l -> l.copy(scaleX = s, scaleY = s) }
                },
                onValueChangeFinished = { viewModel.updateSelectedLayer("Scale", true) { it } },
                valueFormatter = { "${it.toInt()}%" },
            )
            StudioSliderRow(
                label = "Skew X",
                value = layer.skewX,
                valueRange = -0.8f..0.8f,
                onValueChange = { viewModel.updateSelectedLayer("Skew X", false) { l -> l.copy(skewX = it) } },
                onValueChangeFinished = { viewModel.updateSelectedLayer("Skew X", true) { it } },
                valueFormatter = { String.format("%.2f", it) },
            )
            StudioSliderRow(
                label = "Skew Y",
                value = layer.skewY,
                valueRange = -0.8f..0.8f,
                onValueChange = { viewModel.updateSelectedLayer("Skew Y", false) { l -> l.copy(skewY = it) } },
                onValueChangeFinished = { viewModel.updateSelectedLayer("Skew Y", true) { it } },
                valueFormatter = { String.format("%.2f", it) },
            )

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Drop Shadow", style = MaterialTheme.typography.titleSmall, color = StudioText, modifier = Modifier.weight(1f))
                Switch(
                    checked = layer.shadowEnabled,
                    onCheckedChange = { on -> viewModel.updateSelectedLayer("Shadow") { it.copy(shadowEnabled = on) } },
                )
            }
            if (layer.shadowEnabled) {
                StudioSliderRow(
                    label = "Shadow Blur",
                    value = layer.shadowRadius,
                    valueRange = 2f..60f,
                    onValueChange = { viewModel.updateSelectedLayer("Shadow", false) { l -> l.copy(shadowRadius = it) } },
                    onValueChangeFinished = { viewModel.updateSelectedLayer("Shadow", true) { it } },
                )
            }

            // Real Background Removal for Image Layers
            if (layer.type == LayerType.IMAGE) {
                Spacer(Modifier.height(4.dp))
                Text("Smart Background Removal", style = MaterialTheme.typography.labelLarge, color = StudioPrimary)
                StudioSliderRow(
                    label = "Color Tolerance",
                    value = state.toolOptions.bgRemovalTolerance.toFloat(),
                    valueRange = 10f..95f,
                    onValueChange = { v -> viewModel.updateToolOptions { it.copy(bgRemovalTolerance = v.toInt()) } },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioPrimary)
                        .clickable { viewModel.removeSelectedLayerBackground() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Remove Background", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Canvas Background & Transparency
        Spacer(Modifier.height(6.dp))
        Text("Canvas Background", style = MaterialTheme.typography.labelLarge, color = StudioPrimary)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Transparent Canvas", style = MaterialTheme.typography.bodyMedium, color = StudioText, modifier = Modifier.weight(1f))
            Switch(
                checked = doc.isTransparent,
                onCheckedChange = { tr -> viewModel.updateCanvasBackground(doc.backgroundArgb, tr) },
            )
        }
        if (!doc.isTransparent) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioSwatchPalette) { col ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(col))
                            .border(
                                width = if (doc.backgroundArgb == col) 2.5.dp else 1.dp,
                                color = if (doc.backgroundArgb == col) StudioPrimary else StudioBorder,
                                shape = CircleShape,
                            )
                            .clickable { viewModel.updateCanvasBackground(col, false) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
    ) {
        itemsIndexed(state.historyTimeline.reversed()) { revIdx, entry ->
            val actualIdx = state.historyTimeline.lastIndex - revIdx
            val isCurrent = actualIdx == state.historyIndex
            val isFuture = actualIdx > state.historyIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) StudioPrimary.copy(alpha = 0.2f) else StudioSurface)
                    .border(
                        1.dp,
                        if (isCurrent) StudioPrimary else StudioBorder,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { viewModel.jumpToHistory(actualIdx) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = when {
                        isCurrent -> StudioPrimary
                        isFuture -> StudioMutedText.copy(alpha = 0.45f)
                        else -> StudioText
                    },
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isFuture) StudioMutedText.copy(alpha = 0.55f) else StudioText,
                    modifier = Modifier.weight(1f),
                )
                if (isCurrent) {
                    Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = StudioPrimary)
                }
            }
        }
    }
}
